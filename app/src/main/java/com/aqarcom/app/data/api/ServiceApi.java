package com.aqarcom.app.data.api;

import com.aqarcom.app.data.model.*;

import java.util.List;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.*;

public interface ServiceApi {
    @GET("services/settings")
    Call<ApiResponse<ServiceSettings>> settings();

    @GET("services/zones")
    Call<ApiResponse<List<RealEstateZone>>> zones(@Query("city") String city, @Query("q") String q);

    @POST("services/requests")
    Call<ApiResponse<ServiceRequest>> create(@Body ServiceRequestBody body);

    @GET("services/requests/mine")
    Call<ApiResponse<List<ServiceRequest>>> mine(@QueryMap Map<String, String> filters);

    @GET("services/requests/{id}")
    Call<ApiResponse<ServiceRequest>> get(@Path("id") String id);

    @POST("services/requests/{id}/pay")
    Call<ApiResponse<PaymentIntentResult>> pay(@Path("id") String id);

    @POST("services/requests/{id}/cancel")
    Call<ApiResponse<ServiceRequest>> cancel(@Path("id") String id);

    @Streaming
    @GET("services/requests/{id}/document")
    Call<ResponseBody> document(@Path("id") String id);
}
