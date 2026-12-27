package com.aqarcom.app.ui.admin;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.ApiResponse;
import com.aqarcom.app.data.model.MarketValueRequest;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.model.ReasonRequest;
import com.aqarcom.app.data.model.ServiceRequest;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.data.network.MultipartUtil;
import com.aqarcom.app.databinding.ItemAdminRowBinding;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Ui;
import com.aqarcom.app.ui.services.FileOpener;
import com.aqarcom.app.ui.services.ServiceLabels;
import com.aqarcom.app.ui.services.ServiceRequestActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MultipartBody;
import retrofit2.Call;

public class AdminServiceRequestsActivity extends AdminListActivity<ServiceRequest> {
    private static final String EXTRA_TYPE = "type";
    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private String fixedType;
    private String uploadFor;
    private final ActivityResultLauncher<String[]> pickFile =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::onFilePicked);

    public static Intent typeIntent(Context c, String type) {
        return new Intent(c, AdminServiceRequestsActivity.class).putExtra(EXTRA_TYPE, type);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        fixedType = getIntent().getStringExtra(EXTRA_TYPE);
        super.onCreate(savedInstanceState);
    }

    @Override protected String screenTitle() {
        return fixedType == null ? "طلبات الخدمات العقارية" : "طلبات " + ServiceLabels.type(fixedType);
    }

    @Override protected String filterParam() { return fixedType == null ? "type" : "status"; }

    @Override protected Map<String, String> filters() {
        Map<String, String> m = new LinkedHashMap<>();
        if (fixedType == null) {
            m.put("", "الكل");
            m.putAll(ServiceLabels.TYPES);
        } else {
            if (ServiceRequest.EXTRACT.equals(fixedType)) m.put("processing", "بانتظار الملف");
            m.put("", "الكل");
            m.put("completed", "مكتمل");
            m.put("pending_payment", "بانتظار الدفع");
            m.put("rejected", "مرفوض");
        }
        return m;
    }

    @Override protected void addParams(Map<String, String> params) {
        if (fixedType != null) params.put("type", fixedType);
    }

    @Override protected Call<ApiResponse<List<ServiceRequest>>> request(Map<String, String> params) {
        return ApiClient.admin().serviceRequests(params);
    }

    private static String userName(ServiceRequest r) {
        if (r.user instanceof Map) {
            Object n = ((Map<?, ?>) r.user).get("fullName");
            if (n != null) return n.toString();
        }
        return "مستخدم محذوف";
    }

    private static String userId(ServiceRequest r) {
        if (r.user instanceof Map) {
            Object n = ((Map<?, ?>) r.user).get("id");
            if (n != null) return n.toString();
        }
        return r.user instanceof String ? (String) r.user : null;
    }

    @Override protected void bind(ItemAdminRowBinding v, ServiceRequest r) {
        ServiceLabels.statusPill(v.tvStatus, r.status);
        if (fixedType == null) Ui.pill(v.tvBadge, ServiceLabels.type(r.type), Ui.Tone.NEUTRAL);
        v.tvTitle.setText(userName(r));
        String sub = ServiceLabels.place(r);
        if (r.result != null && r.result.marketValue != null) sub += "\nالقيمة: " + ServiceLabels.money(r.result.marketValue, r.currency);
        v.tvSubtitle.setText(sub);
        v.tvMeta.setText(ServiceLabels.money(r.fee, r.currency) + "  ·  " + Fmt.dateTime(r.createdAt));
    }

    @Override protected void onItemClick(ServiceRequest r) {
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        labels.add("عرض التفاصيل");
        actions.add(() -> startActivity(ServiceRequestActivity.intent(this, r.id)));
        boolean extract = ServiceRequest.EXTRACT.equals(r.type);
        if (extract && ("processing".equals(r.status) || r.isCompleted())) {
            labels.add(r.document == null ? "رفع ملف إخراج القيد" : "استبدال ملف إخراج القيد");
            actions.add(() -> {
                uploadFor = r.id;
                pickFile.launch(new String[]{"application/pdf", "image/jpeg", "image/png"});
            });
        }
        if (extract && r.document != null) {
            labels.add("تنزيل الملف");
            actions.add(() -> FileOpener.downloadAndOpen(this, b.getRoot(), ApiClient.services().document(r.id), r.document.originalName, r.document.mimeType));
        }
        if (ServiceRequest.MARKET_VALUE.equals(r.type) && r.isCompleted()) {
            labels.add("تعديل القيمة الرائجة");
            actions.add(() -> adjustValue(r));
        }
        if ("processing".equals(r.status)) {
            labels.add("رفض الطلب");
            actions.add(() -> Ui.prompt(this, "رفض الطلب", "السبب (يصل للمستخدم)", true,
                    reason -> ApiClient.admin().rejectServiceRequest(r.id, new ReasonRequest(reason)).enqueue(after("تم رفض الطلب"))));
        }
        String uid = userId(r);
        if (uid != null && r.user instanceof Map) {
            labels.add("فتح حساب المستخدم");
            actions.add(() -> startActivity(AdminUserActivity.editIntent(this, uid)));
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(ServiceLabels.type(r.type) + " — " + userName(r))
                .setItems(labels.toArray(new String[0]), (d, w) -> actions.get(w).run())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void onFilePicked(Uri uri) {
        if (uri == null || uploadFor == null) return;
        String requestId = uploadFor;
        if (MultipartUtil.size(this, uri) > MAX_BYTES) {
            Ui.snack(b.getRoot(), "حجم الملف كبير، الحد الأقصى 10 ميغابايت");
            return;
        }
        Ui.snack(b.getRoot(), "جارٍ رفع الملف…");
        IO.execute(() -> {
            try {
                MultipartBody.Part part = MultipartUtil.part(this, "file", uri, null);
                runOnUiThread(() -> ApiClient.admin().uploadExtract(requestId, part, MultipartUtil.text("")).enqueue(after("تم رفع الملف وإبلاغ المستخدم")));
            } catch (Exception e) {
                runOnUiThread(() -> Ui.snack(b.getRoot(), "تعذّرت قراءة الملف"));
            }
        });
    }

    private void adjustValue(ServiceRequest r) {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_input, null, false);
        TextInputLayout til = v.findViewById(R.id.input_layout);
        TextInputEditText et = v.findViewById(R.id.input_text);
        til.setHint("القيمة الرائجة المعتمدة ($)");
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (r.result != null && r.result.marketValue != null) et.setText(String.valueOf(r.result.marketValue.longValue()));
        androidx.appcompat.app.AlertDialog d = new MaterialAlertDialogBuilder(this)
                .setTitle("تعديل القيمة الرائجة")
                .setView(v)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        d.setOnShowListener(x -> d.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            Double value = Ui.parseDouble(Ui.text(et));
            if (value == null || value <= 0) {
                til.setError(getString(R.string.error_required));
                return;
            }
            d.dismiss();
            Ui.prompt(this, "ملاحظة للمستخدم", "مثلاً: بعد الكشف الحسي (اختياري)", false,
                    note -> ApiClient.admin().adjustMarketValue(r.id, new MarketValueRequest(value, note)).enqueue(after("تم تعديل القيمة وإبلاغ المستخدم")));
        }));
        d.show();
    }

    @Override protected int emptyIcon() { return R.drawable.ic_description; }
}
