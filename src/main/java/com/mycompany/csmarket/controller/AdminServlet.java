package com.mycompany.csmarket.controller;

import com.google.gson.JsonObject;
import com.mycompany.csmarket.model.ListingStatus;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Administrator actions. Each action needs an ADMIN account.
 *   GET /api/admin/users | /api/admin/listings | /api/admin/reports
 *   PUT /api/admin/users/{username}/status  {status: ACTIVE or SUSPENDED}
 *   PUT /api/admin/listings/{id}            {status: AVAILABLE or REMOVED}
 *   PUT /api/admin/reports/{id}             {action: REMOVE_LISTING or DISMISS}
 *   DELETE /api/admin/users/{username}/listings   -> {deleted: n}
 */
@WebServlet("/api/admin/*")
public class AdminServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireAdmin(req);
        String what = pathPart(req, 0);
        if ("users".equals(what)) {
            sendJson(resp, service.allUsers());
        } else if ("listings".equals(what)) {
            sendJson(resp, service.allListings());
        } else if ("reports".equals(what)) {
            sendJson(resp, service.allReports());
        } else {
            throw new NoSuchElementException("Not found.");
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireAdmin(req);
        String what = pathPart(req, 0);
        JsonObject body = readJson(req);
        if ("users".equals(what)) {
            service.setUserStatus(required(pathPart(req, 1), "username"), getString(body, "status"));
        } else if ("listings".equals(what)) {
            service.setListingStatus(toId(pathPart(req, 1)), readListingStatus(getString(body, "status")));
        } else if ("reports".equals(what)) {
            service.resolveReport(toId(pathPart(req, 1)), getString(body, "action"));
        } else {
            throw new NoSuchElementException("Not found.");
        }
        sendJson(resp, Map.of());
    }

    /** DELETE /api/admin/users/{username}/listings: delete the unsold listings of a suspended user. */
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireAdmin(req);
        if (!"users".equals(pathPart(req, 0)) || !"listings".equals(pathPart(req, 2))) {
            throw new NoSuchElementException("Not found.");
        }
        int deleted = service.deleteUnsoldListingsOf(required(pathPart(req, 1), "username"));
        sendJson(resp, Map.of("deleted", deleted));
    }

    /** Exercise 1: text from the admin page -> an enum item, with valueOf() and values(). */
    private static ListingStatus readListingStatus(String text) {
        if (text != null) {
            try {
                return ListingStatus.valueOf(text); // valueOf(): "REMOVED" -> ListingStatus.REMOVED
            } catch (IllegalArgumentException e) {
                // not a known name: go on to the error below
            }
        }
        // values(): all the items, so the message can tell the user what is allowed
        throw new IllegalArgumentException("Status must be one of " + Arrays.toString(ListingStatus.values()));
    }
}
