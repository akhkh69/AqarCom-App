package com.aqarcom.app.ui.services;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.model.RealEstateZone;
import com.aqarcom.app.data.model.ServiceRequest;
import com.aqarcom.app.data.model.ServiceRequestBody;
import com.aqarcom.app.data.model.ServiceSettings;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.databinding.ActivityServiceFormBinding;
import com.aqarcom.app.ui.base.BaseActivity;
import com.aqarcom.app.ui.common.Labels;
import com.aqarcom.app.ui.common.Ui;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ServiceFormActivity extends BaseActivity {
    private static final String EXTRA_TYPE = "type";

    private ActivityServiceFormBinding b;
    private String type;
    private ServicePayment payment;
    private final List<RealEstateZone> zones = new ArrayList<>();
    private final Map<String, String> zoneLabels = new LinkedHashMap<>();
    private String createdId;

    public static Intent intent(Context c, String type) {
        return new Intent(c, ServiceFormActivity.class).putExtra(EXTRA_TYPE, type);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityServiceFormBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        type = getIntent().getStringExtra(EXTRA_TYPE);
        if (type == null) type = ServiceRequest.EXTRACT;
        boolean extract = ServiceRequest.EXTRACT.equals(type);
        setupToolbar(b.toolbar, ServiceLabels.type(type), true);
        payment = new ServicePayment(this, b.getRoot(), paid -> {
            if (createdId != null) startActivity(ServiceRequestActivity.intent(this, createdId));
            finish();
        });

        b.tvIntro.setText(extract
                ? "عبّئ بيانات العقار كما في السجل العقاري، ثم ادفع رسم الخدمة. يصلك إشعار عندما يصبح إخراج القيد جاهزاً للتنزيل."
                : "اختر المنطقة العقارية واكتب مساحة العقار، وبعد الدفع تظهر لك القيمة الرائجة التقديرية فوراً.");
        Ui.dropdown(b.ddCity, Labels.CITIES);
        b.tilZone.setVisibility(extract ? View.GONE : View.VISIBLE);
        b.tilArea.setVisibility(extract ? View.GONE : View.VISIBLE);
        b.tilZoneCode.setVisibility(extract ? View.VISIBLE : View.GONE);
        b.tilZoneName.setVisibility(extract ? View.VISIBLE : View.GONE);
        b.tilOwner.setVisibility(extract ? View.VISIBLE : View.GONE);
        b.tilPropertyNumber.setHint(extract ? getString(R.string.service_property_number) : getString(R.string.service_property_number) + " (اختياري)");
        if (!extract) b.ddCity.setOnItemClickListener((p, v, pos, id) -> loadZones(Ui.dropdownKey(b.ddCity, Labels.CITIES)));
        b.btnSubmit.setOnClickListener(v -> submit());
        loadFee();
        if (!extract) loadZones(null);
    }

    private void loadFee() {
        ApiClient.services().settings().enqueue(new ApiCallback<ServiceSettings>() {
            @Override public void onSuccess(ServiceSettings s, PageMeta meta) {
                double fee = ServiceRequest.EXTRACT.equals(type) ? s.registryExtractFee : s.marketValueFee;
                b.tvFee.setText(ServiceLabels.money(fee, s.currency));
            }

            @Override public void onError(ApiError e) { }
        });
    }

    private void loadZones(String city) {
        ApiClient.services().zones(city, null).enqueue(new ApiCallback<List<RealEstateZone>>() {
            @Override public void onSuccess(List<RealEstateZone> list, PageMeta meta) {
                zones.clear();
                zoneLabels.clear();
                if (list != null) zones.addAll(list);
                for (RealEstateZone z : zones) zoneLabels.put(z.id, z.city + " · " + z.label());
                b.ddZone.setText("", false);
                Ui.dropdown(b.ddZone, zoneLabels);
                b.tilZone.setHelperText(zones.isEmpty() ? "لا توجد مناطق مسجّلة لهذه المدينة بعد" : null);
            }

            @Override public void onError(ApiError e) { Ui.error(b.getRoot(), e); }
        });
    }

    private ServiceRequestBody collect() {
        Ui.clearErrors(b.tilCity, b.tilZone, b.tilZoneCode, b.tilPropertyNumber, b.tilArea);
        ServiceRequestBody r = new ServiceRequestBody(type);
        String city = Ui.dropdownKey(b.ddCity, Labels.CITIES);
        r.propertyNumber = Ui.text(b.etPropertyNumber);
        r.notes = Ui.text(b.etNotes);
        boolean ok = true;
        if (ServiceRequest.EXTRACT.equals(type)) {
            r.city = city;
            r.zoneCode = Ui.text(b.etZoneCode);
            r.zoneName = Ui.text(b.etZoneName);
            r.ownerName = Ui.text(b.etOwner);
            if (city == null) { b.tilCity.setError(getString(R.string.error_required)); ok = false; }
            if (r.zoneCode.isEmpty() && r.zoneName.isEmpty()) { b.tilZoneCode.setError("اكتب رقم المنطقة أو اسمها"); ok = false; }
            if (r.propertyNumber.isEmpty()) { b.tilPropertyNumber.setError(getString(R.string.error_required)); ok = false; }
        } else {
            r.zoneId = Ui.dropdownKey(b.ddZone, zoneLabels);
            r.area = Ui.parseDouble(Ui.text(b.etArea));
            if (r.zoneId == null) { b.tilZone.setError(getString(R.string.error_required)); ok = false; }
            if (r.area == null || r.area <= 0) { b.tilArea.setError(getString(R.string.error_required)); ok = false; }
        }
        return ok ? r : null;
    }

    private void submit() {
        Ui.hideKeyboard(this);
        if (createdId != null) {
            payment.pay(createdId, b.btnSubmit);
            return;
        }
        ServiceRequestBody body = collect();
        if (body == null) return;
        Ui.busy(b.btnSubmit, true);
        ApiClient.services().create(body).enqueue(new ApiCallback<ServiceRequest>() {
            @Override public void onSuccess(ServiceRequest r, PageMeta meta) {
                Ui.busy(b.btnSubmit, false);
                createdId = r.id;
                b.tvFee.setText(ServiceLabels.money(r.fee, r.currency));
                payment.pay(r.id, b.btnSubmit);
            }

            @Override public void onError(ApiError e) {
                Ui.busy(b.btnSubmit, false);
                Map<String, TextInputLayout> fields = new HashMap<>();
                fields.put("city", b.tilCity);
                fields.put("zoneId", b.tilZone);
                fields.put("zoneCode", b.tilZoneCode);
                fields.put("propertyNumber", b.tilPropertyNumber);
                fields.put("area", b.tilArea);
                Ui.showFieldErrors(e, fields);
                Ui.error(b.getRoot(), e);
            }
        });
    }
}
