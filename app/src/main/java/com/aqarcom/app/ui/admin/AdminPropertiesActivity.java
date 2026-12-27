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
import com.aqarcom.app.ui.property.PropertyDetailActivity;
import com.aqarcom.app.ui.property.PropertyFormActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

public class AdminPropertiesActivity extends AdminListActivity<JsonObject> {
    private static final String EXTRA_OWNER = "owner";
    private static final String EXTRA_OWNER_NAME = "owner_name";

    public static Intent ownerIntent(Context c, String ownerId, String name) {
        return new Intent(c, AdminPropertiesActivity.class).putExtra(EXTRA_OWNER, ownerId).putExtra(EXTRA_OWNER_NAME, name);
    }

    @Override protected String screenTitle() {
        String name = getIntent().getStringExtra(EXTRA_OWNER_NAME);
        return name == null ? getString(R.string.admin_properties) : getString(R.string.admin_properties) + " · " + name;
    }

    @Override protected Map<String, String> filters() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("", "الكل");
        m.put("active", "ظاهر");
        m.put("hidden", "مخفي");
        m.put("deleted", "محذوف");
        return m;
    }

    @Override protected void addParams(Map<String, String> params) {
        String owner = getIntent().getStringExtra(EXTRA_OWNER);
        if (owner != null) params.put("owner", owner);
    }

    @Override protected Call<ApiResponse<List<JsonObject>>> request(Map<String, String> params) {
        return ApiClient.admin().properties(params);
    }

    @Override protected void bind(ItemAdminRowBinding v, JsonObject p) {
        String status = Js.str(p, "status");
        Ui.pill(v.tvStatus, Labels.of(Labels.CONTENT, status),
                "active".equals(status) ? Ui.Tone.ACTIVE : "hidden".equals(status) ? Ui.Tone.PENDING : Ui.Tone.DANGER);
        String until = Js.str(p, "featuredUntil");
        if (until != null && Fmt.parse(until) != null && Fmt.parse(until).getTime() > System.currentTimeMillis()) Ui.pill(v.tvBadge, "مميّز", Ui.Tone.BLUE);
        v.tvTitle.setText(Js.str(p, "title"));
        v.tvSubtitle.setText(Labels.of(Labels.PROPERTY_TYPES, Js.str(p, "propertyType")) + " · " + Labels.of(Labels.PURPOSES, Js.str(p, "purpose"))
                + " · " + Fmt.number(Js.num(p, "price")) + " " + Js.firstNonEmpty(Js.str(p, "currency"), ""));
        v.tvMeta.setText(Js.firstNonEmpty(Js.str(p, "owner", "fullName")) + "  ·  " + Js.firstNonEmpty(Js.str(p, "city")) + "  ·  " + Fmt.date(Js.str(p, "createdAt")));
    }

    @Override protected void onItemClick(JsonObject p) {
        String status = Js.str(p, "status");
        String id = Js.id(p);
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        if (!"deleted".equals(status)) {
            labels.add("عرض الإعلان");
            actions.add(() -> startActivity(PropertyDetailActivity.intent(this, id)));
            labels.add("تعديل الإعلان");
            actions.add(() -> startActivity(PropertyFormActivity.editIntent(this, id)));
        }
        if ("active".equals(status)) { labels.add("إخفاء"); actions.add(() -> moderate(id, "hide")); }
        if (!"active".equals(status)) { labels.add("استعادة"); actions.add(() -> moderate(id, "restore")); }
        if (!"deleted".equals(status)) { labels.add("حذف"); actions.add(() -> moderate(id, "delete")); }
        new MaterialAlertDialogBuilder(this)
                .setTitle(Js.str(p, "title"))
                .setItems(labels.toArray(new String[0]), (d, w) -> actions.get(w).run())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void moderate(String id, String action) {
        String title = "hide".equals(action) ? "إخفاء الإعلان" : "delete".equals(action) ? "حذف الإعلان" : "استعادة الإعلان";
        Ui.prompt(this, title, "السبب (يصل لصاحب الإعلان)", true,
                reason -> ApiClient.admin().moderateProperty(id, new ModerateRequest(action, reason)).enqueue(after("تم تنفيذ الإجراء")));
    }

    @Override protected String addLabel() { return getString(R.string.add_property); }

    @Override protected void onAdd() {
        OwnerPicker.pick(this, b.getRoot(), "property_owner", ownerId -> startActivity(PropertyFormActivity.createIntent(this, ownerId)));
    }

    @Override protected int emptyIcon() { return R.drawable.ic_home; }
}
