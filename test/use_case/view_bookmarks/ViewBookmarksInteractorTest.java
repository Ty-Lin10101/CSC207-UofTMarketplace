package use_case.view_bookmarks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryMarketplaceDataAccessObject;
import entity.Listing;
import entity.ListingBuilder;
import entity.User;
import entity.UserBuilder;

class ViewBookmarksInteractorTest {
    private InMemoryMarketplaceDataAccessObject store;
    private User user;
    private Listing textbook;
    private Listing calculator;
    private Recorder presenter;
    private ViewBookmarksInteractor interactor;

    @BeforeEach
    void setUp() throws IOException {
        store = new InMemoryMarketplaceDataAccessObject();
        user = new UserBuilder().username("millie").build();
        store.save(user);
        textbook = new ListingBuilder().name("Textbook").price(30).categories(List.of("Books"))
                .condition("Good").campus("St. George").seller(user).build();
        calculator = new ListingBuilder().name("Calculator").price(20).seller(user).build();
        store.saveListing(textbook);
        store.saveListing(calculator);
        store.setCurrentUsername("millie");
        presenter = new Recorder();
        interactor = new ViewBookmarksInteractor(store, presenter);
    }

    @Test
    void noBookmarksGivesAnEmptyList() {
        interactor.execute();
        assertTrue(presenter.output.getBookmarks().isEmpty());
    }

    @Test
    void savedListingsAppearInOrderWithTheirDetails() {
        user.addBookmark(textbook);
        user.addBookmark(calculator);
        interactor.execute();
        final List<BookmarkedListingData> rows = presenter.output.getBookmarks();
        assertEquals(2, rows.size());
        assertEquals("Textbook", rows.get(0).getName());
        assertEquals("Books", rows.get(0).getCategory());
        assertEquals("Good", rows.get(0).getCondition());
        assertEquals("St. George", rows.get(0).getCampus());
        assertEquals("Calculator", rows.get(1).getName());
        assertEquals("", rows.get(1).getCategory());
    }

    @Test
    void bookmarksForDeletedListingsAreDropped() {
        final Listing deleted = new Listing();
        deleted.setId(44);
        user.addBookmark(textbook);
        user.addBookmark(deleted);
        interactor.execute();
        assertEquals(1, presenter.output.getBookmarks().size());
        assertFalse(user.hasBookmark(deleted));
    }

    @Test
    void signedOutUserSeesAnError() {
        store.setCurrentUsername(null);
        interactor.execute();
        assertEquals("Log in to view your bookmarks.", presenter.error);
    }

    /** Records what the interactor presented. */
    private static final class Recorder implements ViewBookmarksOutputBoundary {
        private ViewBookmarksOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(ViewBookmarksOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
