package com.mycompany.csmarket.dao;

import com.mycompany.csmarket.model.Report;
import java.sql.SQLException;
import java.util.List;

/** Run schema.sql + seed.sql first. Each line prints OK or FAIL. */
public class ReportDAOTest {

    static void check(String what, boolean ok) {
        System.out.println((ok ? "OK    " : "FAIL  ") + what);
    }

    public static void main(String[] args) throws SQLException {
        ReportDAO dao = new ReportDAO();
        ListingDAO listings = new ListingDAO();

        List<Report> all = dao.allReports();
        check("seed: 2 reports", all.size() == 2);
        System.out.println("      first: " + all.get(0));

        // kiro reports listing 10 (P90 | Asiimov). mai already reported it in the seed.
        dao.createReport("kiro", 10, "Scam or fraud", null);
        check("new report saved (3 reports)", dao.allReports().size() == 3);
        try {
            dao.createReport("kiro", 10, "Other", "again");
            check("cannot report the same listing 2 times", false);
        } catch (SQLException e) {
            check("cannot report the same listing 2 times: " + e.getMessage(), true);
        }

        // dismiss the report on Karambit (listing 7)
        int karambitReport = findReport(dao, 7);
        dao.resolveReport(karambitReport, "DISMISS");
        check("dismissed report is DISMISSED", statusOf(dao, karambitReport).equals("DISMISSED"));
        check("listing 7 is still AVAILABLE", listings.getListing(7).getStatus().equals("AVAILABLE"));
        check("dismissed report is sorted last", dao.allReports().get(2).getId() == karambitReport);
        try {
            dao.resolveReport(karambitReport, "DISMISS");
            check("cannot review a report 2 times", false);
        } catch (SQLException e) {
            check("cannot review a report 2 times: " + e.getMessage(), true);
        }

        // remove listing 10: both OPEN reports on it become RESOLVED
        dao.resolveReport(findReport(dao, 10), "REMOVE_LISTING");
        check("listing 10 is REMOVED", listings.getListing(10).getStatus().equals("REMOVED"));
        long open = dao.allReports().stream().filter(r -> r.getStatus().equals("OPEN")).count();
        check("no OPEN reports left (both on listing 10 are RESOLVED)", open == 0);
    }

    // helper: the id of the first report on this listing
    static int findReport(ReportDAO dao, int listingId) throws SQLException {
        for (Report r : dao.allReports()) {
            if (r.getListingId() == listingId) return r.getId();
        }
        return -1;
    }

    static String statusOf(ReportDAO dao, int id) throws SQLException {
        for (Report r : dao.allReports()) {
            if (r.getId() == id) return r.getStatus();
        }
        return "";
    }
}
