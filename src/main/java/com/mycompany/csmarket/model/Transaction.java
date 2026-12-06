package com.mycompany.csmarket.model;

import java.sql.Timestamp;

/**
 * One row of the "transactions" table, as a Java object.
 * The item name and the user names come from a JOIN with "listings" and "users".
 */
public class Transaction {

    private int id;
    private int listingId;
    private String itemName;      // e.g. "AWP | Redline"
    private String condition;     // Factory New, Minimal Wear, ...
    private double price;         // the price paid (list price or accepted offer)
    private String buyer;         // the web page reads "buyer"
    private String seller;        // the web page reads "seller"
    private String status;        // COMPLETED
    private Timestamp createdAt;

    public Transaction(int id, int listingId, String itemName, String condition, double price,
                       String buyerName, String sellerName, String status, Timestamp createdAt) {
        this.id = id;
        this.listingId = listingId;
        this.itemName = itemName;
        this.condition = condition;
        this.price = price;
        this.buyer = buyerName;
        this.seller = sellerName;
        this.status = status;
        this.createdAt = createdAt;
    }

    public int getId()              { return id; }
    public int getListingId()       { return listingId; }
    public String getItemName()     { return itemName; }
    public String getCondition()    { return condition; }
    public double getPrice()        { return price; }
    public String getBuyerName()    { return buyer; }
    public String getSellerName()   { return seller; }
    public String getStatus()       { return status; }
    public Timestamp getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return "Transaction{" + id + ", " + itemName + ", $" + price
                + ", " + seller + " -> " + buyer + ", " + status + "}";
    }
}
