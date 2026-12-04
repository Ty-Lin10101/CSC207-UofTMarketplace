package use_case.view_profile;

import Entities.Listing;
import Entities.Review;
import Entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for Use Case 3, View Profile.
 *
 * @author Tony Lin
 */
final class ViewProfileInteractorTest {
    private FakeProfiles profiles;
    private RecordingPresenter presenter;
    private ViewProfileInteractor interactor;

    @BeforeEach
    void setUp() {
        profiles = new FakeProfiles();
        User tony = new User("Tony", "Lin", "tony", "tony@utoronto.ca", null, "", "", "St. George");
        User other = new User("Other", "Student", "other", "other@utoronto.ca", null, "photo.png", "Books",
                "Scarborough");
        addListing(other, 1, "Book", 20, Listing.Status.Active);
        addListing(other, 2, "Notebook", 5, Listing.Status.Sold);
        addListing(other, 3, "Lamp", 8, Listing.Status.Pending);
        other.setReviews(List.of(review(other, 5), review(other, 4)));
        profiles.users.put("tony", tony);
        profiles.users.put("other", other);
        presenter = new RecordingPresenter();
        interactor = new ViewProfileInteractor(profiles, presenter);
    }

    @Test
    void showsNamePictureBioCampusAndRating() {
        interactor.execute(new ViewProfileInputData("other"));

        ViewProfileOutputData output = presenter.output;
        assertEquals("other", output.getUsername());
        assertEquals("Other Student", output.getDisplayName());
        assertEquals("photo.png", output.getProfileImage());
        assertEquals("Books", output.getBio());
        assertEquals("Scarborough", output.getCampus());
        assertEquals(4.5, output.getRating(), 0.001);
        assertNull(presenter.error);
    }

    @Test
    void showsOnlyActiveListings() {
        interactor.execute(new ViewProfileInputData("other"));

        List<ViewProfileOutputData.ListingSummary> listings = presenter.output.getActiveListings();
        assertEquals(1, listings.size());
        assertEquals("Book", listings.get(0).getTitle());
        assertEquals(20, listings.get(0).getPrice(), 0.001);
        assertEquals(1, listings.get(0).getId());
    }

    @Test
    void someoneElsesProfileIsNotEditable() {
        interactor.execute(new ViewProfileInputData("other"));
        assertFalse(presenter.output.isOwnProfile());
    }

    @Test
    void myProfileOpensTheSignedInUsersOwnProfile() {
        interactor.viewOwnProfile();
        assertEquals("tony", presenter.output.getUsername());
        assertTrue(presenter.output.isOwnProfile());
    }

    @Test
    void missingAccountShowsUnavailableMessage() {
        interactor.execute(new ViewProfileInputData("ghost"));
        assertEquals("This user is no longer available", presenter.error);
        assertNull(presenter.output);
    }

    @Test
    void blankOrNullUsernameShowsUnavailableMessage() {
        for (String username : new String[] {"", "  ", null}) {
            presenter.error = null;
            interactor.execute(new ViewProfileInputData(username));
            assertEquals(ViewProfileInteractor.USER_UNAVAILABLE, presenter.error);
        }
    }

    @Test
    void nullRequestShowsUnavailableMessage() {
        interactor.execute(null);
        assertEquals(ViewProfileInteractor.USER_UNAVAILABLE, presenter.error);
    }

    @Test
    void loggedOutVisitorCanViewOthersButHasNoOwnProfile() {
        profiles.current = null;
        interactor.execute(new ViewProfileInputData("tony"));
        assertFalse(presenter.output.isOwnProfile());

        interactor.viewOwnProfile();
        assertEquals("Log in to view your profile.", presenter.error);
    }

    @Test
    void databaseFailureShowsRetryMessage() {
        profiles.offline = true;
        interactor.execute(new ViewProfileInputData("other"));
        assertEquals(ViewProfileInteractor.LOAD_FAILED, presenter.error);
    }

    @Test
    void displayNameJoinsFirstAndLastName() {
        assertEquals("Ada", ViewProfileInteractor.displayName(
                new User("Ada", null, "ada", "ada@utoronto.ca", null, "", "", "")));
        assertEquals("Ada Lovelace", ViewProfileInteractor.displayName(
                new User("Ada", "Lovelace", "ada", "ada@utoronto.ca", null, "", "", "")));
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

    private static Review review(User seller, float stars) {
        return new Review("r" + stars, null, seller, 0, stars, "", false, null);
    }

    /** Stands in for the Supabase DAO. */
    private static final class FakeProfiles implements ViewProfileDataAccessInterface {
        private final Map<String, User> users = new HashMap<>();
        private String current = "tony";
        private boolean offline;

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

    /** Remembers what the interactor presented. */
    private static final class RecordingPresenter implements ViewProfileOutputBoundary {
        private ViewProfileOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(ViewProfileOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
