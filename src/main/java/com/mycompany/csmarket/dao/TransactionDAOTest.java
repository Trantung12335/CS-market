package com.mycompany.csmarket.dao;

import com.mycompany.csmarket.model.Transaction;
import java.sql.SQLException;

/** Run schema.sql + seed.sql first. Each line prints OK or FAIL. */
public class TransactionDAOTest {

    static void check(String what, boolean ok) {
        System.out.println((ok ? "OK    " : "FAIL  ") + what);
    }

    public static void main(String[] args) throws SQLException {
        TransactionDAO dao = new TransactionDAO();
        ListingDAO listings = new ListingDAO();

        check("seed: nova has 3 transactions (2 sales + 1 purchase)", dao.transactionsOf("nova").size() == 3);
        check("newest first", dao.transactionsOf("nova").get(0).getItemName().equals("AWP | Redline"));

        // kiro buys listing 1 (AWP | Medusa, seller nova, $231) - it has 1 pending offer in the seed
        Transaction t = dao.purchase("kiro", 1);
        System.out.println("      purchase: " + t);
        check("buyer, seller and price are correct",
                t.getBuyerName().equals("kiro") && t.getSellerName().equals("nova") && t.getPrice() == 231.0);
        check("listing 1 is now SOLD", listings.getListing(1).getStatus().equals("SOLD"));
        check("pending offer on listing 1 is now REJECTED",
                new OfferDAO().offersToSeller("nova").get(0).getStatus().equals("REJECTED"));
        check("kiro now has 2 transactions", dao.transactionsOf("kiro").size() == 2);

        try {
            dao.purchase("mai", 1);
            check("cannot buy a SOLD item", false);
        } catch (SQLException e) {
            check("cannot buy a SOLD item: " + e.getMessage(), true);
        }
        try {
            dao.purchase("nova", 6);                    // listing 6 belongs to nova
            check("cannot buy your own item", false);
        } catch (SQLException e) {
            check("cannot buy your own item: " + e.getMessage(), true);
        }
        check("failed purchase left listing 6 AVAILABLE", listings.getListing(6).getStatus().equals("AVAILABLE"));
        try {
            listings.setListingStatus(1, "AVAILABLE");
            check("admin cannot make a SOLD item AVAILABLE again", false);
        } catch (SQLException e) {
            check("admin cannot make a SOLD item AVAILABLE again: " + e.getMessage(), true);
        }
    }
}
