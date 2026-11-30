package use_case.view_listing_details;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import entity.Listing;
import entity.ListingBuilder;
import entity.Review;
import entity.User;
import entity.UserBuilder;

class ViewListingDetailsInteractorTest {
    private static final class Store implements ViewListingDetailsDataAccessInterface {
        private Listing listing;
        private boolean bookmarked;

        @Override
        public Listing getListingById(int listingId) {
            if (listing != null && listing.getId() == listingId) {
                return listing;
            }
            return null;
        }

        @Override
        public boolean isBookmarkedByCurrentUser(int listingId) {
            return bookmarked;
        }
    }

    /** Records what the interactor presented. */
    private static final class Recorder implements ViewListingDetailsOutputBoundary {
        private ViewListingDetailsOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(ViewListingDetailsOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }

    @Test
    void showsListingWithSellerAndMainPhotoFirst() {
        final User seller = new UserBuilder().firstName("Jeffrey").lastName("Chan").username("jeff").build();
        seller.addReview(new Review("1", new User(), seller, 3, 4f, "", true, LocalDateTime.now()));
        final Store store = new Store();
        store.listing = new ListingBuilder().id(3).name("Bike").description("Fast").price(100)
                .categories(List.of("Bikes & gear")).condition("Good").campus("Mississauga").seller(seller)
                .imageGallery(List.of("a.png", "b.png")).mainImage("b.png").build();
        store.bookmarked = true;
        final Recorder presenter = new Recorder();
        new ViewListingDetailsInteractor(store, presenter).execute(new ViewListingDetailsInputData(3));

        final ViewListingDetailsOutputData output = presenter.output;
        assertEquals("Bike", output.getTitle());
        assertEquals("Active", output.getStatus());
        assertEquals("Jeffrey Chan", output.getSellerName());
        assertEquals("jeff", output.getSellerUsername());
        assertEquals(4f, output.getSellerRating(), 0.001f);
        assertEquals(1, output.getSellerReviewCount());
        assertEquals(List.of("b.png", "a.png"), output.getImageGallery());
        assertTrue(output.isBookmarked());
    }

    @Test
    void listingWithoutSellerDoesNotCrash() {
        final Store store = new Store();
        store.listing = new ListingBuilder().id(4).name("Mystery box").build();
        final Recorder presenter = new Recorder();
        new ViewListingDetailsInteractor(store, presenter).execute(new ViewListingDetailsInputData(4));
        assertEquals("Unknown seller", presenter.output.getSellerName());
        assertNull(presenter.output.getSellerUsername());
        assertFalse(presenter.output.isBookmarked());
    }

    @Test
    void missingListingShowsAnError() {
        final Recorder presenter = new Recorder();
        new ViewListingDetailsInteractor(new Store(), presenter).execute(new ViewListingDetailsInputData(99));
        assertEquals("This listing is no longer available.", presenter.error);
        assertNull(presenter.output);
    }
}
