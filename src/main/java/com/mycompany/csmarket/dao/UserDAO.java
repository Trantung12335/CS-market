package com.mycompany.csmarket.dao;

import com.mycompany.csmarket.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the "users" table.
 * Every method: get a connection -> run SQL -> turn the ResultSet into User objects.
 */
public class UserDAO {

    // Columns we read for a User (we never read password_hash into Java objects)
    private static final String USER_COLUMNS =
            "SELECT id, username, email, role, status, joined_at FROM users ";

    // ---------- helper: turn the CURRENT row of the ResultSet into a User object ----------
    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("role"),
                rs.getString("status"),
                rs.getTimestamp("joined_at"));
    }

    // ===== PATTERN 1: get ONE row =====
    /** Find a user by username. Returns null if there is no such user. */
    public User findUser(String username) throws SQLException {
        String sql = USER_COLUMNS + "WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);                 // 1st "?" = username
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {                       // found a row
                    return mapRow(rs);
                }
                return null;                           // no row -> no user
            }
        }
    }

    /** Check email + password. Returns the User, or null if they are wrong. */
    public User login(String email, String password) throws SQLException {
        // PostgreSQL hashes the typed password and compares it with the stored hash
        String sql = USER_COLUMNS
                + "WHERE email = ? AND password_hash = encode(sha256(convert_to(?, 'UTF8')), 'hex')";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement (sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            } 
        }
    }

    // ===== PATTERN 2: get MANY rows =====
    /** All users, for the admin page. */
    public List<User> allUsers() throws SQLException {
        String sql = USER_COLUMNS + "ORDER BY id";
        List<User> users = new ArrayList<>();          // empty list first
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {                        // one loop = one row
                users.add(mapRow(rs));
            }
        }
        return users;
    }

    // ===== PATTERN 3: INSERT a new row =====
    /** Create a new MEMBER account and return it. */
    public User register(String username, String email, String password) throws SQLException {
        String sql = "INSERT INTO users (username, email, password_hash) "
                + "VALUES (?, ?, encode(sha256(convert_to(?, 'UTF8')), 'hex'))";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, email);
            ps.setString(3, password);
            ps.executeUpdate();                        // INSERT -> executeUpdate
        }
        return findUser(username);                     // read it back (with id, role, joined_at)
    }

    // ===== PATTERN 4: UPDATE / DELETE =====
    /** Admin changes a user's status to ACTIVE or SUSPENDED. */
    public void setUserStatus(String username, String status) throws SQLException {
        String sql = "UPDATE users SET status = ? WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, username);
            int rows = ps.executeUpdate();             // how many rows were changed
            if (rows == 0) {
                throw new SQLException("User not found: " + username);
            }
        }
    }

    // ----- profile page -----

    /** The user changes their email. The username cannot change. */
    public void updateEmail(String username, String email) throws SQLException {
        String sql = "UPDATE users SET email = ? WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, username);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("User not found: " + username);
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {     // 23505 = UNIQUE rule broken
                throw new SQLException("That email is already in use.", e);
            }
            throw e;
        }
    }

    /** The user changes their password. The current password must be correct. */
    public void changePassword(String username, String currentPassword, String newPassword) throws SQLException {
        String sql = "UPDATE users SET password_hash = encode(sha256(convert_to(?, 'UTF8')), 'hex') "
                + "WHERE username = ? AND password_hash = encode(sha256(convert_to(?, 'UTF8')), 'hex')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setString(2, username);
            ps.setString(3, currentPassword);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Current password is incorrect.");
            }
        }
    }
}