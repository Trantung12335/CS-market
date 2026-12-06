package com.mycompany.csmarket.model;

import java.util.List;

/** A skin that a seller offers for sale. */
public class Listing {
    public static final List<String> CATEGORIES = List.of("Rifles", "Pistols", "SMGs", "Heavy", "Knives", "Gloves");

    private final int id;
    private final String seller;
    private String name;
    private String category;
    private String condition; // found from the wear, for example "Field-Tested"
    private double wear;
    private double price;
    private ListingStatus status = ListingStatus.AVAILABLE;

    public Listing(int id, String seller, String name, String category, double wear, double price) {
        this.id = id;
        this.seller = seller;
        update(name, category, wear, price);
    }

    /** Changes the item. It checks each value first, so a listing never holds bad data. */
    public final void update(String name, String category, double wear, double price) {
        if (name == null || name.trim().length() < 3 || name.trim().length() > 60) {
            throw new IllegalArgumentException("Enter a name of 3-60 characters.");
        }
        if (!CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("Choose a category.");
        }
        if (!(price > 0 && price <= 1_000_000)) {
            throw new IllegalArgumentException("Enter a price above 0.");
        }
        this.condition = Exterior.fromWear(wear).getDisplayName(); // this line also checks the wear
        this.name = name.trim();
        this.category = category;
        this.wear = wear;
        this.price = price;
    }

    public int getId()               { return id; }
    public String getSeller()        { return seller; }
    public String getName()          { return name; }
    public String getCategory()      { return category; }
    public String getCondition()     { return condition; }
    public double getWear()          { return wear; }
    public double getPrice()         { return price; }
    public ListingStatus getStatus() { return status; }

    public void setStatus(ListingStatus status) {
        this.status = status;
    }
}
