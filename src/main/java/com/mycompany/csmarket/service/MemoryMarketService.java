package com.mycompany.csmarket.service;

import com.mycompany.csmarket.model.Exterior;
import com.mycompany.csmarket.model.Listing;
import com.mycompany.csmarket.model.ListingStatus;
import com.mycompany.csmarket.model.Offer;
import com.mycompany.csmarket.model.Report;
import com.mycompany.csmarket.model.Role;
import com.mycompany.csmarket.model.Transaction;
import com.mycompany.csmarket.model.User;
import com.mycompany.csmarket.util.ListUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * TEMPORARY service. It keeps the data in memory, so the data is lost when Tomcat stops.
 * It lets the controller and the web pages work before the database is ready.
 * The database team writes a new class that implements MarketService with JDBC and PostgreSQL.
 * Then we change one line in BaseServlet. The controller does not change.
 *
 * All public methods are synchronized: Tomcat runs many requests at the same time,
 * and 2 buyers must not buy the same item.
 */
public class MemoryMarketService implements MarketService {
    private final ArrayList<User> users = new ArrayList<>();
    private final ArrayList<Listing> listings = new ArrayList<>();
    private final ArrayList<Transaction> transactions = new ArrayList<>();
    private final ArrayList<Report> reports = new ArrayList<>();
    private final ArrayList<Offer> offers = new ArrayList<>();
    private int nextId = 1; // one counter for all new ids is enough here

    public MemoryMarketService() {
        // Sample data, the same as mock-data.js. The password of every account is demo123.
        users.add(new User("admin", "admin@market.local", "demo123", Role.ADMIN));
        for (String name : new String[] {"nova", "kiro", "mai", "dung", "linh"}) {
            users.add(new User(name, name + "@x.com", "demo123", Role.MEMBER));
        }
        createListing("nova", "AWP | Medusa", "Rifles", 0.3303, 231.00);
        createListing("kiro", "AK-47 | Fire Serpent", "Rifles", 0.3389, 189.50);
        createListing("mai", "Specialist Gloves | Crimson Kimono", "Gloves", 0.3838, 142.50);
        createListing("dung", "AK-47 | Fire Serpent", "Rifles", 0.0698, 722.22);
        createListing("linh", "M4A1-S | Welcome to the Jungle", "Rifles", 0.0412, 96.80);
        createListing("nova", "M9 Bayonet | Doppler", "Knives", 0.0121, 612.00);
        createListing("kiro", "Karambit | Marble Fade", "Knives", 0.0533, 1090.00);
        createListing("mai", "Desert Eagle | Blaze", "Pistols", 0.0089, 540.00);
        createListing("dung", "USP-S | Kill Confirmed", "Pistols", 0.0921, 58.40);
        createListing("linh", "P90 | Asiimov", "SMGs", 0.6120, 9.75);
        createListing("nova", "Sport Gloves | Vice", "Gloves", 0.1104, 880.00);
        createListing("kiro", "Negev | Power Loader", "Heavy", 0.2210, 4.20);
        createReport("mai", 10, "Wrong float or exterior", "Listed float does not match the inspect link.");
        createReport("dung", 7, "Scam or fraud", "Price is far below market, seller may not own the item.");
    }

    // ----- accounts -----

    @Override
    public synchronized User login(String email, String password) {
        for (User u : users) {
            if (u.getEmail().equalsIgnoreCase(email) && u.checkPassword(password)) {
                if (u.isSuspended()) {
                    throw new SecurityException("This account has been suspended.");
                }
                return u;
            }
        }
        return null;
    }

    @Override
    public synchronized User register(String username, String email, String password) {
        if (username == null || !username.matches("\\w{3,20}")) {
            throw new IllegalArgumentException("Use 3-20 characters: letters, numbers or underscore.");
        }
        if (email == null || !email.matches("\\S+@\\S+\\.\\S+")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        if (password == null || password.length() < 8 || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new IllegalArgumentException("Use at least 8 characters, with a letter and a number.");
        }
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username)) {
                throw new IllegalStateException("That username is already taken.");
            }
            if (u.getEmail().equalsIgnoreCase(email)) {
                throw new IllegalStateException("That email is already registered.");
            }
        }
        User user = new User(username, email, password, Role.MEMBER);
        users.add(user);
        return user;
    }

    @Override
    public synchronized User findUser(String username) {
        for (User u : users) {
            if (u.getUsername().equals(username)) {
                return u;
            }
        }
        return null;
    }

    // ----- listings -----

    @Override
    public synchronized List<Listing> searchListings(String text, String category, Double minPrice, Double maxPrice,
                                                     List<Exterior> exteriors, String sort) {
        ArrayList<Listing> result = ListUtil.filter(listings, l ->
                l.getStatus() == ListingStatus.AVAILABLE
                && (text == null || l.getName().toLowerCase().contains(text.toLowerCase()))
                && (category == null || l.getCategory().equals(category))
                && (minPrice == null || l.getPrice() >= minPrice) // the Double is unboxed to a double here
                && (maxPrice == null || l.getPrice() <= maxPrice)
                && (exteriors.isEmpty() || exteriors.contains(Exterior.fromWear(l.getWear()))));
        result.sort(order(sort));
        return result;
    }

    @Override
    public synchronized Listing getListing(int id) {
        for (Listing l : listings) {
            if (l.getId() == id) {
                return l;
            }
        }
        throw new NoSuchElementException("Listing not found.");
    }

    @Override
    public synchronized List<Listing> listingsOf(String seller) {
        ArrayList<Listing> mine = ListUtil.filter(listings, l -> l.getSeller().equals(seller));
        mine.sort(order("newest"));
        return mine;
    }

    @Override
    public synchronized Listing createListing(String seller, String name, String category, double wear, double price) {
        Listing listing = new Listing(nextId, seller, name, category, wear, price); // throws if a value is bad
        nextId++; // use the id only when the listing is valid
        listings.add(listing);
        return listing;
    }

    @Override
    public synchronized void updateListing(String seller, int id, String name, String category, double wear, double price) {
        ownedListing(seller, id).update(name, category, wear, price);
    }

    @Override
    public synchronized void deleteListing(String seller, int id) {
        listings.remove(ownedListing(seller, id));
    }

    // ----- transactions -----

    @Override
    public synchronized Transaction purchase(String buyer, int listingId) {
        Listing listing = getListing(listingId);
        if (listing.getSeller().equals(buyer)) {
            throw new SecurityException("You cannot buy your own listing.");
        }
        if (listing.getStatus() != ListingStatus.AVAILABLE) {
            throw new IllegalStateException("This item is no longer available.");
        }
        listing.setStatus(ListingStatus.SOLD);
        rejectPendingOffers(listingId);
        Transaction t = new Transaction(nextId++, listing, buyer);
        transactions.add(t);
        return t;
    }

    @Override
    public synchronized List<Transaction> transactionsOf(String username) {
        ArrayList<Transaction> mine = ListUtil.filter(transactions,
                t -> t.getBuyer().equals(username) || t.getSeller().equals(username));
        mine.sort(Comparator.comparingInt(Transaction::getId).reversed()); // a bigger id is newer
        return mine;
    }

    // ----- reports -----

    @Override
    public synchronized void createReport(String reporter, int listingId, String reason, String details) {
        Listing listing = getListing(listingId);
        ArrayList<Report> same = ListUtil.filter(reports, r -> r.getListingId() == listingId
                && r.getReporter().equals(reporter) && r.getStatus().equals("OPEN"));
        if (!same.isEmpty()) {
            throw new IllegalStateException("You have already reported this listing.");
        }
        reports.add(new Report(nextId, listing, reporter, reason, details)); // throws if the reason is missing
        nextId++;
    }

    // ----- offers (Make offer) -----

    @Override
    public synchronized Offer makeOffer(String buyer, int listingId, double price) {
        Listing listing = getListing(listingId);
        if (listing.getSeller().equals(buyer)) {
            throw new SecurityException("You cannot make an offer on your own listing.");
        }
        if (listing.getStatus() != ListingStatus.AVAILABLE) {
            throw new IllegalStateException("This item is no longer available.");
        }
        for (Offer o : offers) {
            if (o.getListingId() == listingId && o.getBuyer().equals(buyer) && o.getStatus().equals("PENDING")) {
                throw new IllegalStateException("You already have a pending offer for this listing.");
            }
        }
        Offer offer = new Offer(nextId, listing, buyer, price); // throws if the price is bad
        nextId++;
        offers.add(offer);
        return offer;
    }

    @Override
    public synchronized List<Offer> offersToSeller(String seller) {
        return newestFirst(ListUtil.filter(offers, o -> o.getSeller().equals(seller)));
    }

    @Override
    public synchronized List<Offer> offersFromBuyer(String buyer) {
        return newestFirst(ListUtil.filter(offers, o -> o.getBuyer().equals(buyer)));
    }

    @Override
    public synchronized void cancelOffer(String buyer, int offerId) {
        Offer offer = pendingOffer(offerId);
        if (!offer.getBuyer().equals(buyer)) {
            throw new SecurityException("You can only cancel your own offers.");
        }
        offer.setStatus("CANCELLED");
    }

    @Override
    public synchronized void rejectOffer(String seller, int offerId) {
        Offer offer = pendingOffer(offerId);
        if (!offer.getSeller().equals(seller)) {
            throw new SecurityException("You can only answer offers on your own listings.");
        }
        offer.setStatus("REJECTED");
    }

    @Override
    public synchronized Transaction acceptOffer(String seller, int offerId) {
        Offer offer = pendingOffer(offerId);
        if (!offer.getSeller().equals(seller)) {
            throw new SecurityException("You can only answer offers on your own listings.");
        }
        Listing listing = getListing(offer.getListingId());
        if (listing.getStatus() != ListingStatus.AVAILABLE) {
            throw new IllegalStateException("This item is no longer available.");
        }
        offer.setStatus("ACCEPTED");
        listing.setStatus(ListingStatus.SOLD);
        rejectPendingOffers(listing.getId()); // the other buyers lose
        Transaction t = new Transaction(nextId++, listing, offer.getBuyer(), offer.getPrice());
        transactions.add(t);
        return t;
    }

    // ----- administrator -----

    @Override
    public synchronized List<User> allUsers() {
        return new ArrayList<>(users); // a copy, so nobody changes our list while Gson reads it
    }

    @Override
    public synchronized List<Listing> allListings() {
        ArrayList<Listing> all = new ArrayList<>(listings);
        all.sort(order("newest"));
        return all;
    }

    @Override
    public synchronized List<Report> allReports() {
        ArrayList<Report> all = new ArrayList<>(reports);
        // OPEN reports first (false comes before true), then the newest
        all.sort(Comparator.comparing((Report r) -> !r.getStatus().equals("OPEN"))
                .thenComparing(Comparator.comparingInt(Report::getId).reversed()));
        return all;
    }

    @Override
    public synchronized void setUserStatus(String username, String status) {
        User user = findUser(username);
        if (user == null) {
            throw new NoSuchElementException("User not found.");
        }
        if (user.getRole() == Role.ADMIN) {
            throw new IllegalStateException("Administrator accounts cannot be suspended.");
        }
        user.setStatus(status);
    }

    @Override
    public synchronized void setListingStatus(int id, ListingStatus status) {
        Listing listing = getListing(id);
        if (listing.getStatus() == ListingStatus.SOLD) {
            throw new IllegalStateException("Sold listings cannot be changed.");
        }
        if (status == ListingStatus.SOLD) {
            throw new IllegalArgumentException("Only a purchase can mark a listing as sold.");
        }
        listing.setStatus(status);
    }

    @Override
    public synchronized void resolveReport(int id, String action) {
        Report report = null;
        for (Report r : reports) {
            if (r.getId() == id) {
                report = r;
            }
        }
        if (report == null) {
            throw new NoSuchElementException("Report not found.");
        }
        if (!report.getStatus().equals("OPEN")) {
            throw new IllegalStateException("This report was already reviewed.");
        }
        if ("DISMISS".equals(action)) {
            report.setStatus("DISMISSED");
        } else if ("REMOVE_LISTING".equals(action)) {
            Listing listing = getListing(report.getListingId());
            if (listing.getStatus() == ListingStatus.SOLD) {
                throw new IllegalStateException("This item was already sold, so it cannot be removed. Dismiss the report instead.");
            }
            listing.setStatus(ListingStatus.REMOVED);
            for (Report r : reports) { // close every open report about this listing
                if (r.getListingId() == listing.getId() && r.getStatus().equals("OPEN")) {
                    r.setStatus("RESOLVED");
                }
            }
        } else {
            throw new IllegalArgumentException("Action must be REMOVE_LISTING or DISMISS.");
        }
    }

    @Override
    public synchronized int deleteUnsoldListingsOf(String username) {
        User user = findUser(username);
        if (user == null) {
            throw new NoSuchElementException("User not found.");
        }
        if (!user.isSuspended()) {
            throw new IllegalStateException("Suspend this user first.");
        }
        // SOLD listings stay, so the buyers still see their purchases
        ArrayList<Listing> gone = ListUtil.filter(listings,
                l -> l.getSeller().equals(username) && l.getStatus() != ListingStatus.SOLD);
        for (Listing l : gone) {
            int id = l.getId();
            reports.removeIf(r -> r.getListingId() == id);
            offers.removeIf(o -> o.getListingId() == id);
        }
        listings.removeAll(gone);
        return gone.size();
    }

    // ----- helpers -----

    /** The offer, if it exists and is still PENDING. */
    private Offer pendingOffer(int offerId) {
        for (Offer o : offers) {
            if (o.getId() == offerId) {
                if (!o.getStatus().equals("PENDING")) {
                    throw new IllegalStateException("This offer was already answered.");
                }
                return o;
            }
        }
        throw new NoSuchElementException("Offer not found.");
    }

    /** After a sale, the other PENDING offers on this listing are rejected. */
    private void rejectPendingOffers(int listingId) {
        for (Offer o : offers) {
            if (o.getListingId() == listingId && o.getStatus().equals("PENDING")) {
                o.setStatus("REJECTED");
            }
        }
    }

    /** A bigger id is newer. */
    private static List<Offer> newestFirst(ArrayList<Offer> list) {
        list.sort(Comparator.comparingInt(Offer::getId).reversed());
        return list;
    }

    /** The listing, if this seller owns it and it is still available. */
    private Listing ownedListing(String seller, int id) {
        Listing listing = getListing(id);
        if (!listing.getSeller().equals(seller)) {
            throw new SecurityException("You can only change your own listings.");
        }
        if (listing.getStatus() != ListingStatus.AVAILABLE) {
            throw new IllegalStateException("This listing is " + listing.getStatus().name().toLowerCase() + " and cannot be changed.");
        }
        return listing;
    }

    /** The sort order that the marketplace page asks for. */
    private static Comparator<Listing> order(String sort) {
        if (sort == null) {
            sort = "newest";
        }
        switch (sort) {
            case "price_asc":  return Comparator.comparingDouble(Listing::getPrice);
            case "price_desc": return Comparator.comparingDouble(Listing::getPrice).reversed();
            case "wear_asc":   return Comparator.comparingDouble(Listing::getWear);
            case "wear_desc":  return Comparator.comparingDouble(Listing::getWear).reversed();
            default:           return Comparator.comparingInt(Listing::getId).reversed(); // newest first
        }
    }
}
