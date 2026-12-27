package com.aqarcom.app.data.api;

import com.aqarcom.app.data.model.*;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.*;

public interface AdminApi {
    @GET("admin/stats")
    Call<ApiResponse<JsonObject>> stats();

    @GET("admin/review-queue")
    Call<ApiResponse<List<JsonObject>>> reviewQueue(@QueryMap Map<String, String> filters);

    @POST("admin/properties/{id}/moderate")
    Call<ApiResponse<JsonObject>> moderateProperty(@Path("id") String id, @Body ModerateRequest body);

    @POST("admin/tenders/{id}/moderate")
    Call<ApiResponse<JsonObject>> moderateTender(@Path("id") String id, @Body ModerateRequest body);

    @GET("admin/users")
    Call<ApiResponse<List<User>>> users(@QueryMap Map<String, String> filters);

    @GET("admin/users/{id}")
    Call<ApiResponse<JsonObject>> user(@Path("id") String id);

    @POST("admin/users")
    Call<ApiResponse<User>> createUser(@Body AdminUserRequest body);

    @PATCH("admin/users/{id}")
    Call<ApiResponse<User>> updateUser(@Path("id") String id, @Body AdminUserRequest body);

    @DELETE("admin/users/{id}")
    Call<ApiResponse<JsonObject>> deleteUser(@Path("id") String id);

    @POST("admin/users/{id}/password")
    Call<ApiResponse<JsonObject>> setPassword(@Path("id") String id, @Body NewPasswordRequest body);

    @POST("admin/users/{id}/{action}")
    Call<ApiResponse<User>> userAction(@Path("id") String id, @Path("action") String action, @Body ReasonRequest body);

    @POST("admin/users/{id}/role")
    Call<ApiResponse<User>> changeRole(@Path("id") String id, @Body RoleRequest body);

    @GET("admin/properties")
    Call<ApiResponse<List<JsonObject>>> properties(@QueryMap Map<String, String> filters);

    @GET("admin/tenders")
    Call<ApiResponse<List<JsonObject>>> tenders(@QueryMap Map<String, String> filters);

    @GET("admin/bids")
    Call<ApiResponse<List<JsonObject>>> bids(@QueryMap Map<String, String> filters);

    @PATCH("admin/bids/{id}")
    Call<ApiResponse<JsonObject>> updateBid(@Path("id") String id, @Body BidRequest body);

    @DELETE("admin/bids/{id}")
    Call<ApiResponse<JsonObject>> deleteBid(@Path("id") String id);

    @GET("admin/payments")
    Call<ApiResponse<List<JsonObject>>> payments(@QueryMap Map<String, String> filters);

    @GET("admin/verifications")
    Call<ApiResponse<List<JsonObject>>> verifications(@Query("status") String status, @Query("page") Integer page);

    @GET("admin/verifications/{id}")
    Call<ApiResponse<JsonObject>> verification(@Path("id") String id);

    @Streaming
    @GET("admin/verifications/{id}/documents/{docId}")
    Call<ResponseBody> verificationDocument(@Path("id") String id, @Path("docId") String docId);

    @POST("admin/verifications/{id}/decision")
    Call<ApiResponse<VerificationRequest>> decide(@Path("id") String id, @Body VerificationDecisionRequest body);

    @DELETE("admin/verifications/{id}")
    Call<ApiResponse<JsonObject>> deleteVerification(@Path("id") String id);

    @GET("admin/service-settings")
    Call<ApiResponse<ServiceSettings>> serviceSettings();

    @PATCH("admin/service-settings")
    Call<ApiResponse<ServiceSettings>> updateServiceSettings(@Body ServiceSettingsRequest body);

    @GET("admin/zones")
    Call<ApiResponse<List<RealEstateZone>>> zones(@QueryMap Map<String, String> filters);

    @POST("admin/zones")
    Call<ApiResponse<RealEstateZone>> createZone(@Body RealEstateZone body);

    @PATCH("admin/zones/{id}")
    Call<ApiResponse<RealEstateZone>> updateZone(@Path("id") String id, @Body RealEstateZone body);

    @DELETE("admin/zones/{id}")
    Call<ApiResponse<JsonObject>> deleteZone(@Path("id") String id);

    @GET("admin/service-requests")
    Call<ApiResponse<List<ServiceRequest>>> serviceRequests(@QueryMap Map<String, String> filters);

    @Multipart
    @POST("admin/service-requests/{id}/document")
    Call<ApiResponse<ServiceRequest>> uploadExtract(@Path("id") String id, @Part MultipartBody.Part file, @Part("note") RequestBody note);

    @POST("admin/service-requests/{id}/reject")
    Call<ApiResponse<ServiceRequest>> rejectServiceRequest(@Path("id") String id, @Body ReasonRequest body);

    @PATCH("admin/service-requests/{id}/market-value")
    Call<ApiResponse<ServiceRequest>> adjustMarketValue(@Path("id") String id, @Body MarketValueRequest body);
}
