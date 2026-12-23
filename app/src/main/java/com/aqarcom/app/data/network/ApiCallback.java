package com.aqarcom.app.data.network;

import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.ApiResponse;
import com.aqarcom.app.data.model.PageMeta;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public abstract class ApiCallback<T> implements Callback<ApiResponse<T>> {

    public abstract void onSuccess(T data, PageMeta meta);

    public abstract void onError(ApiError error);

    @Override
    public void onResponse(Call<ApiResponse<T>> call, Response<ApiResponse<T>> response) {
        ApiResponse<T> body = response.body();
        if (response.isSuccessful() && body != null && body.success) {
            onSuccess(body.data, body.meta);
        } else if (response.isSuccessful() && body != null && body.error != null) {
            body.error.httpStatus = response.code();
            onError(body.error);
        } else {
            onError(ErrorParser.parse(response));
        }
    }

    @Override
    public void onFailure(Call<ApiResponse<T>> call, Throwable t) {
        if (!call.isCanceled()) onError(ErrorParser.fromThrowable(t));
    }
}