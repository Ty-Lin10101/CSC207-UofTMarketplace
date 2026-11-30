package use_case.bookmark_listing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryMarketplaceDataAccessObject;
import entity.Listing;
import entity.ListingBuilder;
import entity.User;
import entity.UserBuilder;

class BookmarkListingInteractorTest {
    private InMemoryMarketplaceDataAccessObject store;
    private User buyer;
    private Listing textbook;
    private Recorder presenter;
    private BookmarkListingInteractor interactor;

    @BeforeEach
    void setUp() throws IOException {
        store = new InMemoryMarketplaceDataAccessObject();
        buyer = new UserBuilder().username("millie").build();
        store.save(buyer);
        textbook = new ListingBuilder().name("Textbook").seller(buyer).build();
        store.saveListing(textbook);
        store.setCurrentUsername("millie");
        presenter = new Recorder();
        interactor = new BookmarkListingInteractor(store, presenter);
    }

    @Test
    void firstClickSavesAndSecondClickRemoves() {
        interactor.execute(new BookmarkListingInputData(textbook.getId()));
        assertTrue(presenter.output.isBookmarked());
        assertTrue(buyer.hasBookmark(textbook));
        assertTrue(store.isBookmarkedByCurrentUser(textbook.getId()));

        interactor.execute(new BookmarkListingInputData(textbook.getId()));
        assertFalse(presenter.output.isBookmarked());
        assertTrue(buyer.getBookmarks().isEmpty());
    }

    @Test
    void signedOutUserCannotBookmark() {
        store.setCurrentUsername(null);
        interactor.execute(new BookmarkListingInputData(textbook.getId()));
        assertEquals("Log in to bookmark a listing.", presenter.error);
    }

    @Test
    void missingListingCannotBeBookmarked() {
        interactor.execute(new BookmarkListingInputData(404));
        assertEquals("This listing is no longer available.", presenter.error);
        assertTrue(buyer.getBookmarks().isEmpty());
    }

    /** Records what the interactor presented. */
    private static final class Recorder implements BookmarkListingOutputBoundary {
        private BookmarkListingOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(BookmarkListingOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
