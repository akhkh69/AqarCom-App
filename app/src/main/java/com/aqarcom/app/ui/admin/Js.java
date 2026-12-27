package com.aqarcom.app.ui.admin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class Js {
    private Js() {}

    public static JsonObject obj(JsonObject o, String key) {
        if (o == null || !o.has(key) || !o.get(key).isJsonObject()) return null;
        return o.getAsJsonObject(key);
    }

    public static String str(JsonObject o, String key) {
        if (o == null || !o.has(key)) return null;
        JsonElement e = o.get(key);
        if (e == null || e.isJsonNull()) return null;
        if (e.isJsonPrimitive()) return e.getAsString();
        if (e.isJsonObject() && e.getAsJsonObject().has("id")) return str(e.getAsJsonObject(), "id");
        return null;
    }

    public static String str(JsonObject o, String key, String sub) {
        return str(obj(o, key), sub);
    }

    public static double num(JsonObject o, String key) {
        try { return o != null && o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsDouble() : 0; } catch (Exception e) { return 0; }
    }

    public static int count(JsonObject o, String... path) {
        JsonObject cur = o;
        for (int i = 0; i < path.length - 1; i++) cur = obj(cur, path[i]);
        return (int) num(cur, path[path.length - 1]);
    }

    public static boolean bool(JsonObject o, String key) {
        try { return o != null && o.has(key) && !o.get(key).isJsonNull() && o.get(key).getAsBoolean(); } catch (Exception e) { return false; }
    }

    public static String id(JsonObject o) {
        String id = str(o, "id");
        return id != null ? id : str(o, "_id");
    }

    public static String firstNonEmpty(String... values) {
        for (String v : values) if (v != null && !v.trim().isEmpty()) return v;
        return "—";
    }
}
