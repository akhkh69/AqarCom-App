package com.aqarcom.app.data.model;

import com.google.gson.JsonObject;

public class AppNotification {
    public String id;
    public String type;
    public String title;
    public String body;
    public JsonObject data;
    public String readAt;
    public String createdAt;

    public boolean isRead() { return readAt != null; }
}