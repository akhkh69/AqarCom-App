package com.aqarcom.app.ui.services;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.model.ServiceRequest;
import com.aqarcom.app.data.model.ServiceSettings;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.data.network.TokenManager;
import com.aqarcom.app.databinding.ActivityServicesBinding;
import com.aqarcom.app.ui.base.BaseActivity;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Ui;
import com.aqarcom.app.ui.property.FeaturedPayment;

public class ServicesActivity extends BaseActivity {
    private ActivityServicesBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityServicesBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        setupToolbar(b.toolbar, getString(R.string.services_title), true);
        b.swipe.setColorSchemeResources(R.color.aq_blue, R.color.aq_gold);
        b.swipe.setOnRefreshListener(this::load);

        b.cardExtract.setOnClickListener(v -> startActivity(ServiceFormActivity.intent(this, ServiceRequest.EXTRACT)));
        b.cardValue.setOnClickListener(v -> startActivity(ServiceFormActivity.intent(this, ServiceRequest.MARKET_VALUE)));
        b.cardTax.setVisibility(ServiceLabels.canPayTax(TokenManager.get(this)) ? View.VISIBLE : View.GONE);
        b.cardTax.setOnClickListener(v -> TaxPicker.pick(this, b.getRoot()));
        b.btnMyRequests.setOnClickListener(v -> startActivity(new Intent(this, MyServiceRequestsActivity.class)));
        load();
    }

    private void load() {
        b.swipe.setRefreshing(true);
        ApiClient.services().settings().enqueue(new ApiCallback<ServiceSettings>() {
            @Override public void onSuccess(ServiceSettings s, PageMeta meta) {
                b.swipe.setRefreshing(false);
                b.tvDisabled.setVisibility(s.paymentsEnabled && FeaturedPayment.isEnabled() ? View.GONE : View.VISIBLE);
                b.tvExtractPrice.setText("السعر: " + ServiceLabels.money(s.registryExtractFee, s.currency));
                b.tvValuePrice.setText("السعر: " + ServiceLabels.money(s.marketValueFee, s.currency));
                b.tvTaxPrice.setText("النسبة الحالية: " + Fmt.percent(s.taxRatePercent) + " من القيمة الرائجة");
            }

            @Override public void onError(ApiError e) {
                b.swipe.setRefreshing(false);
                Ui.error(b.getRoot(), e);
            }
        });
    }
}
