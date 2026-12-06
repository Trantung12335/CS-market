package com.mycompany.csmarket.dao;

import com.mycompany.csmarket.model.Offer;
import com.mycompany.csmarket.model.Transaction;
import java.sql.SQLException;
import java.util.List;

/** Run schema.sql + seed.sql first. Each line prints OK or FAIL. */
public class OfferDAOTest {

    static void check(String what, boolean ok) {
        System.out.println((ok ? "OK    " : "FAIL  ") + what);
    }

    public static void main(String[] args) throws SQLException {
        OfferDAO dao = new OfferDAO();
        ListingDAO listings = new ListingDAO();

        check("seed: nova has 1 offer to answer", dao.offersToSeller("nova").size() == 1);
        check("seed: linh made 1 offer", dao.offersFromBuyer("linh").size() == 1);

        // 2 buyers offer for listing 6 (M9 Bayonet | Doppler, seller nova, $612)
        Offer a = dao.makeOffer("kiro", 6, 550.0);
        Offer b = dao.makeOffer("mai", 6, 580.0);
        System.out.println("      new offer: " + a);
        check("offer is PENDING, with the list price", a.getStatus().equals("PENDING") && a.getListingPrice() == 612.0);
        try {
            dao.makeOffer("kiro", 6, 560.0);
            check("only 1 pending offer per buyer and listing", false);
        } catch (SQLException e) {
            check("only 1 pending offer per buyer and listing: " + e.getMessage(), true);
        }
        try {
            dao.makeOffer("nova", 6, 1.0);
            check("cannot offer on your own listing", false);
        } catch (SQLException e) {
            check("cannot offer on your own listing: " + e.getMessage(), true);
        }

        // kiro cancels, then offers again (allowed: the old one is not PENDING any more)
        dao.cancelOffer("kiro", a.getId());
        check("cancelled offer is CANCELLED", dao.getOffer(a.getId()).getStatus().equals("CANCELLED"));
        Offer a2 = dao.makeOffer("kiro", 6, 590.0);
        try {
            dao.rejectOffer("kiro", b.getId());          // kiro is not the seller
            check("only the seller can reject", false);
        } catch (SQLException e) {
            check("only the seller can reject: " + e.getMessage(), true);
        }

        // nova accepts mai's offer: listing SOLD, kiro's offer REJECTED, transaction at $580
        int transactionId = dao.acceptOffer("nova", b.getId());
        Transaction t = new TransactionDAO().getTransaction(transactionId);
        System.out.println("      accepted: " + t);
        check("offer is ACCEPTED", dao.getOffer(b.getId()).getStatus().equals("ACCEPTED"));
        check("listing 6 is SOLD", listings.getListing(6).getStatus().equals("SOLD"));
        check("other offer is REJECTED", dao.getOffer(a2.getId()).getStatus().equals("REJECTED"));
        check("transaction uses the offer price", t.getPrice() == 580.0 && t.getBuyerName().equals("mai"));
        try {
            dao.makeOffer("linh", 6, 600.0);
            check("cannot offer on a SOLD listing", false);
        } catch (SQLException e) {
            check("cannot offer on a SOLD listing: " + e.getMessage(), true);
        }

        // seller rejects linh's seed offer on Desert Eagle (listing 8, seller mai)
        List<Offer> toMai = dao.offersToSeller("mai");
        dao.rejectOffer("mai", toMai.get(0).getId());
        check("seller rejected the offer", dao.getOffer(toMai.get(0).getId()).getStatus().equals("REJECTED"));
    }
}
