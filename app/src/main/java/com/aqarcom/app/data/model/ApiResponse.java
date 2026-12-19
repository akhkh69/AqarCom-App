package com.aqarcom.app.data.model;

public class ApiResponse<T> {

    public boolean success;


    public T data;


    public PageMeta meta;


    public ApiError error;
}