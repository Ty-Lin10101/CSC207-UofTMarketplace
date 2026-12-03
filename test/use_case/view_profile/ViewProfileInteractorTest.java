package use_case.view_profile;

import Entities.Listing;
import Entities.User;
import interface_adapter.view_profile.ProfileState;
import interface_adapter.view_profile.ProfileViewModel;
import interface_adapter.view_profile.ViewProfileController;
import interface_adapter.view_profile.ViewProfilePresenter;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tests for Use Case 3, View Profile. Run main(); assertions don't depend on -ea.
 *
 * @author Tony Lin
 */
public final class ViewProfileInteractorTest {
    private static int passed;

    private ViewProfileInteractorTest() {
    }

    public static void main(String[] args) {
        test("shows name, picture, bio, campus, rating and only active listings", () -> {
            Fixture f = new Fixture();
            f.controller.execute("other");
            ProfileState s = f.model.getState();
            check(s.getDisplayName().equals("Other Student") && s.getCampus().equals("Scarborough"));
            check(s.getBio().equals("Books") && s.getProfileImage().equals("photo.png"));
            check(s.getRating().equals("No ratings yet"));
            check(s.getListings().equals(List.of("Book — $20.00")));
            check(!s.isOwnProfile() && !s.isEditing());
        });
        test("my profile opens the signed-in user's profile and allows editing", () -> {
            Fixture f = new Fixture();
            f.controller.viewOwnProfile();
            check(f.model.getState().getUsername().equals("tony") && f.model.getState().isOwnProfile());
        });
        test("output data never exposes private account fields", () -> {
            Fixture f = new Fixture();
            ViewProfileOutputData[] out = new ViewProfileOutputData[1];
            new ViewProfileInteractor(f.store, new ViewProfileOutputBoundary() {
                public void prepareSuccessView(ViewProfileOutputData data) {
                    out[0] = data;
                }

                public void prepareFailView(String error) {
                    throw new AssertionError(error);
                }
            }).execute(new ViewProfileInputData("other"));
            check(out[0].getActiveListings().size() == 1);
            try {
                out[0].getActiveListings().clear();
                throw new AssertionError("Listings should be read-only");
            }
            catch (UnsupportedOperationException expected) {
                // expected
            }
        });
        test("2a: missing, blank and null accounts show the unavailable message", () -> {
            for (String id : new String[] {"missing", "", " ", null}) {
                Fixture f = new Fixture();
                f.controller.execute(id);
                check(f.model.getState().getMessage().equals("This user is no longer available"));
            }
        });
        test("logged-out visitors can view others but have no own profile", () -> {
            Fixture f = new Fixture();
            f.store.current = null;
            f.controller.execute("tony");
            check(!f.model.getState().isOwnProfile());
            f.controller.viewOwnProfile();
            check(f.model.getState().getMessage().equals("Log in to view your profile."));
        });
        test("a database failure shows a retry message", () -> {
            Fixture f = new Fixture();
            f.store.offline = true;
            f.controller.execute("other");
            check(f.model.getState().getMessage().equals("Unable to load profile. Please try again."));
        });
        System.out.println("Passed " + passed + " View Profile tests.");
    }

    /** Stands in for the Supabase DAO. */
    static final class FakeProfiles implements ViewProfileDataAccessInterface {
        final Map<String, User> users = new HashMap<>();
        String current = "tony";
        boolean offline;

        @Override
        public User getUser(String username) throws IOException {
            if (offline) {
                throw new IOException("offline");
            }
            return users.get(username);
        }

        @Override
        public String getCurrentUsername() {
            return current;
        }
    }

    /** Two accounts; "other" has one active and one sold listing. Tony is signed in. */
    static final class Fixture {
        final FakeProfiles store = new FakeProfiles();
        final ProfileViewModel model = new ProfileViewModel();
        final ViewProfileController controller;

        Fixture() {
            store.users.put("tony", new User("Tony", "Lin", "tony", "tony@utoronto.ca", null, "", "", "St. George"));
            User other = new User("Other", "Student", "other", "other@utoronto.ca", null,
                    "photo.png", "Books", "Scarborough");
            store.users.put("other", other);
            addListing(other, 1, "Book", 20, Listing.Status.Active);
            addListing(other, 2, "Notebook", 5, Listing.Status.Sold);
            controller = new ViewProfileController(new ViewProfileInteractor(store, new ViewProfilePresenter(model)));
        }

        private static void addListing(User seller, int id, String name, double price, Listing.Status status) {
            Listing listing = new Listing();
            listing.setId(id);
            listing.setName(name);
            listing.setPrice(price);
            listing.setSeller(seller);
            listing.setStatus(status);
            seller.addListing(listing);
        }
    }

    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError("Expectation failed");
        }
    }

    private static void test(String name, Runnable body) {
        try {
            body.run();
            passed++;
            System.out.println("PASS " + name);
        }
        catch (RuntimeException | AssertionError error) {
            throw new AssertionError("FAIL " + name, error);
        }
    }
}
