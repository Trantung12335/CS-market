package com.mycompany.csmarket.model;

import java.time.Instant;

/** A finished purchase. It copies the item data, so the history stays correct if the listing changes later. */
public class Transaction {
    private final int id;
    private final int listingId;
    private final String itemName;
    private final String condition;
    private final double price;
    private final String buyer;
    private final String seller;
    private final String status = "COMPLETED";
    private final String createdAt = Instant.now().toString();

    /** A normal purchase: the buyer pays the listing price. */
    public Transaction(int id, Listing listing, String buyer) {
        this(id, listing, buyer, listing.getPrice());
    }

    /** A purchase from an accepted offer: the buyer pays the offer price. */
    public Transaction(int id, Listing listing, String buyer, double price) {
        this.id = id;
        this.listingId = listing.getId();
        this.itemName = listing.getName();
        this.condition = listing.getCondition();
        this.price = price;
        this.seller = listing.getSeller();
        this.buyer = buyer;
    }

    public int getId()           { return id; }
    public String getBuyer()     { return buyer; }
    public String getSeller()    { return seller; }
}
