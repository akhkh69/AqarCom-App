package com.aqarcom.app.data.model;

public class PaymentStatus {
    public String id;
    public String status;
    public String featuredUntil;
    public String purpose;
    public String serviceRequestId;

    public boolean isPaid() { return "paid".equals(status); }
}