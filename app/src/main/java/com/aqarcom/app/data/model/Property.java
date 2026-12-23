package com.aqarcom.app.data.model;

import java.util.List;

public class Property {
    public String id;
    public String title;
    public String description;
    public String propertyType;
    public String purpose;
    public double price;
    public String currency;
    public double area;
    public int rooms;
    public int bathrooms;
    public Integer floor;
    public String city;
    public String district;
    public String address;
    public double latitude;
    public double longitude;
    public List<ImageItem> images;
    public String thumbnailUrl;
    public String status;
    public Moderation moderation;
    public OwnerInfo owner;
    public boolean contactLocked;
    public boolean isFavorite;
    public boolean isMine;
    public Integer distanceMeters;
    public boolean isFeatured;
    public String featuredUntil;
    public int viewsCount;
    public String createdAt;
    public String updatedAt;

    public static class Moderation {
        public String reason;
        public String at;
    }
}