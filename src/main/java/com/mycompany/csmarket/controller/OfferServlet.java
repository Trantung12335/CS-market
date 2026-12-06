package com.mycompany.csmarket.controller;

import com.google.gson.JsonObject;
import com.mycompany.csmarket.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Make offer: the buyer offers a price, and the seller accepts or rejects it.
 *   POST /api/offers           {listingId, price}            make an offer -> the offer
 *   GET  /api/offers/sent                                    offers that I made
 *   GET  /api/offers/received                                offers on my listings
 *   PUT  /api/offers/{id}      {action: ACCEPT, REJECT or CANCEL}
 *                              ACCEPT -> {transactionId}, the others -> {}
 */
@WebServlet("/api/offers/*")
public class OfferServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = requireLogin(req);
        JsonObject body = readJson(req);
        Double listingId = required(getDouble(body, "listingId"), "listingId");
        Double price = required(getDouble(body, "price"), "price");
        sendJson(resp, service.makeOffer(me.getUsername(), listingId.intValue(), price));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = requireLogin(req);
        String what = pathPart(req, 0);
        if ("sent".equals(what)) {
            sendJson(resp, service.offersFromBuyer(me.getUsername()));
        } else if ("received".equals(what)) {
            sendJson(resp, service.offersToSeller(me.getUsername()));
        } else {
            throw new NoSuchElementException("Not found.");
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = requireLogin(req);
        int id = toId(pathPart(req, 0));
        String action = required(getString(readJson(req), "action"), "action");
        switch (action) {
            case "ACCEPT" -> {
                int transactionId = service.acceptOffer(me.getUsername(), id).getId();
                sendJson(resp, Map.of("transactionId", transactionId));
                return;
            }
            case "REJECT" -> service.rejectOffer(me.getUsername(), id);
            case "CANCEL" -> service.cancelOffer(me.getUsername(), id);
            default -> throw new IllegalArgumentException("Action must be ACCEPT, REJECT or CANCEL.");
        }
        sendJson(resp, Map.of());
    }
}
