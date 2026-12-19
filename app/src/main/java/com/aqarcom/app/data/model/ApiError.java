package com.aqarcom.app.data.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class ApiError {
    public String code;
  public String message;
  public JsonObject details;

     public transient int httpStatus;


    public List<String> fieldNames() {
        List<String> out = new ArrayList<>();
        if (details != null && details.has("fields")) {
            for (JsonElement e : details.getAsJsonArray("fields")) {
                out.add(e.getAsJsonObject().get("field").getAsString());
            }
        } else if (details != null && details.has("field")) {
            out.add(details.get("field").getAsString());
        }
        return out;
    }
}