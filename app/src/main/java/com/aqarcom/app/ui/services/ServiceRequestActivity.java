package com.aqarcom.app.ui.services;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.model.ServiceRequest;
import com.aqarcom.app.data.model.ServiceRequestBody;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.data.network.TokenManager;
import com.aqarcom.app.databinding.ActivityServiceRequestBinding;
import com.aqarcom.app.ui.base.BaseActivity;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Ui;

public class ServiceRequestActivity extends BaseActivity {
    private static final String EXTRA_ID = "id";
    private static final String EXTRA_TAX = "start_tax";

    private ActivityServiceRequestBinding b;
    private String id;
    private ServiceRequest current;
    private ServicePayment payment;
    private boolean startTax;

    public static Intent intent(Context c, String id) {
        return new Intent(c, ServiceRequestActivity.class).putExtra(EXTRA_ID, id);
    }

    public static Intent taxIntent(Context c, String marketValueRequestId) {
        return intent(c, marketValueRequestId).putExtra(EXTRA_TAX, true);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityServiceRequestBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        id = getIntent().getStringExtra(EXTRA_ID);
        startTax = getIntent().getBooleanExtra(EXTRA_TAX, false);
        setupToolbar(b.toolbar, getString(R.string.service_details), true);
        payment = new ServicePayment(this, b.getRoot(), paid -> load());
        b.swipe.setColorSchemeResources(R.color.aq_blue, R.color.aq_gold);
        b.swipe.setOnRefreshListener(this::load);
        b.btnPay.setOnClickListener(v -> payment.pay(id, b.btnPay));
        b.btnCancel.setOnClickListener(v -> cancel());
        b.btnPayTax.setOnClickListener(v -> startTax());
        b.btnDownload.setOnClickListener(v -> {
            if (current == null || current.document == null) return;
            FileOpener.downloadAndOpen(this, b.getRoot(), ApiClient.services().document(id), current.document.originalName, current.document.mimeType);
        });
        load();
    }

    private void load() {
        b.swipe.setRefreshing(true);
        ApiClient.services().get(id).enqueue(new ApiCallback<ServiceRequest>() {
            @Override public void onSuccess(ServiceRequest r, PageMeta meta) {
                b.swipe.setRefreshing(false);
                current = r;
                bind(r);
                if (startTax) {
                    startTax = false;
                    if (b.btnPayTax.getVisibility() == View.VISIBLE) startTax();
                }
            }

            @Override public void onError(ApiError e) {
                b.swipe.setRefreshing(false);
                Ui.error(b.getRoot(), e);
            }
        });
    }

    private void bind(ServiceRequest r) {
        ServiceLabels.statusPill(b.tvStatus, r.status);
        b.tvDate.setText(Fmt.dateTime(r.createdAt));
        b.tvType.setText(ServiceLabels.type(r.type));

        StringBuilder d = new StringBuilder();
        if (r.details != null) {
            line(d, "المدينة", r.details.city);
            line(d, "رقم المنطقة العقارية", r.details.zoneCode);
            line(d, "اسم المنطقة", r.details.zoneName);
            line(d, "رقم العقار", r.details.propertyNumber);
            if (r.details.area != null) line(d, "المساحة", Fmt.area(r.details.area));
            line(d, "اسم المالك", r.details.ownerName);
            line(d, "ملاحظات", r.details.notes);
        }
        if (r.tax != null && r.tax.marketValue != null) {
            line(d, "القيمة الرائجة المعتمدة", ServiceLabels.money(r.tax.marketValue, r.currency));
            line(d, "نسبة الضريبة", Fmt.percent(r.tax.ratePercent == null ? 0 : r.tax.ratePercent));
        }
        line(d, ServiceRequest.TAX.equals(r.type) ? "مبلغ الضريبة" : "رسم الخدمة", ServiceLabels.money(r.fee, r.currency));
        if (r.paidAt != null) line(d, "تاريخ الدفع", Fmt.dateTime(r.paidAt));
        b.tvDetails.setText(d.toString().trim());

        b.cardResult.setVisibility(View.GONE);
        b.btnDownload.setVisibility(View.GONE);
        if (ServiceRequest.MARKET_VALUE.equals(r.type) && r.isCompleted() && r.result != null && r.result.marketValue != null) {
            b.cardResult.setVisibility(View.VISIBLE);
            b.tvResultLabel.setText("القيمة الرائجة");
            b.tvResultValue.setText(ServiceLabels.money(r.result.marketValue, r.currency));
            String info = Boolean.TRUE.equals(r.result.estimated)
                    ? "قيمة تقديرية: سعر المتر في المنطقة " + ServiceLabels.money(r.result.pricePerSqm == null ? 0 : r.result.pricePerSqm, r.currency) + " × المساحة."
                    : "قيمة معتمدة بعد مراجعة فريق عقاركم.";
            if (r.result.note != null && !r.result.note.isEmpty()) info += "\n" + r.result.note;
            b.tvResultInfo.setText(info);
        } else if (ServiceRequest.EXTRACT.equals(r.type)) {
            b.cardResult.setVisibility(View.VISIBLE);
            b.tvResultLabel.setText("إخراج القيد");
            b.tvResultValue.setText(r.isCompleted() ? "جاهز للتنزيل" : "processing".equals(r.status) ? "قيد المعالجة" : "—");
            b.tvResultInfo.setText(r.isCompleted()
                    ? (r.result != null && r.result.note != null && !r.result.note.isEmpty() ? r.result.note : "تم رفع الملف بتاريخ " + Fmt.dateTime(r.completedAt))
                    : "processing".equals(r.status) ? "يصلك إشعار عندما يرفع فريق عقاركم ملف إخراج القيد." : "ادفع رسم الخدمة ليبدأ تنفيذ الطلب.");
            b.btnDownload.setVisibility(r.isCompleted() && r.document != null ? View.VISIBLE : View.GONE);
        } else if (ServiceRequest.TAX.equals(r.type) && r.isCompleted()) {
            b.cardResult.setVisibility(View.VISIBLE);
            b.tvResultLabel.setText("إيصال دفع الضريبة");
            b.tvResultValue.setText(ServiceLabels.money(r.fee, r.currency));
            b.tvResultInfo.setText("رقم الطلب: " + r.id + "\nتاريخ الدفع: " + Fmt.dateTime(r.paidAt));
        }

        boolean rejected = "rejected".equals(r.status);
        b.tvRejection.setVisibility(rejected ? View.VISIBLE : View.GONE);
        if (rejected) b.tvRejection.setText("تم رفض الطلب: " + (r.rejectionReason == null ? "" : r.rejectionReason));

        b.btnPay.setVisibility(r.isPendingPayment() ? View.VISIBLE : View.GONE);
        b.btnPay.setText("ادفع " + ServiceLabels.money(r.fee, r.currency));
        b.btnCancel.setVisibility(r.isPendingPayment() ? View.VISIBLE : View.GONE);
        boolean taxable = ServiceRequest.MARKET_VALUE.equals(r.type) && r.isCompleted()
                && ServiceLabels.canPayTax(TokenManager.get(this)) && isMine(r);
        b.btnPayTax.setVisibility(taxable ? View.VISIBLE : View.GONE);
    }

    private boolean isMine(ServiceRequest r) {
        com.aqarcom.app.data.model.User me = TokenManager.get(this).getUser();
        return me != null && r.user instanceof String && me.id.equals(r.user);
    }

    private static void line(StringBuilder sb, String label, String value) {
        if (value == null || value.trim().isEmpty()) return;
        sb.append(label).append(": ").append(value).append('\n');
    }

    private void cancel() {
        Ui.confirm(this, getString(R.string.service_cancel), "سيُلغى الطلب ولن تتمكن من دفعه لاحقاً.", getString(R.string.confirm),
                () -> ApiClient.services().cancel(id).enqueue(new ApiCallback<ServiceRequest>() {
                    @Override public void onSuccess(ServiceRequest r, PageMeta meta) {
                        current = r;
                        bind(r);
                        Ui.snack(b.getRoot(), "تم إلغاء الطلب");
                    }

                    @Override public void onError(ApiError e) { Ui.error(b.getRoot(), e); }
                }));
    }

    private void startTax() {
        ServiceRequestBody body = new ServiceRequestBody(ServiceRequest.TAX);
        body.marketValueRequestId = id;
        Ui.busy(b.btnPayTax, true);
        ApiClient.services().create(body).enqueue(new ApiCallback<ServiceRequest>() {
            @Override public void onSuccess(ServiceRequest tax, PageMeta meta) {
                Ui.busy(b.btnPayTax, false);
                String msg = "القيمة الرائجة: " + ServiceLabels.money(tax.tax.marketValue, tax.currency)
                        + "\nنسبة الضريبة: " + Fmt.percent(tax.tax.ratePercent)
                        + "\n\nالمبلغ المطلوب: " + ServiceLabels.money(tax.fee, tax.currency);
                Ui.confirm(ServiceRequestActivity.this, getString(R.string.service_tax), msg, "ادفع الآن",
                        () -> startActivity(ServiceRequestActivity.intent(ServiceRequestActivity.this, tax.id).putExtra("auto_pay", true)));
            }

            @Override public void onError(ApiError e) {
                Ui.busy(b.btnPayTax, false);
                Ui.error(b.getRoot(), e);
            }
        });
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        if (savedInstanceState == null && getIntent().getBooleanExtra("auto_pay", false)) {
            b.getRoot().post(() -> payment.pay(id, b.btnPay));
        }
    }
}
