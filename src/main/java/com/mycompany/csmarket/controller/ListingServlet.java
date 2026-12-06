package com.mycompany.csmarket.controller;

import com.google.gson.JsonObject;
import com.mycompany.csmarket.model.Exterior;
import com.mycompany.csmarket.model.Listing;
import com.mycompany.csmarket.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;

/**
 * Listings.
 *   GET    /api/listings?q=&category=&min=&max=&wear=FN,MW&sort=   search the market
 *   GET    /api/listings/mine                                       my listings
 *   GET    /api/listings/{id}                                       one listing
 *   POST   /api/listings       {name, category, wear, price}        create  -> {id}
 *   PUT    /api/listings/{id}  {name, category, wear, price}        change  -> {id}
 *   DELETE /api/listings/{id}                                       delete  -> {}
 */
@WebServlet("/api/listings/*")
public class ListingServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String first = pathPart(req, 0);
        if (first == null) {
            sendJson(resp, service.searchListings(param(req, "q"), param(req, "category"),
                    toDouble(param(req, "min")), toDouble(param(req, "max")),
                    wearFilter(param(req, "wear")), param(req, "sort")));
        } else if (first.equals("mine")) {
            User me = requireLogin(req);
            sendJson(resp, service.listingsOf(me.getUsername()));
        } else {
            sendJson(resp, service.getListing(toId(first)));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = requireLogin(req);
        JsonObject body = readJson(req);
        Listing listing = service.createListing(me.getUsername(), getString(body, "name"), getString(body, "category"),
                required(getDouble(body, "wear"), "wear"), required(getDouble(body, "price"), "price")); // unboxing: Double -> double
        sendJson(resp, Map.of("id", listing.getId())); // autoboxing: int -> Integer
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = requireLogin(req);
        int id = toId(pathPart(req, 0));
        JsonObject body = readJson(req);
        service.updateListing(me.getUsername(), id, getString(body, "name"), getString(body, "category"),
                required(getDouble(body, "wear"), "wear"), required(getDouble(body, "price"), "price"));
        sendJson(resp, Map.of("id", id));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = requireLogin(req);
        service.deleteListing(me.getUsername(), toId(pathPart(req, 0)));
        sendJson(resp, Map.of());
    }

    /** "FN,MW" -> [FACTORY_NEW, MINIMAL_WEAR]. No value -> an empty list, which means all exteriors. */
    private static ArrayList<Exterior> wearFilter(String codes) {
        ArrayList<Exterior> result = new ArrayList<>();
        if (codes != null) {
            for (String code : codes.split(",")) {
                result.add(Exterior.fromCode(code.trim()));
            }
        }
        return result;
    }
}
