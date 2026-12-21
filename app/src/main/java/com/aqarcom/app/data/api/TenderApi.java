package com.aqarcom.app.data.api;

import com.aqarcom.app.data.model.*;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.*;

public interface TenderApi {

    @GET("tenders")
    Call<ApiResponse<List<Tender>>> list(@QueryMap Map<String, String> filters);

    @GET("tenders/mine")
    Call<ApiResponse<List<Tender>>> mine(@QueryMap Map<String, String> filters);

    @GET("tenders/{id}")
    Call<ApiResponse<Tender>> get(@Path("id") String id);

    @POST("tenders")
    Call<ApiResponse<Tender>> create(@Body TenderRequest body);

    @PATCH("tenders/{id}")
    Call<ApiResponse<Tender>> update(@Path("id") String id, @Body TenderRequest body);

    @POST("tenders/{id}/publish")
    Call<ApiResponse<Tender>> publish(@Path("id") String id);

    @POST("tenders/{id}/extend")
    Call<ApiResponse<Tender>> extend(@Path("id") String id, @Body DeadlineRequest body);

    @POST("tenders/{id}/cancel")
    Call<ApiResponse<Tender>> cancel(@Path("id") String id, @Body ReasonRequest body);

    @Multipart
    @POST("tenders/{id}/documents")
    Call<ApiResponse<TenderDocument>> uploadDocument(@Path("id") String id, @Part MultipartBody.Part file, @Part("note") RequestBody note);

    @POST("tenders/{id}/documents")
    Call<ApiResponse<TenderDocument>> attachUploadedDocument(@Path("id") String id, @Body UploadIdRequest body);

    @GET("tenders/{id}/documents")
    Call<ApiResponse<List<TenderDocument>>> documents(@Path("id") String id);

    @Streaming
    @GET("tenders/{id}/documents/latest/download")
    Call<ResponseBody> downloadLatest(@Path("id") String id);

    @Streaming
    @GET("tenders/{id}/documents/{version}/download")
    Call<ResponseBody> downloadVersion(@Path("id") String id, @Path("version") int version);

    @POST("tenders/{id}/bids")
    Call<ApiResponse<Bid>> submitBid(@Path("id") String id, @Body BidRequest body);

    @GET("tenders/{id}/bids")
    Call<ApiResponse<TenderBids>> bids(@Path("id") String id);

    @GET("tenders/{id}/shortlist")
    Call<ApiResponse<Shortlist>> shortlist(@Path("id") String id);

    @POST("tenders/{id}/award")
    Call<ApiResponse<Tender>> award(@Path("id") String id, @Body AwardRequest body);
}