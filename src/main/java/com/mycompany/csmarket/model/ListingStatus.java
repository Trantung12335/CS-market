package com.mycompany.csmarket.model;

/**
 * Exercise 1: a simple enum.
 * The state of a listing. The web pages send and show these same names.
 *
 * values()  -> all items, used in AdminServlet to tell the user which values are allowed.
 * valueOf() -> text to item, used in AdminServlet to read the status that the admin page sends.
 */
public enum ListingStatus {
    AVAILABLE,
    SOLD,
    REMOVED
}
