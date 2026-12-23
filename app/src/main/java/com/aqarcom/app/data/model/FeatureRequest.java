package com.aqarcom.app.data.model;

public class FeatureRequest {
    public String propertyId;
    public String planId;

    public FeatureRequest(String propertyId, String planId) {
        this.propertyId = propertyId;
        this.planId = planId;
    }
}