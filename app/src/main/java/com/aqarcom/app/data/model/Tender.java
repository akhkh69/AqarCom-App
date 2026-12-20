package com.aqarcom.app.data.model;

public class Tender {
    public String id;
    public String title;
    public String description;
    public String tenderType;
    public String city;
    public String address;
    public Double latitude;
    public Double longitude;
    public Double estimatedBudget;
    public int priceWeight;
    public int durationWeight;
    public String deadline;
    public String originalDeadline;
    public boolean extensionUsed;
    public String status;
    public String publishedAt;
    public String closedAt;
    public Evaluation evaluation;
    public String awardedBid;
    public int currentDocumentVersion;
    public TenderDocument currentDocument;
    public Integer activeBidsCount;
    public OwnerInfo owner;
    public String serverTime;
    public long secondsRemaining;
    public boolean isMine;
    public Bid myBid;
    public Boolean canBid;
    public String cancelReason;
    public String createdAt;

    public static class Evaluation {
        public String engine;
        public String evaluatedAt;
        public Integer bidsConsidered;
    }
}