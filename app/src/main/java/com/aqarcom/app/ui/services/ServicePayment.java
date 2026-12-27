package com.aqarcom.app.ui.services;

import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.model.PaymentIntentResult;
import com.aqarcom.app.data.model.PaymentStatus;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.ui.common.Ui;
import com.aqarcom.app.ui.property.FeaturedPayment;
import com.google.android.material.button.MaterialButton;
import com.stripe.android.paymentsheet.PaymentSheet;
import com.stripe.android.paymentsheet.PaymentSheetResult;

public class ServicePayment {
    public interface Listener { void onPaymentFinished(boolean paid); }

    private static final int SYNC_ATTEMPTS = 5;
    private static final long SYNC_DELAY_MS = 2000;

    private final AppCompatActivity activity;
    private final View anchor;
    private final Listener listener;
    private final PaymentSheet sheet;
    private final Handler main = new Handler(Looper.getMainLooper());
    private String paymentId;

    public ServicePayment(AppCompatActivity activity, View anchor, Listener listener) {
        this.activity = activity;
        this.anchor = anchor;
        this.listener = listener;
        this.sheet = new PaymentSheet(activity, this::onResult);
    }

    public void pay(String requestId, MaterialButton button) {
        if (!FeaturedPayment.isEnabled()) {
            Ui.snack(anchor, activity.getString(R.string.payments_disabled));
            return;
        }
        if (button != null) Ui.busy(button, true);
        ApiClient.services().pay(requestId).enqueue(new ApiCallback<PaymentIntentResult>() {
            @Override public void onSuccess(PaymentIntentResult r, PageMeta meta) {
                if (gone()) return;
                if (button != null) Ui.busy(button, false);
                paymentId = r.paymentId;
                PaymentSheet.Configuration config =
                        new PaymentSheet.Configuration.Builder(activity.getString(R.string.app_name)).build();
                sheet.presentWithPaymentIntent(r.clientSecret, config);
            }

            @Override public void onError(ApiError e) {
                if (gone()) return;
                if (button != null) Ui.busy(button, false);
                Ui.error(anchor, e);
            }
        });
    }

    private void onResult(PaymentSheetResult result) {
        if (result instanceof PaymentSheetResult.Completed) {
            Ui.snack(anchor, "تم الدفع، جارٍ تأكيد العملية…");
            sync(1);
        } else if (result instanceof PaymentSheetResult.Failed) {
            ApiError e = new ApiError();
            e.code = "PAYMENT_FAILED";
            Throwable t = ((PaymentSheetResult.Failed) result).getError();
            e.message = activity.getString(R.string.payment_failed)
                    + (t != null && t.getLocalizedMessage() != null ? ": " + t.getLocalizedMessage() : "");
            Ui.error(anchor, e);
        }
    }

    private void sync(int attempt) {
        if (paymentId == null) return;
        ApiClient.payments().sync(paymentId).enqueue(new ApiCallback<PaymentStatus>() {
            @Override public void onSuccess(PaymentStatus s, PageMeta meta) {
                if (gone()) return;
                if (s.isPaid()) {
                    Ui.snack(anchor, "تم الدفع بنجاح");
                    listener.onPaymentFinished(true);
                } else if (attempt < SYNC_ATTEMPTS) {
                    main.postDelayed(() -> sync(attempt + 1), SYNC_DELAY_MS);
                } else {
                    Ui.snack(anchor, "تم استلام الدفع، سيُحدَّث الطلب خلال لحظات");
                    listener.onPaymentFinished(false);
                }
            }

            @Override public void onError(ApiError e) {
                if (gone()) return;
                Ui.error(anchor, e);
            }
        });
    }

    private boolean gone() {
        return activity.isFinishing() || activity.isDestroyed();
    }
}
