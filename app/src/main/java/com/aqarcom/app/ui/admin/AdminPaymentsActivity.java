package com.aqarcom.app.ui.admin;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiResponse;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.databinding.ItemAdminRowBinding;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Ui;
import com.aqarcom.app.ui.property.PropertyDetailActivity;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;

public class AdminPaymentsActivity extends AdminListActivity<JsonObject> {

    @Override protected String screenTitle() { return getString(R.string.admin_payments); }

    @Override protected boolean searchable() { return false; }

    @Override protected Map<String, String> filters() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("", "الكل");
        m.put("paid", "مدفوع");
        m.put("pending", "قيد الانتظار");
        m.put("failed", "فشل");
        m.put("canceled", "ملغى");
        return m;
    }

    @Override protected Call<ApiResponse<List<JsonObject>>> request(Map<String, String> params) {
        return ApiClient.admin().payments(params);
    }

    @Override protected void bind(ItemAdminRowBinding v, JsonObject p) {
        String status = Js.str(p, "status");
        String label = "paid".equals(status) ? "مدفوع" : "pending".equals(status) ? "قيد الانتظار" : "failed".equals(status) ? "فشل" : "ملغى";
        Ui.pill(v.tvStatus, label, "paid".equals(status) ? Ui.Tone.ACTIVE : "pending".equals(status) ? Ui.Tone.PENDING : Ui.Tone.DANGER);
        double amount = Js.num(p, "amount");
        String currency = Js.firstNonEmpty(Js.str(p, "currency"), "usd").toUpperCase(Locale.ROOT);
        v.tvTitle.setText(String.format(Locale.US, "%.2f %s", amount, currency) + "  ·  " + (Js.num(p, "days") > 0 ? (int) Js.num(p, "days") + " يوم تمييز" : Js.firstNonEmpty(Js.str(p, "planId"))));
        v.tvSubtitle.setText(Js.firstNonEmpty(Js.str(p, "property", "title")));
        v.tvMeta.setText(Js.firstNonEmpty(Js.str(p, "user", "fullName")) + "  ·  " + Fmt.dateTime(Js.str(p, "createdAt")));
        v.btnMore.setVisibility(android.view.View.GONE);
    }

    @Override protected void onItemClick(JsonObject p) {
        String propertyId = Js.str(p, "property");
        if (propertyId != null) startActivity(PropertyDetailActivity.intent(this, propertyId));
    }

    @Override protected int emptyIcon() { return R.drawable.ic_star; }
}
