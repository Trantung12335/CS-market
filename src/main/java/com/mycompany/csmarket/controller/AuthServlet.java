package com.mycompany.csmarket.controller;

import com.google.gson.JsonObject;
import com.mycompany.csmarket.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Accounts.
 *   POST /api/auth/login     {email, password}            -> {username, role}
 *   POST /api/auth/register  {username, email, password}  -> {username, role}
 *   POST /api/auth/logout                                 -> {}
 */
@WebServlet("/api/auth/*")
public class AuthServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String action = pathPart(req, 0);

        if ("logout".equals(action)) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            sendJson(resp, Map.of());
            return;
        }

        JsonObject body = readJson(req);
        User user;
        if ("login".equals(action)) {
            user = service.login(getString(body, "email"), getString(body, "password"));
            if (user == null) {
                throw new NotLoggedInException("Email or password is incorrect.");
            }
        } else if ("register".equals(action)) {
            user = service.register(getString(body, "username"), getString(body, "email"), getString(body, "password"));
        } else {
            throw new NoSuchElementException("Not found.");
        }

        // Start a new server session. The browser gets only a session cookie, never the password.
        HttpSession old = req.getSession(false);
        if (old != null) {
            old.invalidate(); // a new session id after login is safer
        }
        req.getSession(true).setAttribute("username", user.getUsername());
        sendJson(resp, Map.of("username", user.getUsername(), "role", user.getRole()));
    }
}
