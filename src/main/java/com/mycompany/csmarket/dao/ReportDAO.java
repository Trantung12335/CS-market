package com.mycompany.csmarket.dao;

import com.mycompany.csmarket.model.Report;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the "reports" table.
 * Same style as UserDAO: get a connection -> run SQL -> turn the ResultSet into objects.
 */
public class ReportDAO {

    // JOIN listings (item name) and users (reporter name)
    private static final String REPORT_COLUMNS =
            "SELECT r.id, r.listing_id, l.name AS listing_name, u.username AS reporter_name, "
          + "r.reason, r.details, r.status, r.created_at "
          + "FROM reports r "
          + "JOIN listings l ON r.listing_id = l.id "
          + "JOIN users u ON r.reporter_id = u.id ";

    // PostgreSQL error code for "this value must be unique" (here: index one_open_report)
    private static final String UNIQUE_VIOLATION = "23505";

    // helper: current row of the ResultSet -> Report object
    private Report mapRow(ResultSet rs) throws SQLException {
        return new Report(
                rs.getInt("id"),
                rs.getInt("listing_id"),
                rs.getString("listing_name"),
                rs.getString("reporter_name"),
                rs.getString("reason"),
                rs.getString("details"),
                rs.getString("status"),
                rs.getTimestamp("created_at"));
    }

    // ===== PATTERN 2: MANY rows =====
    /** All reports for the admin page: OPEN ones first, then the newest. */
    public List<Report> allReports() throws SQLException {
        // (r.status <> 'OPEN') is false for OPEN reports, and false sorts before true
        String sql = REPORT_COLUMNS + "ORDER BY (r.status <> 'OPEN'), r.created_at DESC, r.id DESC";
        List<Report> reports = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                reports.add(mapRow(rs));
            }
        }
        return reports;
    }

    // ===== PATTERN 3: INSERT =====
    /** A user reports a listing. 1 user can have only 1 OPEN report for the same listing. */
    public void createReport(String reporter, int listingId, String reason, String details) throws SQLException {
        String sql = "INSERT INTO reports (listing_id, reporter_id, reason, details) "
                + "VALUES (?, (SELECT id FROM users WHERE username = ?), ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, listingId);
            ps.setString(2, reporter);
            ps.setString(3, reason);
            ps.setString(4, details == null ? "" : details);
            ps.executeUpdate();
        } catch (SQLException e) {
            if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new SQLException("You have already reported this listing.", e);
            }
            throw e;
        }
    }

    // ===== PATTERN 4 + 5: UPDATE, and 2 UPDATEs in ONE JDBC transaction =====
    /**
     * The admin reviews an OPEN report.
     * action DISMISS:        only this report becomes DISMISSED.
     * action REMOVE_LISTING: the listing becomes REMOVED, and ALL open reports on it become RESOLVED.
     */
    public void resolveReport(int id, String action) throws SQLException {
        if ("DISMISS".equals(action)) {
            String sql = "UPDATE reports SET status = 'DISMISSED' WHERE id = ? AND status = 'OPEN'";
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, id);
                if (ps.executeUpdate() == 0) {
                    throw new SQLException("Report not found, or it was already reviewed.");
                }
            }
            return;
        }
        if (!"REMOVE_LISTING".equals(action)) {
            throw new IllegalArgumentException("Unknown action: " + action);
        }

        String removeListing = "UPDATE listings SET status = 'REMOVED' "
                + "WHERE id = (SELECT listing_id FROM reports WHERE id = ? AND status = 'OPEN') "
                + "AND status <> 'SOLD' RETURNING id";
        String resolveAll = "UPDATE reports SET status = 'RESOLVED' "
                + "WHERE listing_id = ? AND status = 'OPEN'";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);                 // both UPDATEs, or neither
            try {
                int listingId;
                try (PreparedStatement ps = conn.prepareStatement(removeListing)) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Report not found or already reviewed, "
                                    + "or the item was already sold (dismiss the report instead).");
                        }
                        listingId = rs.getInt("id");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(resolveAll)) {
                    ps.setInt(1, listingId);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }
}
