package com.aqarcom.app.data.model;

public class ServiceRequest {
    public static final String EXTRACT = "registry_extract";
    public static final String MARKET_VALUE = "market_value";
    public static final String TAX = "property_tax";

    public String id;
    public Object user;
    public String type;
    public String status;
    public double fee;
    public String currency;
    public String paidAt;
    public Details details;
    public Result result;
    public Doc document;
    public Tax tax;
    public String completedAt;
    public String rejectionReason;
    public String createdAt;

    public boolean isPendingPayment() { return "pending_payment".equals(status); }
    public boolean isCompleted() { return "completed".equals(status); }

    public static class Details {
        public String city;
        public String zoneCode;
        public String zoneName;
        public String propertyNumber;
        public Double area;
        public String ownerName;
        public String notes;
    }

    public static class Result {
        public Double marketValue;
        public Double pricePerSqm;
        public Boolean estimated;
        public String note;
        public String adjustedAt;
    }

    public static class Doc {
        public String originalName;
        public String mimeType;
        public long sizeBytes;
        public String uploadedAt;
    }

    public static class Tax {
        public String marketValueRequest;
        public Double marketValue;
        public Double ratePercent;
    }
}
