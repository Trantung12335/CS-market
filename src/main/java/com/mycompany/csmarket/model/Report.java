package com.mycompany.csmarket.model;

import java.sql.Timestamp;

/**
 * One row of the "reports" table, as a Java object.
 * A user reports a listing; an administrator reviews it.
 */
public class Report {

    private int id;
    private int listingId;
    private String listingName;   // from a JOIN with "listings"
    private String reporter;      // from a JOIN with "users"; the web page reads "reporter"
    private String reason;
    private String details;
    private String status;        // OPEN, RESOLVED or DISMISSED
    private Timestamp createdAt;

    public Report(int id, int listingId, String listingName, String reporterName,
                  String reason, String details, String status, Timestamp createdAt) {
        this.id = id;
        this.listingId = listingId;
        this.listingName = listingName;
        this.reporter = reporterName;
        this.reason = reason;
        this.details = details;
        this.status = status;
        this.createdAt = createdAt;
    }

    public int getId()              { return id; }
    public int getListingId()       { return listingId; }
    public String getListingName()  { return listingName; }
    public String getReporterName() { return reporter; }
    public String getReason()       { return reason; }
    public String getDetails()      { return details; }
    public String getStatus()       { return status; }
    public Timestamp getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return "Report{" + id + ", " + listingName + ", by " + reporter
                + ", " + reason + ", " + status + "}";
    }
}
