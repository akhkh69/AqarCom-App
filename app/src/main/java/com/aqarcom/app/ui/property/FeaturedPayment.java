package com.aqarcom.app.ui.property;

import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.aqarcom.app.BuildConfig;
import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.FeaturePlan;
import com.aqarcom.app.data.model.FeatureRequest;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.model.PaymentIntentResult;
import com.aqarcom.app.data.model.PaymentStatus;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Ui;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.stripe.android.paymentsheet.PaymentSheet;
import com.stripe.android.paymentsheet.PaymentSheetResult;

import java.util.List;
import java.util.Locale;

public class FeaturedPayment {
    public interface Listener { void onFeatureChanged(); }

    private static final int SYNC_ATTEMPTS = 4;
    private static final long SYNC_DELAY_MS = 2000;

    private final AppCompatActivity activity;
    private final View anchor;
    private final Listener listener;
    private final PaymentSheet sheet;
    private final Handler main = new Handler(Looper.getMainLooper());
    private String paymentId;

    public FeaturedPayment(AppCompatActivity activity, View anchor, Listener listener) {
        this.activity = activity;
        this.anchor = anchor;
        this.listener = listener;
        this.sheet = new PaymentSheet(activity, this::onResult);
    }

    public static boolean isEnabled() {
        return !BuildConfig.STRIPE_PUBLISHABLE_KEY.isEmpty();
    }

    public void start(String propertyId, MaterialButton button) {
        if (!isEnabled()) {
            Ui.snack(anchor, activity.getString(R.string.payments_disabled));
            return;
        }
        Ui.busy(button, true);
        ApiClient.payments().plans().enqueue(new ApiCallback<List<FeaturePlan>>() {
            @Override public void onSuccess(List<FeaturePlan> plans, PageMeta meta) {
                if (gone()) return;
                Ui.busy(button, false);
                if (plans == null || plans.isEmpty()) Ui.snack(anchor, activity.getString(R.string.payments_disabled));
                else choosePlan(propertyId, plans, button);
            }
            @Override public void onError(ApiError e) {
                if (gone()) return;
                Ui.busy(button, false);
                Ui.error(anchor, e);
            }
        });
    }

    private void choosePlan(String propertyId, List<FeaturePlan> plans, MaterialButton button) {
        String[] labels = new String[plans.size()];
        for (int i = 0; i < plans.size(); i++) {
            FeaturePlan p = plans.get(i);
            labels[i] = p.label + "  —  " + Fmt.money(p.amount, upper(p.currency));
        }
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.feature_choose_plan)
                .setItems(labels, (d, which) -> createIntent(propertyId, plans.get(which), button))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void createIntent(String propertyId, FeaturePlan plan, MaterialButton button) {
        Ui.busy(button, true);
        ApiClient.payments().createFeaturedIntent(new FeatureRequest(propertyId, plan.id))
                .enqueue(new ApiCallback<PaymentIntentResult>() {
                    @Override public void onSuccess(PaymentIntentResult r, PageMeta meta) {
                        if (gone()) return;
                        Ui.busy(button, false);
                        paymentId = r.paymentId;
                        PaymentSheet.Configuration config =
                                new PaymentSheet.Configuration.Builder(activity.getString(R.string.app_name)).build();
                        sheet.presentWithPaymentIntent(r.clientSecret, config);
                    }
                    @Override public void onError(ApiError e) {
                        if (gone()) return;
                        Ui.busy(button, false);
                        Ui.error(anchor, e);
                    }
                });
    }

    private void onResult(PaymentSheetResult result) {
        if (result instanceof PaymentSheetResult.Completed) {
            Ui.snack(anchor, activity.getString(R.string.payment_processing));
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
                    Ui.snack(anchor, activity.getString(R.string.feature_activated, Fmt.date(s.featuredUntil)));
                    listener.onFeatureChanged();
                } else if (attempt < SYNC_ATTEMPTS) {
                    main.postDelayed(() -> sync(attempt + 1), SYNC_DELAY_MS);
                } else {
                    Ui.snack(anchor, activity.getString(R.string.payment_pending));
                    listener.onFeatureChanged();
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

    private static String upper(String currency) {
        return currency == null ? null : currency.toUpperCase(Locale.US);
    }
}