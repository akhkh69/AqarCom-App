package com.aqarcom.app.ui.admin;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.FileProvider;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.ApiResponse;
import com.aqarcom.app.data.model.VerificationDecisionRequest;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.data.network.ErrorParser;
import com.aqarcom.app.databinding.ItemAdminRowBinding;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Labels;
import com.aqarcom.app.ui.common.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

public class AdminVerificationsActivity extends AdminListActivity<JsonObject> {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override protected String screenTitle() { return getString(R.string.admin_verifications); }

    @Override protected boolean searchable() { return false; }

    @Override protected Map<String, String> filters() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("pending", "معلّقة");
        m.put("approved", "مقبولة");
        m.put("rejected", "مرفوضة");
        m.put("", "الكل");
        return m;
    }

    @Override protected Call<ApiResponse<List<JsonObject>>> request(Map<String, String> params) {
        return ApiClient.admin().verifications(params.get("status"), Integer.valueOf(params.get("page")));
    }

    private JsonArray docs(JsonObject r) {
        return r.has("documents") && r.get("documents").isJsonArray() ? r.getAsJsonArray("documents") : new JsonArray();
    }

    @Override protected void bind(ItemAdminRowBinding v, JsonObject r) {
        Ui.verificationPill(v.tvStatus, Js.str(r, "status"));
        v.tvTitle.setText(Js.firstNonEmpty(Js.str(r, "contractor", "companyName"), Js.str(r, "contractor", "fullName")));
        v.tvSubtitle.setText(Js.firstNonEmpty(Js.str(r, "contractor", "fullName")) + "  ·  المستندات: " + docs(r).size());
        String reason = Js.str(r, "rejectionReason");
        v.tvMeta.setText(Fmt.dateTime(Js.str(r, "createdAt")) + (reason != null && !reason.isEmpty() ? "\nسبب الرفض: " + reason : ""));
    }

    @Override protected void onItemClick(JsonObject r) {
        String id = Js.id(r);
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        for (JsonElement e : docs(r)) {
            JsonObject d = e.getAsJsonObject();
            labels.add("فتح: " + Labels.of(Labels.DOC_TYPES, Js.str(d, "docType")) + " — " + Js.firstNonEmpty(Js.str(d, "originalName")));
            actions.add(() -> openDoc(id, d));
        }
        if ("pending".equals(Js.str(r, "status"))) {
            labels.add("قبول التوثيق");
            actions.add(() -> Ui.confirm(this, "قبول التوثيق", "سيظهر المتعهد بشارة «موثّق».", getString(R.string.confirm),
                    () -> ApiClient.admin().decide(id, new VerificationDecisionRequest("approved", null)).enqueue(after("تم قبول التوثيق"))));
            labels.add("رفض التوثيق");
            actions.add(() -> Ui.prompt(this, "رفض التوثيق", "سبب الرفض (يصل للمتعهد)", true,
                    reason -> ApiClient.admin().decide(id, new VerificationDecisionRequest("rejected", reason)).enqueue(after("تم رفض الطلب"))));
        }
        if (Js.str(r, "contractor") != null) {
            labels.add("فتح حساب المتعهد");
            actions.add(() -> startActivity(AdminUserActivity.editIntent(this, Js.str(r, "contractor"))));
        }
        labels.add("حذف الطلب");
        actions.add(() -> Ui.confirm(this, "حذف طلب التوثيق", "سيُحذف الطلب ومستنداته، وتُحسب حالة توثيق المتعهد من آخر طلب متبقٍّ.", "حذف",
                () -> ApiClient.admin().deleteVerification(id).enqueue(after("تم حذف الطلب"))));
        new MaterialAlertDialogBuilder(this)
                .setTitle(Js.firstNonEmpty(Js.str(r, "contractor", "companyName"), Js.str(r, "contractor", "fullName")))
                .setItems(labels.toArray(new String[0]), (d, w) -> actions.get(w).run())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void openDoc(String requestId, JsonObject doc) {
        Ui.snack(b.getRoot(), "جارٍ تنزيل المستند…");
        String docId = Js.id(doc);
        String name = Js.firstNonEmpty(Js.str(doc, "originalName"), "document").replaceAll("[\\\\/:*?\"<>|]", "_");
        String mime = Js.str(doc, "mimeType");
        IO.execute(() -> {
            try {
                Response<ResponseBody> res = ApiClient.admin().verificationDocument(requestId, docId).execute();
                if (!res.isSuccessful() || res.body() == null) {
                    ApiError e = ErrorParser.parse(res);
                    main.post(() -> Ui.error(b.getRoot(), e));
                    return;
                }
                File dir = new File(getCacheDir(), "downloads");
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, name);
                try (InputStream in = res.body().byteStream(); OutputStream os = new FileOutputStream(out)) {
                    byte[] buf = new byte[16 * 1024];
                    int n;
                    while ((n = in.read(buf)) != -1) os.write(buf, 0, n);
                }
                main.post(() -> open(out, mime));
            } catch (Exception ex) {
                main.post(() -> Ui.error(b.getRoot(), ErrorParser.fromThrowable(ex)));
            }
        });
    }

    private void open(File f, String mime) {
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
        Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime == null ? "*/*" : mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(i, f.getName()));
        } catch (ActivityNotFoundException e) {
            Ui.snack(b.getRoot(), "لا يوجد تطبيق لفتح هذا الملف");
        }
    }

    @Override protected int emptyIcon() { return R.drawable.ic_verified; }
}
