package com.mycompany.csmarket.dao;

import com.mycompany.csmarket.model.Offer;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the "offers" table (the "Make offer" feature).
 * A buyer offers a price. The seller accepts or rejects it. The buyer can cancel it.
 */
public class OfferDAO {

    // JOIN listings (item name, list price) and users 2 times (buyer name, seller name)
    private static final String OFFER_COLUMNS =
            "SELECT o.id, o.listing_id, l.name AS item_name, l.price AS listing_price, o.price, "
          + "b.username AS buyer_name, s.username AS seller_name, o.status, o.created_at "
          + "FROM offers o "
          + "JOIN listings l ON o.listing_id = l.id "
          + "JOIN users b ON o.buyer_id = b.id "
          + "JOIN users s ON l.seller_id = s.id ";

    // PostgreSQL error code for "this value must be unique" (here: index one_pending_offer)
    private static final String UNIQUE_VIOLATION = "23505";

    // helper: current row of the ResultSet -> Offer object
    private Offer mapRow(ResultSet rs) throws SQLException {
        return new Offer(
                rs.getInt("id"),
                rs.getInt("listing_id"),
                rs.getString("item_name"),
                rs.getDouble("listing_price"),
                rs.getDouble("price"),
                rs.getString("buyer_name"),
                rs.getString("seller_name"),
                rs.getString("status"),
                rs.getTimestamp("created_at"));
    }

    // ===== PATTERN 1: ONE row =====
    /** One offer by id, or null if it does not exist. */
    public Offer getOffer(int id) throws SQLException {
        String sql = OFFER_COLUMNS + "WHERE o.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    // ===== PATTERN 2: MANY rows =====
    /** Offers on MY listings (I am the seller): PENDING first, then the newest. */
    public List<Offer> offersToSeller(String seller) throws SQLException {
        return offersWhere("s.username = ?", seller);
    }

    /** Offers that I made (I am the buyer): PENDING first, then the newest. */
    public List<Offer> offersFromBuyer(String buyer) throws SQLException {
        return offersWhere("b.username = ?", buyer);
    }

    // helper for the 2 methods above: only the WHERE part is different
    private List<Offer> offersWhere(String condition, String username) throws SQLException {
        String sql = OFFER_COLUMNS + "WHERE " + condition
                + " ORDER BY (o.status <> 'PENDING'), o.created_at DESC, o.id DESC";
        List<Offer> offers = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    offers.add(mapRow(rs));
                }
            }
        }
        return offers;
    }

    // ===== PATTERN 3: INSERT =====
    /**
     * The buyer offers a price for an AVAILABLE listing that is not their own.
     * Returns the new offer. 1 buyer can have only 1 PENDING offer for the same listing.
     */
    public Offer makeOffer(String buyer, int listingId, double price) throws SQLException {
        // INSERT ... SELECT: the row is only inserted if the WHERE finds the listing and the buyer
        String sql = "INSERT INTO offers (listing_id, buyer_id, price) "
                + "SELECT l.id, u.id, ? FROM listings l, users u "
                + "WHERE l.id = ? AND l.status = 'AVAILABLE' AND u.username = ? AND l.seller_id <> u.id "
                + "RETURNING id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, price);
            ps.setInt(2, listingId);
            ps.setString(3, buyer);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {                      // nothing was inserted
                    throw new SQLException("Listing not found, not for sale, or your own.");
                }
                return getOffer(rs.getInt("id"));
            }
        } catch (SQLException e) {
            if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new SQLException("You already have a pending offer for this listing.", e);
            }
            throw e;
        }
    }

    // ===== PATTERN 4: UPDATE =====
    /** The buyer cancels their own PENDING offer. */
    public void cancelOffer(String buyer, int offerId) throws SQLException {
        String sql = "UPDATE offers SET status = 'CANCELLED' "
                + "WHERE id = ? AND status = 'PENDING' "
                + "AND buyer_id = (SELECT id FROM users WHERE username = ?)";
        updateOne(sql, offerId, buyer);
    }

    /** The seller rejects a PENDING offer on their own listing. */
    public void rejectOffer(String seller, int offerId) throws SQLException {
        String sql = "UPDATE offers SET status = 'REJECTED' "
                + "WHERE id = ? AND status = 'PENDING' "
                + "AND listing_id IN (SELECT l.id FROM listings l JOIN users u ON l.seller_id = u.id "
                + "WHERE u.username = ?)";
        updateOne(sql, offerId, seller);
    }

    // helper for cancel/reject: run the UPDATE, and fail if no row changed
    private void updateOne(String sql, int offerId, String username) throws SQLException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, offerId);
            ps.setString(2, username);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Offer not found, not pending, or not yours.");
            }
        }
    }

    // ===== PATTERN 5: many SQL commands in ONE JDBC transaction =====
    /**
     * The seller accepts a PENDING offer. Returns the id of the new transaction.
     * 4 steps, all or nothing:
     *   1. this offer -> ACCEPTED
     *   2. the listing -> SOLD (only if it is still AVAILABLE)
     *   3. the other PENDING offers on this listing -> REJECTED
     *   4. a new row in "transactions" with the OFFER price
     */
    public int acceptOffer(String seller, int offerId) throws SQLException {
        String accept = "UPDATE offers SET status = 'ACCEPTED' "
                + "WHERE id = ? AND status = 'PENDING' "
                + "AND listing_id IN (SELECT l.id FROM listings l JOIN users u ON l.seller_id = u.id "
                + "WHERE u.username = ?) "
                + "RETURNING listing_id, buyer_id, price";
        String sold = "UPDATE listings SET status = 'SOLD' "
                + "WHERE id = ? AND status = 'AVAILABLE' RETURNING seller_id";
        String rejectOthers = "UPDATE offers SET status = 'REJECTED' "
                + "WHERE listing_id = ? AND status = 'PENDING'";
        String insert = "INSERT INTO transactions (listing_id, buyer_id, seller_id, price) "
                + "VALUES (?, ?, ?, ?) RETURNING id";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);                 // start the JDBC transaction
            try {
                int listingId, buyerId, sellerId;
                double price;
                try (PreparedStatement ps = conn.prepareStatement(accept)) {      // step 1
                    ps.setInt(1, offerId);
                    ps.setString(2, seller);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Offer not found, not pending, or not on your listing.");
                        }
                        listingId = rs.getInt("listing_id");
                        buyerId = rs.getInt("buyer_id");
                        price = rs.getDouble("price");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(sold)) {        // step 2
                    ps.setInt(1, listingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("This item is no longer for sale.");
                        }
                        sellerId = rs.getInt("seller_id");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(rejectOthers)) { // step 3
                    ps.setInt(1, listingId);
                    ps.executeUpdate();
                }
                int transactionId;
                try (PreparedStatement ps = conn.prepareStatement(insert)) {      // step 4
                    ps.setInt(1, listingId);
                    ps.setInt(2, buyerId);
                    ps.setInt(3, sellerId);
                    ps.setDouble(4, price);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        transactionId = rs.getInt("id");
                    }
                }
                conn.commit();                         // all 4 steps worked: save them
                return transactionId;
            } catch (SQLException e) {
                conn.rollback();                       // something failed: undo all steps
                throw e;
            }
        }
    }
}
