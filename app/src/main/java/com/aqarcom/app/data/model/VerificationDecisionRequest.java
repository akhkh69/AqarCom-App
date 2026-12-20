package com.aqarcom.app.data.model;

public class VerificationDecisionRequest {
    public String decision;
    public String reason;
    public VerificationDecisionRequest(String decision, String reason) { this.decision = decision; this.reason = reason; }
}