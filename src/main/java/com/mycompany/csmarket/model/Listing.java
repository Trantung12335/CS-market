package com.mycompany.csmarket.model;

import java.sql.Timestamp;

/**
 * One row of the "listings" table, as a Java object.
 */
public class Listing {

    private int id;
    private String name;          // e.g. "AWP | Medusa"
    private String category;      // Rifles, Pistols, SMGs, Heavy, Knives, Gloves
    private String condition;     // Factory New, Minimal Wear, ...
    private double wear;          // 0.0 - 1.0
    private double price;
    private int sellerId;
    private String sellerName;    // username of the seller (the UI shows this)
    private String status;        // AVAILABLE, SOLD or REMOVED
    private Timestamp createdAt;

    public Listing(int id, String name, String category, String condition,
                   double wear, double price, int sellerId, String sellerName,
                   String status, Timestamp createdAt) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.condition = condition;
        this.wear = wear;
        this.price = price;
        this.sellerId = sellerId;
        this.sellerName = sellerName;
        this.status = status;
        this.createdAt = createdAt;
    }

    public int getId()              { return id; }
    public String getName()         { return name; }
    public String getCategory()     { return category; }
    public String getCondition()    { return condition; }
    public double getWear()         { return wear; }
    public double getPrice()        { return price; }
    public int getSellerId()        { return sellerId; }
    public String getSellerName()   { return sellerName; }
    public String getStatus()       { return status; }
    public Timestamp getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return "Listing{" + id + ", " + name + ", " + condition + ", $" + price
                + ", seller=" + sellerName + ", " + status + "}";
    }
}