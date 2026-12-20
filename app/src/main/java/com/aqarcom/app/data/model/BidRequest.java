package com.aqarcom.app.data.model;

public class BidRequest {
    public Double totalPrice;
    public Integer durationDays;
    public String notes;
    public BidRequest(Double totalPrice, Integer durationDays, String notes) {
        this.totalPrice = totalPrice; this.durationDays = durationDays; this.notes = notes;
    }
}