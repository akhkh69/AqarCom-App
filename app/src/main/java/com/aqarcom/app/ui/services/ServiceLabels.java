package com.aqarcom.app.ui.services;

import android.widget.TextView;

import com.aqarcom.app.data.model.ServiceRequest;
import com.aqarcom.app.data.network.TokenManager;
import com.aqarcom.app.data.model.User;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Ui;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class ServiceLabels {
    private ServiceLabels() {}

    public static final Map<String, String> TYPES = new LinkedHashMap<>();
    public static final Map<String, String> STATUS = new LinkedHashMap<>();

    static {
        TYPES.put(ServiceRequest.EXTRACT, "إخراج قيد عقاري");
        TYPES.put(ServiceRequest.MARKET_VALUE, "القيمة الرائجة");
        TYPES.put(ServiceRequest.TAX, "الضريبة العقارية");
        STATUS.put("pending_payment", "بانتظار الدفع");
        STATUS.put("processing", "قيد المعالجة");
        STATUS.put("completed", "مكتمل");
        STATUS.put("rejected", "مرفوض");
        STATUS.put("canceled", "ملغى");
    }

    public static String type(String t) {
        String v = TYPES.get(t);
        return v == null ? (t == null ? "" : t) : v;
    }

    public static void statusPill(TextView tv, String status) {
        Ui.Tone tone;
        switch (status == null ? "" : status) {
            case "completed": tone = Ui.Tone.ACTIVE; break;
            case "processing": tone = Ui.Tone.BLUE; break;
            case "pending_payment": tone = Ui.Tone.PENDING; break;
            case "rejected": tone = Ui.Tone.DANGER; break;
            default: tone = Ui.Tone.NEUTRAL;
        }
        String label = STATUS.get(status);
        Ui.pill(tv, label == null ? status : label, tone);
    }

    public static String money(double amount, String currency) {
        return Fmt.money(amount, currency == null ? "USD" : currency.toUpperCase(Locale.US));
    }

    public static String place(ServiceRequest r) {
        if (r.details == null) return "";
        StringBuilder sb = new StringBuilder();
        if (r.details.city != null) sb.append(r.details.city);
        if (r.details.zoneCode != null && !r.details.zoneCode.isEmpty()) sb.append(sb.length() > 0 ? " · " : "").append("منطقة ").append(r.details.zoneCode);
        if (r.details.zoneName != null && !r.details.zoneName.isEmpty()) sb.append(sb.length() > 0 ? " · " : "").append(r.details.zoneName);
        if (r.details.propertyNumber != null && !r.details.propertyNumber.isEmpty()) sb.append(" · عقار ").append(r.details.propertyNumber);
        return sb.toString();
    }

    public static boolean canPayTax(TokenManager tm) {
        User u = tm.getUser();
        return u != null && (TokenManager.Roles.USER.equals(u.role) || TokenManager.Roles.PROPERTY_OWNER.equals(u.role));
    }
}
