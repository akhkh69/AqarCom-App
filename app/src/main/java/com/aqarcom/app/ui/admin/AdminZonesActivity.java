package com.aqarcom.app.ui.admin;

import android.view.LayoutInflater;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiResponse;
import com.aqarcom.app.data.model.RealEstateZone;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.databinding.DialogZoneBinding;
import com.aqarcom.app.databinding.ItemAdminRowBinding;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Labels;
import com.aqarcom.app.ui.common.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.Map;

import retrofit2.Call;

public class AdminZonesActivity extends AdminListActivity<RealEstateZone> {

    @Override protected String screenTitle() { return "المناطق العقارية والأسعار"; }

    @Override protected Call<ApiResponse<List<RealEstateZone>>> request(Map<String, String> params) {
        return ApiClient.admin().zones(params);
    }

    @Override protected void bind(ItemAdminRowBinding v, RealEstateZone z) {
        if (!Boolean.TRUE.equals(z.isActive)) Ui.pill(v.tvStatus, "موقوفة", Ui.Tone.NEUTRAL);
        v.tvTitle.setText(z.label());
        v.tvSubtitle.setText("سعر المتر: " + Fmt.money(z.pricePerSqm == null ? 0 : z.pricePerSqm, "USD"));
        v.tvMeta.setText(z.city + (z.notes != null && !z.notes.isEmpty() ? "  ·  " + z.notes : ""));
    }

    @Override protected void onItemClick(RealEstateZone z) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(z.label())
                .setItems(new String[]{"تعديل", "حذف"}, (d, w) -> {
                    if (w == 0) edit(z);
                    else Ui.confirm(this, "حذف المنطقة", "لن تظهر هذه المنطقة للمستخدمين بعد الحذف. الطلبات السابقة تبقى كما هي.", "حذف",
                            () -> ApiClient.admin().deleteZone(z.id).enqueue(after("تم حذف المنطقة")));
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override protected void onItemMore(RealEstateZone z) { edit(z); }

    @Override protected String addLabel() { return "منطقة جديدة"; }

    @Override protected void onAdd() { edit(null); }

    private void edit(RealEstateZone z) {
        DialogZoneBinding v = DialogZoneBinding.inflate(LayoutInflater.from(this));
        Ui.dropdown(v.ddCity, Labels.CITIES);
        if (z != null) {
            v.etCode.setText(z.code);
            v.etName.setText(z.name);
            Ui.dropdownSelect(v.ddCity, Labels.CITIES, z.city);
            if (z.pricePerSqm != null) v.etPrice.setText(z.pricePerSqm == Math.floor(z.pricePerSqm) ? String.valueOf(z.pricePerSqm.longValue()) : String.valueOf(z.pricePerSqm));
            v.etNotes.setText(z.notes);
            v.switchActive.setChecked(Boolean.TRUE.equals(z.isActive));
        }
        androidx.appcompat.app.AlertDialog d = new MaterialAlertDialogBuilder(this)
                .setTitle(z == null ? "منطقة عقارية جديدة" : "تعديل المنطقة")
                .setView(v.getRoot())
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        d.setOnShowListener(x -> d.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            Ui.clearErrors(v.tilCode, v.tilName, v.tilCity, v.tilPrice);
            RealEstateZone body = new RealEstateZone();
            body.code = Ui.text(v.etCode);
            body.name = Ui.text(v.etName);
            body.city = Ui.dropdownKey(v.ddCity, Labels.CITIES);
            body.pricePerSqm = Ui.parseDouble(Ui.text(v.etPrice));
            body.notes = Ui.text(v.etNotes);
            body.isActive = v.switchActive.isChecked();
            boolean ok = true;
            if (body.code.isEmpty()) { v.tilCode.setError(getString(R.string.error_required)); ok = false; }
            if (body.name.isEmpty()) { v.tilName.setError(getString(R.string.error_required)); ok = false; }
            if (body.city == null) { v.tilCity.setError(getString(R.string.error_required)); ok = false; }
            if (body.pricePerSqm == null || body.pricePerSqm < 0) { v.tilPrice.setError(getString(R.string.error_required)); ok = false; }
            if (!ok) return;
            d.dismiss();
            if (z == null) ApiClient.admin().createZone(body).enqueue(after("تمت إضافة المنطقة"));
            else ApiClient.admin().updateZone(z.id, body).enqueue(after("تم حفظ التعديلات"));
        }));
        d.show();
    }

    @Override protected int emptyIcon() { return R.drawable.ic_map; }
}
