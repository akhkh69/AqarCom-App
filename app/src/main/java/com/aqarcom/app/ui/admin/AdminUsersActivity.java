package com.aqarcom.app.ui.admin;

import android.content.Intent;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiResponse;
import com.aqarcom.app.data.model.User;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.databinding.ItemAdminRowBinding;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Labels;
import com.aqarcom.app.ui.common.Ui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

public class AdminUsersActivity extends AdminListActivity<User> {

    @Override protected String screenTitle() { return getString(R.string.admin_users); }

    @Override protected Map<String, String> filters() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("", "الكل");
        m.put("pending", "بانتظار الموافقة");
        m.put("active", "مفعّل");
        m.put("suspended", "موقوف");
        m.put("rejected", "مرفوض");
        return m;
    }

    @Override protected Call<ApiResponse<List<User>>> request(Map<String, String> params) {
        return ApiClient.admin().users(params);
    }

    @Override protected void bind(ItemAdminRowBinding v, User u) {
        Ui.accountPill(v.tvStatus, u.status);
        if ("contractor".equals(u.role)) Ui.verificationPill(v.tvBadge, u.verificationStatus);
        v.tvTitle.setText(u.fullName + (u.companyName != null && !u.companyName.isEmpty() ? " · " + u.companyName : ""));
        v.tvSubtitle.setText(Labels.of(Labels.ROLES, u.role));
        v.tvMeta.setText(u.email + "  ·  " + Fmt.date(u.createdAt));
    }

    @Override protected void onItemClick(User u) {
        startActivity(AdminUserActivity.editIntent(this, u.id));
    }

    @Override protected String addLabel() { return getString(R.string.admin_new_user); }

    @Override protected void onAdd() {
        startActivity(new Intent(this, AdminUserActivity.class));
    }

    @Override protected int emptyIcon() { return R.drawable.ic_person; }
}
