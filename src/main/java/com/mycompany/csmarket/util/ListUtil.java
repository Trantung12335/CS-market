package com.mycompany.csmarket.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Exercise 4: a generic method that uses ArrayList. */
public final class ListUtil {

    private ListUtil() {
        // only static methods, so nobody needs an object of this class
    }

    /**
     * Returns a new ArrayList with only the items that pass the test.
     * T is a type parameter: the same method works for Listing, Transaction, Report, String, ...
     */
    public static <T> ArrayList<T> filter(List<T> items, Predicate<T> test) {
        ArrayList<T> result = new ArrayList<>();
        for (T item : items) {
            if (test.test(item)) {
                result.add(item);
            }
        }
        return result;
    }
}
