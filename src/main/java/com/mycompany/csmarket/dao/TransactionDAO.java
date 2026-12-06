package com.mycompany.csmarket.dao;

import com.mycompany.csmarket.model.Transaction;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the "transactions" table.
 * Same style as UserDAO: get a connection -> run SQL -> turn the ResultSet into objects.
 */
public class TransactionDAO {

    // JOIN listings (item name) and users 2 times (buyer name, seller name)
    private static final String TRANSACTION_COLUMNS =
            "SELECT t.id, t.listing_id, l.name AS item_name, l.condition, t.price, "
          + "b.username AS buyer_name, s.username AS seller_name, t.status, t.created_at "
          + "FROM transactions t "
          + "JOIN listings l ON t.listing_id = l.id "
          + "JOIN users b ON t.buyer_id = b.id "
          + "JOIN users s ON t.seller_id = s.id ";

    // helper: current row of the ResultSet -> Transaction object
    private Transaction mapRow(ResultSet rs) throws SQLException {
        return new Transaction(
                rs.getInt("id"),
                rs.getInt("listing_id"),
                rs.getString("item_name"),
                rs.getString("condition"),
                rs.getDouble("price"),
                rs.getString("buyer_name"),
                rs.getString("seller_name"),
                rs.getString("status"),
                rs.getTimestamp("created_at"));
    }

    // ===== PATTERN 1: ONE row =====
    /** One transaction by id, or null if it does not exist. */
    public Transaction getTransaction(int id) throws SQLException {
        String sql = TRANSACTION_COLUMNS + "WHERE t.id = ?";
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
    /** The purchases AND the sales of one user, newest first. */
    public List<Transaction> transactionsOf(String username) throws SQLException {
        String sql = TRANSACTION_COLUMNS
                + "WHERE b.username = ? OR s.username = ? ORDER BY t.created_at DESC, t.id DESC";
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, username);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    // ===== PATTERN 5: many SQL commands in ONE JDBC transaction =====
    /**
     * The buyer buys a listing at its list price. Returns the new transaction.
     * 3 steps must ALL succeed, or NONE of them: so we use setAutoCommit(false) + commit/rollback.
     */
    public Transaction purchase(String buyer, int listingId) throws SQLException {
        // Step 1: mark the listing SOLD, but only if it is still AVAILABLE and not the buyer's own.
        //         2 buyers at the same time: only 1 of them can change the row.
        String sold = "UPDATE listings SET status = 'SOLD' "
                + "WHERE id = ? AND status = 'AVAILABLE' "
                + "AND seller_id <> (SELECT id FROM users WHERE username = ?) "
                + "RETURNING seller_id, price";
        // Step 2: pending offers on this item can never be accepted now
        String rejectOffers = "UPDATE offers SET status = 'REJECTED' "
                + "WHERE listing_id = ? AND status = 'PENDING'";
        // Step 3: save the sale
        String insert = "INSERT INTO transactions (listing_id, buyer_id, seller_id, price) "
                + "VALUES (?, (SELECT id FROM users WHERE username = ?), ?, ?) RETURNING id";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);                 // start the JDBC transaction
            try {
                int sellerId;
                double price;
                try (PreparedStatement ps = conn.prepareStatement(sold)) {
                    ps.setInt(1, listingId);
                    ps.setString(2, buyer);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {              // no row changed
                            throw new SQLException("Listing not found, already sold, or your own.");
                        }
                        sellerId = rs.getInt("seller_id");
                        price = rs.getDouble("price");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(rejectOffers)) {
                    ps.setInt(1, listingId);
                    ps.executeUpdate();
                }
                int transactionId;
                try (PreparedStatement ps = conn.prepareStatement(insert)) {
                    ps.setInt(1, listingId);
                    ps.setString(2, buyer);
                    ps.setInt(3, sellerId);
                    ps.setDouble(4, price);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        transactionId = rs.getInt("id");
                    }
                }
                conn.commit();                         // all 3 steps worked: save them
                return getTransaction(transactionId);
            } catch (SQLException e) {
                conn.rollback();                       // something failed: undo all steps
                throw e;
            }
        }
    }
}
