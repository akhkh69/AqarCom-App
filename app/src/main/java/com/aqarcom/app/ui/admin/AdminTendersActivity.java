package com.aqarcom.app.ui.admin;

import android.content.Context;
import android.content.Intent;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiResponse;
import com.aqarcom.app.data.model.ModerateRequest;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.databinding.ItemAdminRowBinding;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Labels;
import com.aqarcom.app.ui.common.Ui;
import com.aqarcom.app.ui.tender.TenderDetailActivity;
import com.aqarcom.app.ui.tender.TenderFormActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

public class AdminTendersActivity extends AdminListActivity<JsonObject> {
    private static final String EXTRA_OWNER = "owner";
    private static final String EXTRA_OWNER_NAME = "owner_name";

    public static Intent ownerIntent(Context c, String ownerId, String name) {
        return new Intent(c, AdminTendersActivity.class).putExtra(EXTRA_OWNER, ownerId).putExtra(EXTRA_OWNER_NAME, name);
    }

    @Override protected String screenTitle() {
        String name = getIntent().getStringExtra(EXTRA_OWNER_NAME);
        return name == null ? getString(R.string.admin_tenders) : getString(R.string.admin_tenders) + " · " + name;
    }

    @Override protected Map<String, String> filters() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("", "الكل");
        for (String k : new String[]{"draft", "open", "shortlist_ready", "awarded", "closed_no_bids", "cancelled"}) m.put(k, Labels.of(Labels.TENDER_STATUS, k));
        return m;
    }

    @Override protected void addParams(Map<String, String> params) {
        String owner = getIntent().getStringExtra(EXTRA_OWNER);
        if (owner != null) params.put("owner", owner);
    }

    @Override protected Call<ApiResponse<List<JsonObject>>> request(Map<String, String> params) {
        return ApiClient.admin().tenders(params);
    }

    @Override protected void bind(ItemAdminRowBinding v, JsonObject t) {
        Ui.tenderPill(v.tvStatus, Js.str(t, "status"));
        String vis = Js.str(t, "visibility");
        if (vis != null && !"active".equals(vis)) Ui.pill(v.tvBadge, Labels.of(Labels.CONTENT, vis), Ui.Tone.DANGER);
        v.tvTitle.setText(Js.str(t, "title"));
        v.tvSubtitle.setText(Labels.of(Labels.TENDER_TYPES, Js.str(t, "tenderType")) + " · " + getString(R.string.deadline) + ": " + Fmt.dateTime(Js.str(t, "deadline")));
        v.tvMeta.setText(Js.firstNonEmpty(Js.str(t, "owner", "companyName"), Js.str(t, "owner", "fullName")) + "  ·  عروض فعّالة: " + (int) Js.num(t, "activeBidsCount"));
    }

    @Override protected void onItemClick(JsonObject t) {
        String id = Js.id(t);
        String status = Js.str(t, "status");
        String vis = Js.str(t, "visibility");
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        labels.add("فتح المناقصة وإدارتها");
        actions.add(() -> startActivity(TenderDetailActivity.intent(this, id)));
        if ("draft".equals(status) || "open".equals(status)) {
            labels.add("تعديل المناقصة");
            actions.add(() -> startActivity(TenderFormActivity.editIntent(this, id)));
        }
        labels.add("عروض هذه المناقصة");
        actions.add(() -> startActivity(AdminBidsActivity.tenderIntent(this, id, Js.str(t, "title"))));
        if ("active".equals(vis)) { labels.add("إخفاء"); actions.add(() -> moderate(id, "hide")); }
        if (!"active".equals(vis)) { labels.add("استعادة"); actions.add(() -> moderate(id, "restore")); }
        if (!"deleted".equals(vis)) { labels.add("حذف"); actions.add(() -> moderate(id, "delete")); }
        new MaterialAlertDialogBuilder(this)
                .setTitle(Js.str(t, "title"))
                .setItems(labels.toArray(new String[0]), (d, w) -> actions.get(w).run())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void moderate(String id, String action) {
        String title = "hide".equals(action) ? "إخفاء المناقصة" : "delete".equals(action) ? "حذف المناقصة" : "استعادة المناقصة";
        Ui.prompt(this, title, "السبب (يصل لصاحب المناقصة)", true,
                reason -> ApiClient.admin().moderateTender(id, new ModerateRequest(action, reason)).enqueue(after("تم تنفيذ الإجراء")));
    }

    @Override protected String addLabel() { return getString(R.string.new_tender); }

    @Override protected void onAdd() {
        OwnerPicker.pick(this, b.getRoot(), "project_owner", ownerId -> startActivity(TenderFormActivity.createIntent(this, ownerId)));
    }

    @Override protected int emptyIcon() { return R.drawable.ic_gavel; }
}
