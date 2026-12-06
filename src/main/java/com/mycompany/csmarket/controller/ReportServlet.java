package com.mycompany.csmarket.controller;

import com.google.gson.JsonObject;
import com.mycompany.csmarket.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * Reports about bad listings.
 *   POST /api/reports  {listingId, reason, details}  -> {}
 */
@WebServlet("/api/reports")
public class ReportServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = requireLogin(req);
        JsonObject body = readJson(req);
        Double listingId = required(getDouble(body, "listingId"), "listingId");
        service.createReport(me.getUsername(), listingId.intValue(), getString(body, "reason"), getString(body, "details"));
        sendJson(resp, Map.of());
    }
}
