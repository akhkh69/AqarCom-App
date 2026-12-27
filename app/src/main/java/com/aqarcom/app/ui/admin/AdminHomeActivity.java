package com.aqarcom.app.ui.admin;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.DrawableRes;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.databinding.ActivityAdminHomeBinding;
import com.aqarcom.app.databinding.ItemAdminStatBinding;
import com.aqarcom.app.databinding.ItemMenuRowBinding;
import com.aqarcom.app.ui.base.BaseActivity;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Ui;
import com.google.gson.JsonObject;

public class AdminHomeActivity extends BaseActivity {
    private ActivityAdminHomeBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityAdminHomeBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        setupToolbar(b.toolbar, getString(R.string.admin_dashboard), true);
        b.swipe.setColorSchemeResources(R.color.aq_blue, R.color.aq_gold);
        b.swipe.setOnRefreshListener(this::loadStats);

        row(R.drawable.ic_person, getString(R.string.admin_users), AdminUsersActivity.class);
        row(R.drawable.ic_home, getString(R.string.admin_properties), AdminPropertiesActivity.class);
        row(R.drawable.ic_gavel, getString(R.string.admin_tenders), AdminTendersActivity.class);
        row(R.drawable.ic_list, getString(R.string.admin_bids), AdminBidsActivity.class);
        row(R.drawable.ic_verified, getString(R.string.admin_verifications), AdminVerificationsActivity.class);
        row(R.drawable.ic_star, getString(R.string.admin_payments), AdminPaymentsActivity.class);
        row(R.drawable.ic_description, "طلبات إخراج القيد", () -> startActivity(AdminServiceRequestsActivity.typeIntent(this, "registry_extract")));
        row(R.drawable.ic_list, "كل طلبات الخدمات العقارية", AdminServiceRequestsActivity.class);
        row(R.drawable.ic_map, "المناطق العقارية والأسعار", AdminZonesActivity.class);
        row(R.drawable.ic_tune, "أسعار الخدمات ونسبة الضريبة", () -> ServiceSettingsDialog.show(this, b.getRoot()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStats();
    }

    private void row(@DrawableRes int icon, String label, Class<?> target) {
        row(icon, label, () -> startActivity(new Intent(this, target)));
    }

    private void row(@DrawableRes int icon, String label, Runnable action) {
        ItemMenuRowBinding r = ItemMenuRowBinding.inflate(getLayoutInflater(), b.menuContainer, true);
        r.ivIcon.setImageResource(icon);
        r.tvLabel.setText(label);
        r.getRoot().setOnClickListener(v -> action.run());
    }

    private void loadStats() {
        b.swipe.setRefreshing(true);
        ApiClient.admin().stats().enqueue(new ApiCallback<JsonObject>() {
            @Override public void onSuccess(JsonObject s, PageMeta meta) {
                b.swipe.setRefreshing(false);
                b.gridStats.removeAllViews();
                stat(Js.count(s, "users", "total"), "المستخدمون",
                        "بانتظار الموافقة: " + Js.count(s, "users", "pendingApproval"), AdminUsersActivity.class);
                stat(Js.count(s, "properties", "total"), "الإعلانات",
                        "ظاهرة: " + Js.count(s, "properties", "byStatus", "active"), AdminPropertiesActivity.class);
                stat(Js.count(s, "tenders", "total"), "المناقصات",
                        "مفتوحة: " + Js.count(s, "tenders", "byStatus", "open"), AdminTendersActivity.class);
                stat(Js.count(s, "bids", "active"), "العروض الفعّالة",
                        "مسحوبة: " + Js.count(s, "bids", "withdrawn"), AdminBidsActivity.class);
                stat(Js.count(s, "users", "pendingVerifications"), "توثيق معلّق",
                        "متعهدون موثّقون: " + Js.count(s, "users", "contractorsByVerification", "verified"), AdminVerificationsActivity.class);
                stat(Js.count(s, "users", "newLast30Days"), "حسابات جديدة",
                        "آخر 30 يوماً", AdminUsersActivity.class);
                int pending = Js.count(s, "services", "pendingExtracts");
                ItemAdminStatBinding x = stat(pending, "إخراج قيد بانتظار ملف", "طلبات مدفوعة تحتاج رفع الملف", AdminServiceRequestsActivity.class);
                x.getRoot().setOnClickListener(v -> startActivity(AdminServiceRequestsActivity.typeIntent(AdminHomeActivity.this, "registry_extract")));
            }

            @Override public void onError(ApiError e) {
                b.swipe.setRefreshing(false);
                Ui.error(b.getRoot(), e);
            }
        });
    }

    private ItemAdminStatBinding stat(int value, String label, String hint, Class<?> target) {
        ItemAdminStatBinding s = ItemAdminStatBinding.inflate(getLayoutInflater(), b.gridStats, false);
        s.tvValue.setText(Fmt.number(value));
        s.tvLabel.setText(label);
        s.tvHint.setText(hint);
        s.getRoot().setOnClickListener(v -> startActivity(new Intent(this, target)));
        b.gridStats.addView(s.getRoot());
        return s;
    }
}
