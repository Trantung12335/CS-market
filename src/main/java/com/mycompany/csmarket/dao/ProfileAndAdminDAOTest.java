package com.mycompany.csmarket.dao;

import com.mycompany.csmarket.model.Listing;
import java.sql.SQLException;

/**
 * Tests UserDAO.updateEmail / changePassword (profile page)
 * and ListingDAO.deleteUnsoldListingsOf (admin "Delete listings" button).
 * Run schema.sql + seed.sql first. Each line prints OK or FAIL.
 */
public class ProfileAndAdminDAOTest {

    static void check(String what, boolean ok) {
        System.out.println((ok ? "OK    " : "FAIL  ") + what);
    }

    public static void main(String[] args) throws SQLException {
        UserDAO users = new UserDAO();
        ListingDAO listings = new ListingDAO();

        // ----- profile -----
        users.updateEmail("kiro", "kiro.new@x.com");
        check("email changed", users.findUser("kiro").getEmail().equals("kiro.new@x.com"));
        try {
            users.updateEmail("kiro", "nova@x.com");
            check("cannot use another user's email", false);
        } catch (SQLException e) {
            check("cannot use another user's email: " + e.getMessage(), true);
        }
        try {
            users.changePassword("kiro", "wrong", "newpass123");
            check("wrong current password is refused", false);
        } catch (SQLException e) {
            check("wrong current password is refused: " + e.getMessage(), true);
        }
        users.changePassword("kiro", "demo123", "newpass123");
        check("login with the new password works", users.login("kiro.new@x.com", "newpass123") != null);
        check("login with the old password fails", users.login("kiro.new@x.com", "demo123") == null);

        // ----- admin: delete unsold listings of a suspended seller -----
        // nova: listings 1, 6, 11 for sale + 2 SOLD (Glock-18 | Fade, AWP | Redline)
        try {
            listings.deleteUnsoldListingsOf("nova");
            check("refused while nova is ACTIVE", false);
        } catch (SQLException e) {
            check("refused while nova is ACTIVE: " + e.getMessage(), true);
        }
        try {
            listings.deleteUnsoldListingsOf("nobody");
            check("refused for an unknown user", false);
        } catch (SQLException e) {
            check("refused for an unknown user: " + e.getMessage(), true);
        }
        users.setUserStatus("nova", "SUSPENDED");
        listings.setListingStatus(11, "REMOVED");               // a REMOVED one is deleted too
        int deleted = listings.deleteUnsoldListingsOf("nova");  // listing 1 has 1 offer (seed)
        check("3 listings deleted (got " + deleted + ")", deleted == 3);
        check("listing 1 is gone (its offer was deleted too)", listings.getListing(1) == null);
        check("listing 11 (REMOVED) is gone", listings.getListing(11) == null);
        int sold = 0;
        for (Listing l : listings.listingsOf("nova")) {
            if (l.getStatus().equals("SOLD")) sold++;
        }
        check("nova's 2 SOLD listings stay", sold == 2 && listings.listingsOf("nova").size() == 2);
        check("transaction history still complete", new TransactionDAO().transactionsOf("nova").size() == 3);
        check("2nd delete finds nothing", listings.deleteUnsoldListingsOf("nova") == 0);
    }
}
