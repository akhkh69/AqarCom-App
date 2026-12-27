package com.aqarcom.app.data.model;

public class ServiceSettingsRequest {
    public Double registryExtractFee;
    public Double marketValueFee;
    public Double taxRatePercent;

    public ServiceSettingsRequest(Double registryExtractFee, Double marketValueFee, Double taxRatePercent) {
        this.registryExtractFee = registryExtractFee;
        this.marketValueFee = marketValueFee;
        this.taxRatePercent = taxRatePercent;
    }
}
