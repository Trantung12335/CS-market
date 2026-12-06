package com.mycompany.csmarket.model;

import java.time.Instant;

/** A complaint from a user about a listing. An administrator reviews it. */
public class Report {
    private final int id;
    private final int listingId;
    private final String listingName;
    private final String reporter;
    private final String reason;
    private final String details;
    private String status = "OPEN"; // OPEN, RESOLVED or DISMISSED
    private final String createdAt = Instant.now().toString();

    public Report(int id, Listing listing, String reporter, String reason, String details) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Choose a reason.");
        }
        this.id = id;
        this.listingId = listing.getId();
        this.listingName = listing.getName();
        this.reporter = reporter;
        this.reason = reason;
        this.details = details == null ? "" : details;
    }

    public int getId()           { return id; }
    public int getListingId()    { return listingId; }
    public String getReporter()  { return reporter; }
    public String getStatus()    { return status; }

    public void setStatus(String status) {
        this.status = status;
    }
}
