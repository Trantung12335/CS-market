package com.mycompany.csmarket.model;

import java.util.Locale;

/**
 * Exercise 2: an enum with instance variables, a constructor and methods.
 * The exterior (condition) of a CS:GO skin. The server finds it from the wear value (0.00 to 1.00).
 */
public enum Exterior {
    FACTORY_NEW   ("Factory New",    "FN", 0.00, 0.07),
    MINIMAL_WEAR  ("Minimal Wear",   "MW", 0.07, 0.15),
    FIELD_TESTED  ("Field-Tested",   "FT", 0.15, 0.38),
    WELL_WORN     ("Well-Worn",      "WW", 0.38, 0.45),
    BATTLE_SCARRED("Battle-Scarred", "BS", 0.45, 1.00);

    private final String displayName; // the text that the web page shows
    private final String code;        // the short code that the wear filter sends
    private final double minWear;     // the lowest wear of this exterior
    private final double maxWear;     // the wear where the next exterior starts

    Exterior(String displayName, String code, double minWear, double maxWear) {
        this.displayName = displayName;
        this.code = code;
        this.minWear = minWear;
        this.maxWear = maxWear;
    }

    public String getDisplayName() { return displayName; }
    public String getCode()        { return code; }
    public double getMinWear()     { return minWear; }
    public double getMaxWear()     { return maxWear; }

    /** Example: "Field-Tested (FT): wear 0.15 to 0.38". */
    public String describe() {
        return String.format(Locale.ROOT, "%s (%s): wear %.2f to %.2f", displayName, code, minWear, maxWear);
    }

    /** Wear 0.3303 -> FIELD_TESTED. It uses values() to check each exterior in order. */
    public static Exterior fromWear(double wear) {
        if (!(wear >= 0 && wear <= 1)) { // this form also stops NaN ("not a number")
            throw new IllegalArgumentException("Wear must be a number from 0 to 1.");
        }
        for (Exterior e : values()) {
            if (wear < e.maxWear) {
                return e;
            }
        }
        return BATTLE_SCARRED; // wear is exactly 1.00
    }

    /** Code "MW" -> MINIMAL_WEAR. */
    public static Exterior fromCode(String code) {
        for (Exterior e : values()) {
            if (e.code.equalsIgnoreCase(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown wear code: " + code);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
