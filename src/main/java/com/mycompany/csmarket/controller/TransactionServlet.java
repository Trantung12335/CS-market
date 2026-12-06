package com.mycompany.csmarket.controller;

import com.mycompany.csmarket.model.Transaction;
import com.mycompany.csmarket.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Purchases.
 *   POST /api/transactions       {listingId}   buy a listing -> {transactionId}
 *   GET  /api/transactions/mine                my purchases and sales
 */
@WebServlet("/api/transactions/*")
public class TransactionServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = requireLogin(req);
        Double listingId = required(getDouble(readJson(req), "listingId"), "listingId");
        Transaction t = service.purchase(me.getUsername(), listingId.intValue()); // a wrapper method: Double -> int
        sendJson(resp, Map.of("transactionId", t.getId()));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = requireLogin(req);
        if (!"mine".equals(pathPart(req, 0))) {
            throw new NoSuchElementException("Not found.");
        }
        sendJson(resp, service.transactionsOf(me.getUsername()));
    }
}
