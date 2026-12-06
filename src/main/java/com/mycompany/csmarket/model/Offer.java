package com.mycompany.csmarket.model;

import java.sql.Timestamp;

/**
 * One row of the "offers" table, as a Java object.
 * A buyer offers a price; the seller accepts or rejects it.
 */
public class Offer {

    private int id;
    private int listingId;
    private String itemName;      // from a JOIN with "listings"
    private double listingPrice;  // the seller's price, to compare with the offer
    private double price;         // the price the buyer offers
    private String buyer;         // the web page reads "buyer"
    private String seller;        // the web page reads "seller"
    private String status;        // PENDING, ACCEPTED, REJECTED or CANCELLED
    private Timestamp createdAt;

    public Offer(int id, int listingId, String itemName, double listingPrice, double price,
                 String buyerName, String sellerName, String status, Timestamp createdAt) {
        this.id = id;
        this.listingId = listingId;
        this.itemName = itemName;
        this.listingPrice = listingPrice;
        this.price = price;
        this.buyer = buyerName;
        this.seller = sellerName;
        this.status = status;
        this.createdAt = createdAt;
    }

    public int getId()              { return id; }
    public int getListingId()       { return listingId; }
    public String getItemName()     { return itemName; }
    public double getListingPrice() { return listingPrice; }
    public double getPrice()        { return price; }
    public String getBuyerName()    { return buyer; }
    public String getSellerName()   { return seller; }
    public String getStatus()       { return status; }
    public Timestamp getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return "Offer{" + id + ", " + itemName + ", $" + price + " (list $" + listingPrice + ")"
                + ", " + buyer + " -> " + seller + ", " + status + "}";
    }
}
