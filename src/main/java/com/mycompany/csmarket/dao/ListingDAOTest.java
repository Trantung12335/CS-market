package com.mycompany.csmarket.dao;

import com.mycompany.csmarket.model.Listing;
import java.sql.SQLException;
import java.util.List;

public class ListingDAOTest {
    public static void main(String[] args) {
        ListingDAO dao = new ListingDAO();
        try {
            System.out.println("getListing(1): " + dao.getListing(1));
            System.out.println("getListing(999): " + dao.getListing(999));
            System.out.println("listingsOf(nova): " + dao.listingsOf("nova").size() + " listings");
            System.out.println("allListings: " + dao.allListings().size() + " listings");

            System.out.println("search 'ak': " + dao.searchListings("ak", null, null, null, null, null).size());
            System.out.println("search Knives, price_asc:");
            for (Listing l : dao.searchListings(null, "Knives", null, null, null, "price_asc")) {
                System.out.println("   " + l);
            }
            System.out.println("search 50-300, Factory New/Field-Tested: "
                    + dao.searchListings(null, null, 50.0, 300.0, List.of("Factory New", "Field-Tested"), null).size());

            Listing created = dao.createListing("kiro", "Glock-18 | Water Elemental", "Pistols", 0.1234, 15.5);
            System.out.println("created: " + created);
            dao.updateListing("kiro", created.getId(), "Glock-18 | Water Elemental", "Pistols", 0.0500, 18.0);
            System.out.println("updated: " + dao.getListing(created.getId()));
            dao.deleteListing("kiro", created.getId());
            System.out.println("deleted: " + dao.getListing(created.getId()));
            dao.setListingStatus(created.getId(), "AVAILABLE");
            System.out.println("admin restore: " + dao.getListing(created.getId()));

            System.out.println("nova tries to edit kiro's listing:");
            dao.updateListing("nova", created.getId(), "hack", "Pistols", 0.1, 1.0);
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }
}