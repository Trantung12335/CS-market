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
 * The profile page. It is always the logged-in user: the user comes from the session, never from the URL.
 *   GET /api/profile                                              -> my user
 *   PUT /api/profile           {email}                            -> {}
 *   PUT /api/profile/password  {currentPassword, newPassword}     -> {}
 */
@WebServlet("/api/profile/*")
public class ProfileServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = requireLogin(req);
        sendJson(resp, me);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = requireLogin(req);
        JsonObject body = readJson(req);
        String what = pathPart(req, 0);
        if (what == null) {
            String email = required(getString(body, "email"), "email");
            service.updateEmail(me.getUsername(), email.trim());
        } else if ("password".equals(what)) {
            String current = required(getString(body, "currentPassword"), "currentPassword");
            String newPassword = required(getString(body, "newPassword"), "newPassword");
            service.changePassword(me.getUsername(), current, newPassword);
        } else {
            throw new NoSuchElementException("Not found.");
        }
        sendJson(resp, Map.of());
    }
}
