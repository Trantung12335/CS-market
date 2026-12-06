package com.mycompany.csmarket;

import com.mycompany.csmarket.model.Exterior;
import com.mycompany.csmarket.model.Listing;
import com.mycompany.csmarket.model.ListingStatus;
import com.mycompany.csmarket.service.MemoryMarketService;
import com.mycompany.csmarket.util.ListUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Shows the 4 class exercises without Tomcat, so we can show the output in class.
 * Run: java -cp target/classes com.mycompany.csmarket.Demo
 */
public class Demo {

    public static void main(String[] args) {
        System.out.println("=== Exercise 1: simple enum ListingStatus ===");
        for (ListingStatus s : ListingStatus.values()) {      // values(): every item, in order
            System.out.println(s.ordinal() + " " + s);
        }
        ListingStatus sold = ListingStatus.valueOf("SOLD");    // valueOf(): text -> item
        System.out.println("valueOf(\"SOLD\") = " + sold + ", same item as SOLD? " + (sold == ListingStatus.SOLD));
        try {
            ListingStatus.valueOf("LOST");
        } catch (IllegalArgumentException e) {
            System.out.println("valueOf(\"LOST\") fails: " + e.getMessage());
        }

        System.out.println("\n=== Exercise 2: enum Exterior with fields and methods ===");
        for (Exterior e : Exterior.values()) {
            System.out.println(e.describe());
        }
        System.out.println("fromWear(0.3303) = " + Exterior.fromWear(0.3303));
        System.out.println("fromCode(\"MW\")   = " + Exterior.fromCode("MW"));

        System.out.println("\n=== Exercise 3: type wrappers ===");
        Double maxPrice = Double.valueOf("250.5"); // text -> Double object
        Double minPrice = null;                    // the box was empty: only a wrapper can hold null
        Integer id = Integer.valueOf("7");         // text -> Integer object
        int next = id + 1;                         // unboxing: Integer -> int
        ArrayList<Integer> ids = new ArrayList<>();
        ids.add(next);                             // autoboxing: int -> Integer (an ArrayList holds only objects)
        System.out.println("maxPrice=" + maxPrice + ", minPrice=" + minPrice + ", id=" + id + ", ids=" + ids);
        Integer a = 1000;
        Integer b = 1000;
        System.out.println("a == b: " + (a == b) + ", a.equals(b): " + a.equals(b) + "  (compare wrappers with equals)");

        System.out.println("\n=== Exercise 4: generic method ListUtil.filter with ArrayList ===");
        List<Listing> all = new MemoryMarketService().allListings();
        ArrayList<Listing> cheap = ListUtil.filter(all, l -> l.getPrice() < 100);       // T = Listing
        for (Listing l : cheap) {
            System.out.printf(Locale.ROOT, "  %-32s %8.2f%n", l.getName(), l.getPrice());
        }
        List<String> sellers = List.of("nova", "kiro", "mai", "dung", "linh");
        ArrayList<String> shortNames = ListUtil.filter(sellers, s -> s.length() <= 3);  // T = String
        System.out.println("sellers with 3 letters or fewer: " + shortNames);
    }
}
