package com.mycompany.csmarket.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mycompany.csmarket.model.User;
import com.mycompany.csmarket.service.MarketService;
import com.mycompany.csmarket.service.DbMarketService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.NoSuchElementException;

/**
 * The parent class of all controller servlets.
 * It holds the code that every servlet needs: JSON in and out, the logged-in user and the error codes.
 * A subclass only writes doGet, doPost, doPut or doDelete.
 */
public abstract class BaseServlet extends HttpServlet {

    /** The service tier. */
    protected static final MarketService service = new DbMarketService(); // PostgreSQL through the DAO classes

    // The date format makes dates readable for JavaScript, e.g. "2026-12-05T10:30:00"
    private static final Gson gson = new GsonBuilder().setDateFormat("yyyy-MM-dd'T'HH:mm:ss").create();

    /** Tomcat calls this for every request. It runs the doXxx method and turns exceptions into HTTP codes. */
    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");
        try {
            super.service(req, resp); // calls doGet, doPost, doPut or doDelete of the subclass
        } catch (NotLoggedInException e) {
            sendError(resp, 401, e.getMessage());
        } catch (SecurityException e) {
            sendError(resp, 403, e.getMessage());
        } catch (NoSuchElementException e) {
            sendError(resp, 404, e.getMessage());
        } catch (IllegalStateException e) {
            sendError(resp, 409, e.getMessage());
        } catch (IllegalArgumentException | JsonParseException e) {
            sendError(resp, 400, e.getMessage());
        } catch (RuntimeException e) {
            log("Unexpected error", e);
            sendError(resp, 500, "Server error. Please try again.");
        }
    }

    // ----- JSON in and out -----

    /** Reads the JSON body of the request, for example {"email":"a@b.com","password":"..."}. */
    protected static JsonObject readJson(HttpServletRequest req) throws IOException {
        JsonObject body = gson.fromJson(req.getReader(), JsonObject.class);
        return body != null ? body : new JsonObject();
    }

    /** Writes any Java object as JSON. Gson uses the field names of the object. */
    protected static void sendJson(HttpServletResponse resp, Object data) throws IOException {
        resp.getWriter().write(gson.toJson(data));
    }

    /** Writes an error such as {"message":"Listing not found."}. The web page shows this message. */
    protected static void sendError(HttpServletResponse resp, int status, String message) throws IOException {
        JsonObject body = new JsonObject();
        body.addProperty("message", message);
        resp.setStatus(status);
        sendJson(resp, body);
    }

    // ----- the logged-in user -----

    /** Thrown when an action needs a login. It becomes HTTP 401, and the web page opens the login page. */
    protected static class NotLoggedInException extends RuntimeException {
        public NotLoggedInException(String message) {
            super(message);
        }
    }

    /** The logged-in user. After login, the server session keeps the username (see AuthServlet). */
    protected static User requireLogin(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        String username = (session == null) ? null : (String) session.getAttribute("username");
        User user = (username == null) ? null : service.findUser(username);
        if (user == null) {
            throw new NotLoggedInException("Log in to continue.");
        }
        if (user.isSuspended()) {
            throw new SecurityException("This account has been suspended.");
        }
        return user;
    }

    /** Like requireLogin, but the user must also be an administrator. */
    protected static User requireAdmin(HttpServletRequest req) {
        User user = requireLogin(req);
        if (!user.isAdmin()) {
            throw new SecurityException("Administrator access required.");
        }
        return user;
    }

    // ----- reading the URL -----

    /** One part of the path after the servlet name. For "/users/nova/status": part 0 = "users", part 1 = "nova". */
    protected static String pathPart(HttpServletRequest req, int index) {
        String path = req.getPathInfo(); // null, or text that starts with "/"
        if (path == null) {
            return null;
        }
        String[] parts = path.substring(1).split("/");
        return (index < parts.length && !parts[index].isEmpty()) ? parts[index] : null;
    }

    /** One value after "?" in the URL, for example ?q=awp. An empty value becomes null. */
    protected static String param(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    // ----- Exercise 3: type wrappers (Integer, Double) -----
    // A primitive (int, double) cannot be null. A wrapper object (Integer, Double) can.
    // Here null means "the user did not send this value".

    /** Text -> Double object. "120.5" -> 120.5. No text -> null (no limit). Bad text -> HTTP 400. */
    protected static Double toDouble(String text) {
        return (text == null) ? null : Double.valueOf(text);
    }

    /** Text from the path -> int. "15" -> 15. Bad or missing text means "this item does not exist" (404). */
    protected static int toId(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new NoSuchElementException("Not found.");
        }
    }

    /** A number from the JSON body as a Double object, or null when it is missing. */
    protected static Double getDouble(JsonObject body, String key) {
        JsonElement value = body.get(key);
        return (value == null || value.isJsonNull()) ? null : value.getAsDouble(); // autoboxing: double -> Double
    }

    /** A text from the JSON body, or null when it is missing. */
    protected static String getString(JsonObject body, String key) {
        JsonElement value = body.get(key);
        return (value == null || value.isJsonNull()) ? null : value.getAsString();
    }

    /** Stops with HTTP 400 when a value is missing. Generic, so it works for Double, String and other types. */
    protected static <T> T required(T value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " is required.");
        }
        return value;
    }
}
