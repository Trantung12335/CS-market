package com.mycompany.csmarket.service;

import com.mycompany.csmarket.model.Exterior;
import com.mycompany.csmarket.model.Listing;
import com.mycompany.csmarket.model.ListingStatus;
import com.mycompany.csmarket.model.Offer;
import com.mycompany.csmarket.model.Report;
import com.mycompany.csmarket.model.Transaction;
import com.mycompany.csmarket.model.User;
import java.util.List;

/**
 * The API between the controller tier and the service tier.
 * The controller calls only these methods. It never runs SQL.
 *
 * A service reports a problem with one of these exceptions. The controller turns it into an HTTP code:
 *   IllegalArgumentException -> 400 (bad input)
 *   SecurityException        -> 403 (not allowed)
 *   NoSuchElementException   -> 404 (not found)
 *   IllegalStateException    -> 409 (conflict, for example "already sold")
 */
public interface MarketService {

    // ----- accounts -----

    /** Returns null when the email or the password is wrong. */
    User login(String email, String password);

    User register(String username, String email, String password);

    /** Returns null when there is no user with this name. */
    User findUser(String username);

    // ----- profile -----

    /** The user changes their email. The username cannot change. */
    void updateEmail(String username, String email);

    /** The user changes their password. The current password must be correct. */
    void changePassword(String username, String currentPassword, String newPassword);

    // ----- listings -----

    /** Only AVAILABLE listings. minPrice and maxPrice can be null (no limit). An empty exteriors list means all. */
    List<Listing> searchListings(String text, String category, Double minPrice, Double maxPrice,
                                 List<Exterior> exteriors, String sort);

    Listing getListing(int id);

    List<Listing> listingsOf(String seller);

    Listing createListing(String seller, String name, String category, double wear, double price);

    void updateListing(String seller, int id, String name, String category, double wear, double price);

    void deleteListing(String seller, int id);

    // ----- transactions -----

    Transaction purchase(String buyer, int listingId);

    /** The purchases and the sales of this user, newest first. */
    List<Transaction> transactionsOf(String username);

    // ----- reports -----

    void createReport(String reporter, int listingId, String reason, String details);

    // ----- offers (Make offer) -----

    Offer makeOffer(String buyer, int listingId, double price);

    /** Offers on my listings (I am the seller). */
    List<Offer> offersToSeller(String seller);

    /** Offers that I made (I am the buyer). */
    List<Offer> offersFromBuyer(String buyer);

    void cancelOffer(String buyer, int offerId);

    void rejectOffer(String seller, int offerId);

    /** The listing becomes SOLD at the offer price. Returns the new transaction. */
    Transaction acceptOffer(String seller, int offerId);

    // ----- administrator -----

    List<User> allUsers();

    List<Listing> allListings();

    List<Report> allReports();

    /** status: ACTIVE or SUSPENDED. */
    void setUserStatus(String username, String status);

    /** status: AVAILABLE or REMOVED. */
    void setListingStatus(int id, ListingStatus status);

    /** action: REMOVE_LISTING or DISMISS. */
    void resolveReport(int id, String action);

    /** Deletes all unsold listings of a SUSPENDED user. Returns how many were deleted. */
    int deleteUnsoldListingsOf(String username);
}
