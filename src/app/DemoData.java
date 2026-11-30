package app;

import java.time.LocalDateTime;
import java.util.List;

import data_access.InMemoryMarketplaceDataAccessObject;
import entity.Listing;
import entity.ListingBuilder;
import entity.PasswordHasher;
import entity.Review;
import entity.User;
import entity.UserBuilder;

/**
 * Sample accounts and listings, so the marketplace isn't empty the first time it opens.
 * Log in as demo@mail.utoronto.ca with the password Password1!
 *
 * @author Tony Lin
 */
final class DemoData {
    static final String PASSWORD = "Password1!";

    private DemoData() {
    }

    /**
     * Adds the sample data.
     *
     * @param store where to add it
     */
    static void load(InMemoryMarketplaceDataAccessObject store) {
        // Hashing is deliberately slow, so the demo accounts share one hash of the same password.
        final String passwordHash = PasswordHasher.hash(PASSWORD);
        final User demo = user("Demo", "Student", "demo", "St. George",
                "Second-year CS student. Usually around Bahen or Robarts.");
        final User maya = user("Maya", "Chen", "mayachen", "St. George",
                "Moving out in April, so everything must go!");
        final User arjun = user("Arjun", "Patel", "arjunp", "Mississauga",
                "Engineering at UTM. Happy to meet at the Instructional Centre.");
        final User sofia = user("Sofia", "Rossi", "sofiar", "Scarborough",
                "Life sci student, selling things I don't use anymore.");
        for (User user : List.of(demo, maya, arjun, sofia)) {
            user.setPasswordHash(passwordHash);
            store.save(user);
        }
        maya.addReview(new Review("r1", demo, maya, 0, 5f, "Quick and friendly.", true, LocalDateTime.now()));
        maya.addReview(new Review("r2", sofia, maya, 0, 4.5f, "Item as described.", true, LocalDateTime.now()));
        arjun.addReview(new Review("r3", maya, arjun, 0, 4f, "Easy pickup.", true, LocalDateTime.now()));

        final LocalDateTime now = LocalDateTime.now();
        listing(store, maya, "CSC207 textbook (Design Patterns)",
                "Clean copy with a few highlighted pages. Great for the design patterns unit.",
                35, "Books", "Good", now.minusHours(2));
        listing(store, arjun, "Road bike, 54cm frame",
                "Shimano gears, new brake pads this fall. Lock included. Pick up at UTM.",
                180, "Bikes & gear", "Good", now.minusHours(5));
        listing(store, sofia, "IKEA desk lamp",
                "Warm white LED bulb included. Works perfectly.", 12, "Home & kitchen", "Like new",
                now.minusHours(9));
        listing(store, maya, "Two-seat sofa",
                "Grey fabric, very comfy. You'll need a friend to help carry it.", 120, "Furniture", "Fair",
                now.minusDays(1));
        listing(store, arjun, "TI-84 Plus graphing calculator",
                "Allowed in most math and stats exams. Batteries included.", 60, "Electronics", "Like new",
                now.minusDays(1).minusHours(3));
        listing(store, sofia, "BIO130 lab coat and goggles",
                "Used for one term. Size M.", 15, "Clothing", "Good", now.minusDays(2));
        listing(store, maya, "Mini fridge",
                "Perfect for residence. Quiet and cold.", 75, "Home & kitchen", "Good", now.minusDays(3));
        listing(store, demo, "MAT137 course notes bundle",
                "Printed and annotated lecture notes for the whole year.", 20, "Books", "Good",
                now.minusDays(4));
        listing(store, arjun, "Noise-cancelling headphones",
                "Over-ear, about two hours of battery left on a full charge. Case included.",
                95, "Electronics", "Fair", now.minusDays(5));
        listing(store, sofia, "UofT varsity hoodie",
                "Navy, size L, worn a handful of times.", 30, "Clothing", "Like new", now.minusDays(6));
        listing(store, maya, "Bookshelf, 5 shelves", "Solid wood. Some scuffs on the side.", 40,
                "Furniture", "Good", now.minusDays(8));
        listing(store, demo, "Free moving boxes", "About ten boxes, various sizes. Come grab them.", 0,
                "Other", "Good", now.minusDays(9));

        // A sample chat about the textbook, so Messages isn't empty in the demo.
        final LocalDateTime chatStart = now.minusMinutes(50);
        store.setCurrentUsername("demo");
        final long chat = store.startConversation(1);
        store.addSampleMessage(chat, "demo", "Hi! Is the CSC207 textbook still available?", chatStart);
        store.addSampleMessage(chat, "mayachen", "Yes it is! The highlighting is only in the first few chapters.",
                chatStart.plusMinutes(8));
        store.addSampleMessage(chat, "demo", "Great. Could we meet at Bahen tomorrow around 2?",
                chatStart.plusMinutes(20));
        store.addSampleMessage(chat, "mayachen", "Works for me, see you in the lobby.", chatStart.plusMinutes(30));
        store.setCurrentUsername(null);

        final Listing calculator = store.getListing(5);
        demo.addBookmark(calculator);
        demo.addBookmark(store.getListing(2));
        store.saveUser(demo);
    }

    private static User user(String first, String last, String username, String campus, String bio) {
        return new UserBuilder()
                .firstName(first)
                .lastName(last)
                .username(username)
                .email(username + "@mail.utoronto.ca")
                .campus(campus)
                .bio(bio)
                .build();
    }

    private static void listing(InMemoryMarketplaceDataAccessObject store, User seller, String title,
                                String description, double price, String category, String condition,
                                LocalDateTime posted) {
        final Listing listing = new ListingBuilder()
                .name(title)
                .description(description)
                .price(price)
                .categories(List.of(category))
                .condition(condition)
                .campus(seller.getCampus())
                .seller(seller)
                .timePosted(posted)
                .build();
        try {
            store.saveListing(listing);
        }
        catch (java.io.IOException exception) {
            throw new IllegalStateException("Couldn't add demo listing " + title, exception);
        }
    }
}
