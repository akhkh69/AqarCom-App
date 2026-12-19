package com.aqarcom.app.data.model;

public class User {
    public String id;
    public String fullName;
    public String email;
    public String phone;
    public String whatsapp;
    public String role;
    public String verificationStatus;
    public String companyName;
    public String city;
    public String status;
    public String createdAt;

    public boolean isPendingApproval() {
        return "pending".equals(status);
    }
}