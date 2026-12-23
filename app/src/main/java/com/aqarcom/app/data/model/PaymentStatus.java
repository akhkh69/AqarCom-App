package com.aqarcom.app.data.model;

public class PaymentStatus {
    public String id;
    public String status;
    public String featuredUntil;

    public boolean isPaid() { return "paid".equals(status); }
}