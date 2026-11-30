package use_case;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import data_access.InMemoryMarketplaceDataAccessObject;
import data_access.MarketplaceAccounts;
import data_access.MarketplaceProfileRepository;
import entity.Listing;
import entity.User;
import entity.UserBuilder;
import org.junit.jupiter.api.Test;
import profile.entity.ProfileDetails;
import profile.use_case.ProfileStorageException;
import use_case.bookmark_listing.BookmarkListingDataAccessInterface;
import use_case.bookmark_listing.BookmarkListingInputData;
import use_case.bookmark_listing.BookmarkListingInteractor;
import use_case.bookmark_listing.BookmarkListingOutputBoundary;
import use_case.bookmark_listing.BookmarkListingOutputData;
import use_case.create_listing.CreateListingDataAccessInterface;
import use_case.create_listing.CreateListingInputData;
import use_case.create_listing.CreateListingInteractor;
import use_case.create_listing.CreateListingOutputBoundary;
import use_case.create_listing.CreateListingOutputData;
import use_case.create_listing.ImageUploadGateway;
import use_case.login.LoginInputData;
import use_case.login.LoginInteractor;
import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;
import use_case.logout.LogoutDataAccessInterface;
import use_case.logout.LogoutInteractor;
import use_case.search_listings.SearchListingsInputData;
import use_case.search_listings.SearchListingsInteractor;
import use_case.search_listings.SearchListingsOutputBoundary;
import use_case.search_listings.SearchListingsOutputData;
import use_case.signup.SignupInputData;
import use_case.signup.SignupInteractor;
import use_case.signup.SignupOutputBoundary;
import use_case.signup.SignupOutputData;
import use_case.signup.SignupUserDataAccessInterface;
import use_case.view_bookmarks.ViewBookmarksInteractor;
import use_case.view_bookmarks.ViewBookmarksOutputBoundary;
import use_case.view_bookmarks.ViewBookmarksOutputData;
import use_case.view_listing_details.ViewListingDetailsDataAccessInterface;
import use_case.view_listing_details.ViewListingDetailsInputData;
import use_case.view_listing_details.ViewListingDetailsInteractor;
import use_case.view_listing_details.ViewListingDetailsOutputBoundary;
import use_case.view_listing_details.ViewListingDetailsOutputData;

/** Every use case shows a message, rather than crashing, when storage can't be reached. */
class StorageFailureTest {
    private static final String MESSAGE = DataAccessException.USER_MESSAGE;

    private static DataAccessException down() {
        return new DataAccessException("offline", new IOException("No route to host"));
    }

    /** A store whose every call fails, like Supabase with no internet. */
    private static final class Offline implements BookmarkListingDataAccessInterface, CreateListingDataAccessInterface,
            ViewListingDetailsDataAccessInterface, LogoutDataAccessInterface, MarketplaceAccounts {
        @Override
        public String getCurrentUsername() {
            return "demo";
        }

        @Override
        public void setCurrentUsername(String username) {
            throw down();
        }

        @Override
        public User getUser(String username) {
            throw down();
        }

        @Override
        public void saveUser(User user) {
            throw down();
        }

        @Override
        public Listing getListing(int listingId) {
            throw down();
        }

        @Override
        public Listing getListingById(int listingId) {
            throw down();
        }

        @Override
        public boolean isBookmarkedByCurrentUser(int listingId) {
            throw down();
        }

        @Override
        public Optional<User> getCurrentUser() {
            throw down();
        }

        @Override
        public void saveListing(Listing listing) {
            throw down();
        }
    }

    private static final class Messages implements LoginOutputBoundary, SignupOutputBoundary,
            SearchListingsOutputBoundary, ViewListingDetailsOutputBoundary, BookmarkListingOutputBoundary,
            ViewBookmarksOutputBoundary, CreateListingOutputBoundary {
        private String error;

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }

        @Override
        public void prepareSuccessView(LoginOutputData outputData) {
            error = null;
        }

        @Override
        public void prepareSuccessView(SignupOutputData outputData) {
            error = null;
        }

        @Override
        public void prepareSuccessView(SearchListingsOutputData outputData) {
            error = null;
        }

        @Override
        public void prepareSuccessView(ViewListingDetailsOutputData outputData) {
            error = null;
        }

        @Override
        public void prepareSuccessView(BookmarkListingOutputData outputData) {
            error = null;
        }

        @Override
        public void prepareSuccessView(ViewBookmarksOutputData outputData) {
            error = null;
        }

        @Override
        public void prepareSuccessView(CreateListingOutputData outputData) {
            error = null;
        }
    }

    @Test
    void readingAndSavingUseCasesShowTheConnectionMessage() {
        final Offline offline = new Offline();
        final Messages messages = new Messages();

        new SearchListingsInteractor(keyword -> {
            throw down();
        }, messages).execute(new SearchListingsInputData("lamp", "", "", "", "", "", null));
        assertEquals(MESSAGE, messages.error);

        messages.error = null;
        new ViewListingDetailsInteractor(offline, messages).execute(new ViewListingDetailsInputData(1));
        assertEquals(MESSAGE, messages.error);

        messages.error = null;
        new BookmarkListingInteractor(offline, messages).execute(new BookmarkListingInputData(1));
        assertEquals(MESSAGE, messages.error);

        messages.error = null;
        new ViewBookmarksInteractor(offline, messages).execute();
        assertEquals(MESSAGE, messages.error);

        messages.error = null;
        new CreateListingInteractor(offline, new ImageUploadGateway() {
            @Override
            public List<String> uploadImages(List<String> imagePaths) {
                return List.of();
            }

            @Override
            public void discardImages(List<String> imageLocations) {
                // Nothing to discard.
            }
        }, messages).execute(new CreateListingInputData("Lamp", "", "10", "Other", "Good", "St. George", List.of()));
        assertEquals(MESSAGE, messages.error);
    }

    @Test
    void loginAndSignupShowTheConnectionMessage() {
        final Messages messages = new Messages();
        new LoginInteractor((email, password) -> {
            throw down();
        }, messages).execute(new LoginInputData("demo@mail.utoronto.ca", "Password1!"));
        assertEquals(MESSAGE, messages.error);

        final SignupUserDataAccessInterface checksFail = new SignupUserDataAccessInterface() {
            @Override
            public boolean existsByUsername(String username) {
                throw down();
            }

            @Override
            public boolean existsByEmail(String email) {
                return false;
            }

            @Override
            public void createAccount(User user, String password) {
                throw down();
            }
        };
        final SignupInputData input = new SignupInputData("Tyler", "Lin", "tyler", "t@mail.utoronto.ca",
                "Secret1!", "Secret1!", "St. George");
        messages.error = null;
        new SignupInteractor(checksFail, messages).execute(input);
        assertEquals(MESSAGE, messages.error);

        final SignupUserDataAccessInterface saveFails = new SignupUserDataAccessInterface() {
            @Override
            public boolean existsByUsername(String username) {
                return false;
            }

            @Override
            public boolean existsByEmail(String email) {
                return false;
            }

            @Override
            public void createAccount(User user, String password) {
                throw down();
            }
        };
        messages.error = null;
        new SignupInteractor(saveFails, messages).execute(input);
        assertEquals(MESSAGE, messages.error);

        final SignupUserDataAccessInterface rejects = new SignupUserDataAccessInterface() {
            @Override
            public boolean existsByUsername(String username) {
                return false;
            }

            @Override
            public boolean existsByEmail(String email) {
                return false;
            }

            @Override
            public void createAccount(User user, String password) {
                throw new IllegalArgumentException("Username is already taken.");
            }
        };
        new SignupInteractor(rejects, messages).execute(input);
        assertEquals("Username is already taken.", messages.error);
    }

    @Test
    void logoutStillSignsOutLocally() {
        final String[] shown = new String[1];
        new LogoutInteractor(new Offline(), username -> shown[0] = username).execute();
        assertEquals("demo", shown[0]);
    }

    @Test
    void profileStorageFailuresBecomeProfileErrors() {
        final MarketplaceProfileRepository profiles = new MarketplaceProfileRepository(new Offline());
        assertThrows(ProfileStorageException.class, () -> profiles.findById("demo"));
        assertThrows(ProfileStorageException.class,
                () -> profiles.updateDetails("demo", new ProfileDetails("Demo", "", "", "St. George")));
    }

    @Test
    void inMemoryAccountsRejectDuplicatesAndCheckPasswords() {
        final InMemoryMarketplaceDataAccessObject store = new InMemoryMarketplaceDataAccessObject();
        store.createAccount(new UserBuilder().username("tyler").email("t@mail.utoronto.ca").build(), "Secret1!");
        assertEquals("tyler", store.getCurrentUsername());
        assertThrows(IllegalArgumentException.class, () -> store.createAccount(
                new UserBuilder().username("TYLER").email("x@mail.utoronto.ca").build(), "Secret1!"));
        assertThrows(IllegalArgumentException.class, () -> store.createAccount(
                new UserBuilder().username("other").email("T@mail.utoronto.ca").build(), "Secret1!"));
        store.setCurrentUsername(null);
        assertNull(store.logIn("t@mail.utoronto.ca", "wrong"));
        assertNull(store.getCurrentUsername());
        assertTrue(store.logIn("t@mail.utoronto.ca", "Secret1!") != null);
        assertFalse(store.getUser("tyler").getPasswordHash().contains("Secret1!"));
    }
}
