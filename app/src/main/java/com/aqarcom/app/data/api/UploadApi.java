package com.aqarcom.app.data.api;

import com.aqarcom.app.data.model.*;

import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.*;

public interface UploadApi {
    @POST("uploads")
    Call<ApiResponse<UploadSession>> init(@Body UploadInitRequest body);

    @GET("uploads/{id}")
    Call<ApiResponse<UploadSession>> status(@Path("id") String id);

    @PUT("uploads/{id}/chunks/{index}")
    Call<ApiResponse<UploadSession>> putChunk(@Path("id") String id, @Path("index") int index, @Body RequestBody chunk);
}