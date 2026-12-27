package com.aqarcom.app.data.model;

public class ServiceRequestBody {
    public String type;
    public String city;
    public String zoneCode;
    public String zoneName;
    public String propertyNumber;
    public String ownerName;
    public String zoneId;
    public Double area;
    public String marketValueRequestId;
    public String notes;

    public ServiceRequestBody(String type) { this.type = type; }
}
