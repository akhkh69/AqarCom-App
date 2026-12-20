package com.aqarcom.app.data.network;

public final class ApiConfig {
    public static final String BASE_URL = com.aqarcom.app.BuildConfig.API_BASE_URL;
    public static final int CONNECT_TIMEOUT_SEC = 20;
    public static final int READ_TIMEOUT_SEC = 60;
    public static final int WRITE_TIMEOUT_SEC = 120;

    private ApiConfig() {}
}