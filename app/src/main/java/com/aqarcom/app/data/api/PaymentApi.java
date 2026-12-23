package com.aqarcom.app.data.api;

import com.aqarcom.app.data.model.ApiResponse;
import com.aqarcom.app.data.model.FeaturePlan;
import com.aqarcom.app.data.model.FeatureRequest;
import com.aqarcom.app.data.model.PaymentIntentResult;
import com.aqarcom.app.data.model.PaymentStatus;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface PaymentApi {
    @GET("payments/plans")
    Call<ApiResponse<List<FeaturePlan>>> plans();

    @POST("payments/featured")
    Call<ApiResponse<PaymentIntentResult>> createFeaturedIntent(@Body FeatureRequest body);

    @POST("payments/{id}/sync")
    Call<ApiResponse<PaymentStatus>> sync(@Path("id") String paymentId);
}