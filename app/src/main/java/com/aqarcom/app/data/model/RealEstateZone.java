package com.aqarcom.app.data.model;

public class RealEstateZone {
    public String id;
    public String code;
    public String name;
    public String city;
    public Double pricePerSqm;
    public Boolean isActive;
    public String notes;

    public String label() { return code + " — " + name; }
}
