package com.aqarcom.app.ui.services;

import android.content.Intent;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiResponse;
import com.aqarcom.app.data.model.ServiceRequest;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.databinding.ItemAdminRowBinding;
import com.aqarcom.app.ui.admin.AdminListActivity;
import com.aqarcom.app.ui.common.Fmt;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

public class MyServiceRequestsActivity extends AdminListActivity<ServiceRequest> {

    @Override protected String screenTitle() { return getString(R.string.service_my_requests); }

    @Override protected boolean searchable() { return false; }

    @Override protected String filterParam() { return "type"; }

    @Override protected Map<String, String> filters() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("", "الكل");
        m.putAll(ServiceLabels.TYPES);
        return m;
    }

    @Override protected Call<ApiResponse<List<ServiceRequest>>> request(Map<String, String> params) {
        return ApiClient.services().mine(params);
    }

    @Override protected void bind(ItemAdminRowBinding v, ServiceRequest r) {
        ServiceLabels.statusPill(v.tvStatus, r.status);
        v.tvTitle.setText(ServiceLabels.type(r.type));
        String sub = ServiceLabels.place(r);
        if (ServiceRequest.MARKET_VALUE.equals(r.type) && r.result != null && r.result.marketValue != null) {
            sub += "\nالقيمة: " + ServiceLabels.money(r.result.marketValue, r.currency);
        }
        v.tvSubtitle.setText(sub);
        v.tvMeta.setText(ServiceLabels.money(r.fee, r.currency) + "  ·  " + Fmt.dateTime(r.createdAt));
        v.btnMore.setImageResource(R.drawable.ic_visibility);
    }

    @Override protected void onItemClick(ServiceRequest r) {
        startActivity(ServiceRequestActivity.intent(this, r.id));
    }

    @Override protected String addLabel() { return "طلب جديد"; }

    @Override protected void onAdd() {
        startActivity(new Intent(this, ServicesActivity.class));
        finish();
    }

    @Override protected int emptyIcon() { return R.drawable.ic_description; }
}
