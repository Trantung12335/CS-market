package com.mycompany.csmarket.service;

import com.mycompany.csmarket.dao.ListingDAO;
import com.mycompany.csmarket.dao.OfferDAO;
import com.mycompany.csmarket.dao.ReportDAO;
import com.mycompany.csmarket.dao.TransactionDAO;
import com.mycompany.csmarket.dao.UserDAO;
import com.mycompany.csmarket.model.Exterior;
import com.mycompany.csmarket.model.Listing;
import com.mycompany.csmarket.model.ListingStatus;
import com.mycompany.csmarket.model.Offer;
import com.mycompany.csmarket.model.Report;
import com.mycompany.csmarket.model.Transaction;
import com.mycompany.csmarket.model.User;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * The real service: it keeps the data in PostgreSQL through the DAO classes.
 * Each method calls the DAO. A database error (SQLException) becomes an
 * IllegalStateException, so the controller sends HTTP 409 with the message.
 */
public class DbMarketService implements MarketService {
    private final UserDAO userDAO = new UserDAO();
    private final ListingDAO listingDAO = new ListingDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final ReportDAO reportDAO = new ReportDAO();
    private final OfferDAO offerDAO = new OfferDAO();

    /** A piece of code that can throw SQLException. */
    private interface SqlCall<T> {
        T run() throws SQLException;
    }

    /** Runs the code. A SQLException becomes an IllegalStateException with the same message. */
    private static <T> T db(SqlCall<T> call) {
        try {
            return call.run();
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    /** Stops with HTTP 404 when the DAO found nothing. */
    private static <T> T found(T value, String what) {
        if (value == null) {
            throw new NoSuchElementException(what + " not found.");
        }
        return value;
    }

    // ----- accounts -----

    @Override
    public User login(String email, String password) {
        User user = db(() -> userDAO.login(email, password));
        if (user != null && user.isSuspended()) {
            throw new SecurityException("This account has been suspended.");
        }
        return user;
    }

    @Override
    public User register(String username, String email, String password) {
        if (username == null || !username.matches("\\w{3,20}")) {
            throw new IllegalArgumentException("Use 3-20 characters: letters, numbers or underscore.");
        }
        if (email == null || !email.matches("\\S+@\\S+\\.\\S+")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        if (password == null || password.length() < 8 || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new IllegalArgumentException("Use at least 8 characters, with a letter and a number.");
        }
        try {
            return userDAO.register(username, email, password);
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) { // 23505 = UNIQUE rule broken
                throw new IllegalStateException("That username or email is already taken.");
            }
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    @Override
    public User findUser(String username) {
        return db(() -> userDAO.findUser(username));
    }

    // ----- profile -----

    @Override
    public void updateEmail(String username, String email) {
        if (email == null || !email.matches("\\S+@\\S+\\.\\S+")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        db(() -> { userDAO.updateEmail(username, email); return null; }); // email taken -> 409
    }

    @Override
    public void changePassword(String username, String currentPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 8 || !newPassword.matches(".*[A-Za-z].*") || !newPassword.matches(".*\\d.*")) {
            throw new IllegalArgumentException("Use at least 8 characters, with a letter and a number.");
        }
        try {
            userDAO.changePassword(username, currentPassword, newPassword);
        } catch (SQLException e) {
            throw new SecurityException(e.getMessage()); // wrong current password -> 403
        }
    }

    // ----- listings -----

    @Override
    public List<Listing> searchListings(String text, String category, Double minPrice, Double maxPrice,
                                        List<Exterior> exteriors, String sort) {
        List<String> conditions = new ArrayList<>(); // Exterior -> the text in the database, e.g. "Factory New"
        for (Exterior e : exteriors) {
            conditions.add(e.getDisplayName());
        }
        return db(() -> listingDAO.searchListings(text, category, minPrice, maxPrice, conditions, sort));
    }

    @Override
    public Listing getListing(int id) {
        return found(db(() -> listingDAO.getListing(id)), "Listing");
    }

    @Override
    public List<Listing> listingsOf(String seller) {
        return db(() -> listingDAO.listingsOf(seller));
    }

    @Override
    public Listing createListing(String seller, String name, String category, double wear, double price) {
        return db(() -> listingDAO.createListing(seller, name, category, wear, price));
    }

    @Override
    public void updateListing(String seller, int id, String name, String category, double wear, double price) {
        db(() -> { listingDAO.updateListing(seller, id, name, category, wear, price); return null; });
    }

    @Override
    public void deleteListing(String seller, int id) {
        db(() -> { listingDAO.deleteListing(seller, id); return null; });
    }

    // ----- transactions -----

    @Override
    public Transaction purchase(String buyer, int listingId) {
        return db(() -> transactionDAO.purchase(buyer, listingId));
    }

    @Override
    public List<Transaction> transactionsOf(String username) {
        return db(() -> transactionDAO.transactionsOf(username));
    }

    // ----- reports -----

    @Override
    public void createReport(String reporter, int listingId, String reason, String details) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Choose a reason.");
        }
        db(() -> { reportDAO.createReport(reporter, listingId, reason, details); return null; });
    }

    // ----- offers (Make offer) -----

    @Override
    public Offer makeOffer(String buyer, int listingId, double price) {
        if (price <= 0) {
            throw new IllegalArgumentException("The price must be more than 0.");
        }
        return db(() -> offerDAO.makeOffer(buyer, listingId, price));
    }

    @Override
    public List<Offer> offersToSeller(String seller) {
        return db(() -> offerDAO.offersToSeller(seller));
    }

    @Override
    public List<Offer> offersFromBuyer(String buyer) {
        return db(() -> offerDAO.offersFromBuyer(buyer));
    }

    @Override
    public void cancelOffer(String buyer, int offerId) {
        db(() -> { offerDAO.cancelOffer(buyer, offerId); return null; });
    }

    @Override
    public void rejectOffer(String seller, int offerId) {
        db(() -> { offerDAO.rejectOffer(seller, offerId); return null; });
    }

    @Override
    public Transaction acceptOffer(String seller, int offerId) {
        return db(() -> transactionDAO.getTransaction(offerDAO.acceptOffer(seller, offerId)));
    }

    // ----- administrator -----

    @Override
    public List<User> allUsers() {
        return db(userDAO::allUsers);
    }

    @Override
    public List<Listing> allListings() {
        return db(listingDAO::allListings);
    }

    @Override
    public List<Report> allReports() {
        return db(reportDAO::allReports);
    }

    @Override
    public void setUserStatus(String username, String status) {
        User user = found(findUser(username), "User");
        if (user.isAdmin()) {
            throw new IllegalStateException("Administrator accounts cannot be suspended.");
        }
        if (!"ACTIVE".equals(status) && !"SUSPENDED".equals(status)) {
            throw new IllegalArgumentException("Status must be ACTIVE or SUSPENDED.");
        }
        db(() -> { userDAO.setUserStatus(username, status); return null; });
    }

    @Override
    public void setListingStatus(int id, ListingStatus status) {
        if (status == ListingStatus.SOLD) {
            throw new IllegalArgumentException("Only a purchase can mark a listing as sold.");
        }
        db(() -> { listingDAO.setListingStatus(id, status.name()); return null; });
    }

    @Override
    public void resolveReport(int id, String action) {
        if (!"REMOVE_LISTING".equals(action) && !"DISMISS".equals(action)) {
            throw new IllegalArgumentException("Action must be REMOVE_LISTING or DISMISS.");
        }
        db(() -> { reportDAO.resolveReport(id, action); return null; });
    }

    @Override
    public int deleteUnsoldListingsOf(String username) {
        found(findUser(username), "User");
        return db(() -> listingDAO.deleteUnsoldListingsOf(username));
    }
}
