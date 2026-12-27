package com.aqarcom.app.ui.admin;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.model.ServiceSettings;
import com.aqarcom.app.data.model.ServiceSettingsRequest;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.databinding.DialogServiceSettingsBinding;
import com.aqarcom.app.ui.common.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class ServiceSettingsDialog {
    private ServiceSettingsDialog() {}

    public static void show(Activity a, View anchor) {
        ApiClient.admin().serviceSettings().enqueue(new ApiCallback<ServiceSettings>() {
            @Override public void onSuccess(ServiceSettings s, PageMeta meta) { open(a, anchor, s); }
            @Override public void onError(ApiError e) { Ui.error(anchor, e); }
        });
    }

    private static String plain(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    private static void open(Activity a, View anchor, ServiceSettings s) {
        DialogServiceSettingsBinding v = DialogServiceSettingsBinding.inflate(LayoutInflater.from(a));
        v.etExtract.setText(plain(s.registryExtractFee));
        v.etValue.setText(plain(s.marketValueFee));
        v.etTax.setText(plain(s.taxRatePercent));
        androidx.appcompat.app.AlertDialog d = new MaterialAlertDialogBuilder(a)
                .setTitle("أسعار الخدمات ونسبة الضريبة")
                .setMessage("الأسعار الجديدة تُطبَّق على الطلبات الجديدة فقط.")
                .setView(v.getRoot())
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        d.setOnShowListener(x -> d.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            Ui.clearErrors(v.tilExtract, v.tilValue, v.tilTax);
            Double extract = Ui.parseDouble(Ui.text(v.etExtract));
            Double value = Ui.parseDouble(Ui.text(v.etValue));
            Double tax = Ui.parseDouble(Ui.text(v.etTax));
            boolean ok = true;
            if (extract == null || extract < 0.5) { v.tilExtract.setError("الحد الأدنى 0.5$"); ok = false; }
            if (value == null || value < 0.5) { v.tilValue.setError("الحد الأدنى 0.5$"); ok = false; }
            if (tax == null || tax < 0 || tax > 100) { v.tilTax.setError("بين 0 و 100"); ok = false; }
            if (!ok) return;
            d.dismiss();
            ApiClient.admin().updateServiceSettings(new ServiceSettingsRequest(extract, value, tax)).enqueue(new ApiCallback<ServiceSettings>() {
                @Override public void onSuccess(ServiceSettings r, PageMeta meta) { Ui.snack(anchor, "تم حفظ الأسعار"); }
                @Override public void onError(ApiError e) { Ui.error(anchor, e); }
            });
        }));
        d.show();
    }
}
