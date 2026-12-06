package com.mycompany.csmarket.model;

import java.time.Instant;

/** A price that a buyer offers for a listing. The seller accepts or rejects it. The buyer can cancel it. */
public class Offer {
    private final int id;
    private final int listingId;
    private final String itemName;
    private final double listingPrice;
    private final double price;
    private final String buyer;
    private final String seller;
    private String status = "PENDING"; // PENDING, ACCEPTED, REJECTED or CANCELLED
    private final String createdAt = Instant.now().toString();

    public Offer(int id, Listing listing, String buyer, double price) {
        if (price <= 0) {
            throw new IllegalArgumentException("The price must be more than 0.");
        }
        this.id = id;
        this.listingId = listing.getId();
        this.itemName = listing.getName();
        this.listingPrice = listing.getPrice();
        this.price = price;
        this.buyer = buyer;
        this.seller = listing.getSeller();
    }

    public int getId()          { return id; }
    public int getListingId()   { return listingId; }
    public double getPrice()    { return price; }
    public String getBuyer()    { return buyer; }
    public String getSeller()   { return seller; }
    public String getStatus()   { return status; }

    public void setStatus(String status) {
        this.status = status;
    }
}
