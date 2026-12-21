package com.aqarcom.app.data.api;

import com.aqarcom.app.data.model.*;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.*;

public interface PropertyApi {

    @GET("properties")
    Call<ApiResponse<List<Property>>> search(@QueryMap Map<String, String> filters);

    @GET("properties/map")
    Call<ApiResponse<List<MapPin>>> mapPins(@Query("swLat") double swLat, @Query("swLng") double swLng,
                                            @Query("neLat") double neLat, @Query("neLng") double neLng,
                                            @QueryMap Map<String, String> filters);

    @GET("properties/{id}")
    Call<ApiResponse<Property>> get(@Path("id") String id);

    @GET("properties/mine")
    Call<ApiResponse<List<Property>>> mine(@Query("page") Integer page, @Query("limit") Integer limit, @Query("status") String status);

    @POST("properties")
    Call<ApiResponse<Property>> create(@Body PropertyRequest body);

    @PATCH("properties/{id}")
    Call<ApiResponse<Property>> update(@Path("id") String id, @Body PropertyRequest body);

    @DELETE("properties/{id}")
    Call<ApiResponse<MessageResult>> delete(@Path("id") String id);

    @Multipart
    @POST("properties/{id}/images")
    Call<ApiResponse<Property>> uploadImages(@Path("id") String id, @Part List<MultipartBody.Part> images);

    @DELETE("properties/{id}/images/{imageId}")
    Call<ApiResponse<Property>> deleteImage(@Path("id") String id, @Path("imageId") String imageId);

    @GET("properties/{id}/contact")
    Call<ApiResponse<ContactInfo>> contact(@Path("id") String id);

    @GET("properties/favorites")
    Call<ApiResponse<List<Property>>> favorites(@Query("page") Integer page, @Query("limit") Integer limit);

    @POST("properties/{id}/favorite")
    Call<ApiResponse<MessageResult>> addFavorite(@Path("id") String id);

    @DELETE("properties/{id}/favorite")
    Call<ApiResponse<MessageResult>> removeFavorite(@Path("id") String id);
}