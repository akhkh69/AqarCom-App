package com.aqarcom.app;

import android.app.Application;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.ui.auth.LoginActivity;
import com.stripe.android.PaymentConfiguration;

import org.osmdroid.config.Configuration;

public class AqarComApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(BuildConfig.APPLICATION_ID);
        if (!BuildConfig.STRIPE_PUBLISHABLE_KEY.isEmpty()) {
            PaymentConfiguration.init(this, BuildConfig.STRIPE_PUBLISHABLE_KEY);
        }
        ApiClient.init(this, () -> new Handler(Looper.getMainLooper()).post(() -> {
            Intent i = new Intent(this, LoginActivity.class)
                    .putExtra(LoginActivity.EXTRA_SESSION_EXPIRED, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        }));
    }
}