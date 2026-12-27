package com.aqarcom.app.ui.services;

import android.app.Activity;
import android.content.Intent;
import android.view.View;

import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.model.ServiceRequest;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.ui.common.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TaxPicker {
    private TaxPicker() {}

    public static void pick(Activity a, View anchor) {
        Map<String, String> q = new HashMap<>();
        q.put("type", ServiceRequest.MARKET_VALUE);
        q.put("status", "completed");
        q.put("limit", "50");
        ApiClient.services().mine(q).enqueue(new ApiCallback<List<ServiceRequest>>() {
            @Override public void onSuccess(List<ServiceRequest> list, PageMeta meta) {
                if (list == null || list.isEmpty()) {
                    new MaterialAlertDialogBuilder(a)
                            .setTitle("الضريبة العقارية")
                            .setMessage("تُحسب الضريبة من القيمة الرائجة للعقار. اطلب القيمة الرائجة أولاً ثم ادفع الضريبة من صفحة الطلب.")
                            .setPositiveButton("طلب القيمة الرائجة", (d, w) -> a.startActivity(ServiceFormActivity.intent(a, ServiceRequest.MARKET_VALUE)))
                            .setNegativeButton("إغلاق", null)
                            .show();
                    return;
                }
                String[] names = new String[list.size()];
                for (int i = 0; i < list.size(); i++) {
                    ServiceRequest r = list.get(i);
                    double v = r.result != null && r.result.marketValue != null ? r.result.marketValue : 0;
                    names[i] = ServiceLabels.place(r) + "\nالقيمة: " + ServiceLabels.money(v, r.currency);
                }
                new MaterialAlertDialogBuilder(a)
                        .setTitle("اختر العقار")
                        .setItems(names, (d, w) -> a.startActivity(ServiceRequestActivity.taxIntent(a, list.get(w).id)))
                        .setNegativeButton("إلغاء", null)
                        .show();
            }

            @Override public void onError(ApiError e) { Ui.error(anchor, e); }
        });
    }
}
