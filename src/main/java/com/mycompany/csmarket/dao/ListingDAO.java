package com.mycompany.csmarket.dao;

import com.mycompany.csmarket.model.Listing;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the "listings" table.
 */
public class ListingDAO {

    // JOIN users so we also get the seller's username (the UI shows it)
    private static final String LISTING_COLUMNS =
            "SELECT l.id, l.name, l.category, l.condition, l.wear, l.price, "
          + "l.seller_id, u.username AS seller_name, l.status, l.created_at "
          + "FROM listings l JOIN users u ON l.seller_id = u.id ";

    // helper: current row of the ResultSet -> Listing object
    private Listing mapRow(ResultSet rs) throws SQLException {
        return new Listing(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("category"),
                rs.getString("condition"),
                rs.getDouble("wear"),
                rs.getDouble("price"),
                rs.getInt("seller_id"),
                rs.getString("seller_name"),
                rs.getString("status"),
                rs.getTimestamp("created_at"));
    }

    // helper: the exterior (condition) is decided by the wear value, like in CS:GO
    public static String conditionFromWear(double wear) {
        if (wear < 0.07) return "Factory New";
        if (wear < 0.15) return "Minimal Wear";
        if (wear < 0.38) return "Field-Tested";
        if (wear < 0.45) return "Well-Worn";
        return "Battle-Scarred";
    }

    // ===== PATTERN 1: ONE row =====
    /** One listing by id, or null if it does not exist. */
    public Listing getListing(int id) throws SQLException {
        String sql = LISTING_COLUMNS + "WHERE l.id = ?";

        try (Connection conn = DBConnection.getConnection(); 
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()){
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    // ===== PATTERN 2: MANY rows =====
    /** All listings of one seller (newest first), for the "My listings" page. */
    public List<Listing> listingsOf(String seller) throws SQLException {
        String sql = LISTING_COLUMNS + "WHERE u.username = ? ORDER BY l.id DESC";
        List<Listing> listings = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, seller);
            try(ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    listings.add(mapRow(rs));
                }
            }
        }
        return listings;
    }

    /** All listings (any status), for the admin page. */
    public List<Listing> allListings() throws SQLException {
        String sql = LISTING_COLUMNS + "ORDER BY l.id DESC";
        List<Listing> listings = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                listings.add(mapRow(rs));
            }
        }
        return listings;
    }

    /**
     * Search AVAILABLE listings. Every filter can be null = "do not filter".
     * conditions: e.g. ["Factory New", "Minimal Wear"]
     * sort: price_asc, price_desc, wear_asc, wear_desc, newest (default)
     */
    public List<Listing> searchListings(String text, String category, Double minPrice, Double maxPrice,
                                       List<String> conditions, String sort) throws SQLException {
        // Build the SQL step by step. Values still go into "?" (safe from SQL injection).
        StringBuilder sql = new StringBuilder(LISTING_COLUMNS + "WHERE l.status = 'AVAILABLE'");
        List<Object> values = new ArrayList<>();   // the value for each "?", in order

        if (text != null && !text.isBlank()) {
            sql.append(" AND l.name ILIKE ?");      // ILIKE = LIKE but ignores upper/lower case
            values.add("%" + text.trim() + "%");    // % = any characters before/after
        }
        if (category != null && !category.isBlank()) {
            sql.append(" AND l.category = ?");
            values.add(category);
        }
        if (minPrice != null) {
            sql.append(" AND l.price >= ?");
            values.add(minPrice);
        }
        if (maxPrice != null) {
            sql.append(" AND l.price <= ?");
            values.add(maxPrice);
        }
        if (conditions != null && !conditions.isEmpty()) {
            sql.append(" AND l.condition IN (");
            for (int i = 0; i < conditions.size(); i++) {
                sql.append(i == 0 ? "?" : ", ?");   // one "?" for each condition
                values.add(conditions.get(i));
            }
            sql.append(")");
        }

        // ORDER BY cannot use "?", so we only allow fixed, known texts here
        String orderBy;
        if ("price_asc".equals(sort))       orderBy = " ORDER BY l.price ASC";
        else if ("price_desc".equals(sort)) orderBy = " ORDER BY l.price DESC";
        else if ("wear_asc".equals(sort))   orderBy = " ORDER BY l.wear ASC";
        else if ("wear_desc".equals(sort))  orderBy = " ORDER BY l.wear DESC";
        else                                orderBy = " ORDER BY l.id DESC";   // newest
        sql.append(orderBy);

        List<Listing> listings = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < values.size(); i++) {
                ps.setObject(i + 1, values.get(i));  // "?" numbers start at 1
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    listings.add(mapRow(rs));
                }
            }
        }
        return listings;
    }

    // ===== PATTERN 3: INSERT =====
    /** A seller puts a new item on sale. Returns the new listing. */
    public Listing createListing(String seller, String name, String category,
                                 double wear, double price) throws SQLException {
        String sql = "INSERT INTO listings (name, category, condition, wear, price, seller_id) "
                + "VALUES (?, ?, ?, ?, ?, (SELECT id FROM users WHERE username = ?)) RETURNING id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, category);
            ps.setString(3, conditionFromWear(wear));
            ps.setDouble(4, wear);
            ps.setDouble(5, price);
            ps.setString(6, seller);
            try (ResultSet rs = ps.executeQuery()) {   // RETURNING id gives us one row back
                rs.next();
                return getListing(rs.getInt("id"));
            }
        }
    }

    // ===== PATTERN 4: UPDATE =====
    /** The seller edits his own AVAILABLE listing. */
    public void updateListing(String seller, int id, String name, String category,
                              double wear, double price) throws SQLException {
        String sql = "UPDATE listings SET name = ?, category = ?, condition = ?, wear = ?, price = ? "
                + "WHERE id = ? AND status = 'AVAILABLE' "
                + "AND seller_id = (SELECT id FROM users WHERE username = ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, category);
            ps.setString(3, conditionFromWear(wear));
            ps.setDouble(4, wear);
            ps.setDouble(5, price);
            ps.setInt(6, id);
            ps.setString(7, seller);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Listing not found, already sold, or not yours.");
            }
        }
    }

    /**
     * The seller removes his own listing.
     * We do NOT really DELETE the row, because transactions/reports/offers may point to it
     * (foreign keys). We only set status = 'REMOVED' (a "soft delete").
     */
    public void deleteListing(String seller, int id) throws SQLException {
        String sql = "UPDATE listings SET status = 'REMOVED' "
                + "WHERE id = ? AND status = 'AVAILABLE' "
                + "AND seller_id = (SELECT id FROM users WHERE username = ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setString(2, seller);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Listing not found, already sold, or not yours.");
            }
        }
    }

    /** Admin sets the status of any listing (AVAILABLE or REMOVED). A SOLD listing cannot change. */
    public void setListingStatus(int id, String status) throws SQLException {
        String sql = "UPDATE listings SET status = ? WHERE id = ? AND status <> 'SOLD'";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString (1, status);
            ps.setInt (2, id);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Listing not found, or already sold: " + id);
            }
        }
    }

    // ===== PATTERN 5: many SQL commands in ONE JDBC transaction =====
    /**
     * Admin: really DELETE all unsold listings (AVAILABLE + REMOVED) of a SUSPENDED seller,
     * with their offers and reports. SOLD listings stay, because transactions point to them.
     * Returns how many listings were deleted.
     */
    public int deleteUnsoldListingsOf(String username) throws SQLException {
        String checkUser = "SELECT status FROM users WHERE username = ?";
        // the listings to delete, used inside the next 3 commands
        String unsold = "SELECT l.id FROM listings l JOIN users u ON l.seller_id = u.id "
                + "WHERE u.username = ? AND l.status <> 'SOLD'";
        // child rows first (offers, reports), then the listings: else the foreign keys stop us
        String[] deletes = {
            "DELETE FROM offers WHERE listing_id IN (" + unsold + ")",
            "DELETE FROM reports WHERE listing_id IN (" + unsold + ")",
            "DELETE FROM listings WHERE id IN (" + unsold + ")"
        };

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);                 // all 3 DELETEs, or none
            try {
                try (PreparedStatement ps = conn.prepareStatement(checkUser)) {
                    ps.setString(1, username);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("User not found: " + username);
                        }
                        if (!"SUSPENDED".equals(rs.getString("status"))) {
                            throw new SQLException("Suspend this user first.");
                        }
                    }
                }
                int deleted = 0;
                for (String sql : deletes) {
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setString(1, username);
                        deleted = ps.executeUpdate();  // the last one counts the listings
                    }
                }
                conn.commit();
                return deleted;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }
}