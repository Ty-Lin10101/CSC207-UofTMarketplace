package use_case.create_listing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryMarketplaceDataAccessObject;
import entity.Listing;
import entity.User;
import entity.UserBuilder;

class CreateListingInteractorTest {
    private InMemoryMarketplaceDataAccessObject store;
    private FakeUploads uploads;
    private Recorder presenter;
    private User seller;

    @BeforeEach
    void setUp() {
        store = new InMemoryMarketplaceDataAccessObject();
        seller = new UserBuilder().firstName("Owen").lastName("Zhang").username("owen").build();
        store.save(seller);
        store.setCurrentUsername("owen");
        uploads = new FakeUploads();
        presenter = new Recorder();
    }

    private void create(String price, List<String> photos) {
        new CreateListingInteractor(store, uploads, presenter).execute(new CreateListingInputData(
                " Desk lamp ", "Works well", price, "Home & kitchen", "Good", "St. George", photos));
    }

    @Test
    void validListingIsSavedForTheSeller() {
        create("12.50", List.of("a.png", "b.png"));
        assertNull(presenter.error);
        final CreateListingOutputData output = presenter.success;
        assertEquals("Desk lamp", output.getTitle());
        assertEquals(12.5, output.getPrice(), 0.001);
        assertEquals("Owen Zhang", output.getSellerName());
        assertEquals(List.of("stored-a.png", "stored-b.png"), output.getPhotos());
        final Listing saved = store.getListing(output.getListingId());
        assertEquals(seller, saved.getSeller());
        assertEquals(1, seller.getListings().size());
    }

    @Test
    void signedOutUsersCannotPublish() {
        store.setCurrentUsername(null);
        create("10", List.of());
        assertEquals("Log in to publish a listing.", presenter.error);
    }

    @Test
    void invalidPricesAreRejected() {
        for (String price : new String[] {"", "-5", "abc", "1.234", "1e5"}) {
            create(price, List.of());
            assertTrue(presenter.error != null && presenter.error.contains("price"), price);
        }
        assertTrue(store.findListingsByKeyword("").isEmpty());
    }

    @Test
    void tooManyPhotosAreRejected() {
        create("10", Collections.nCopies(11, "a.png"));
        assertEquals("Maximum 10 photos.", presenter.error);
    }

    @Test
    void uploadFailureIsReported() {
        uploads.failUpload = true;
        create("10", List.of("a.png"));
        assertTrue(presenter.error.startsWith("Couldn't upload photos"));
    }

    @Test
    void failedSaveDiscardsUploadedPhotos() {
        final CreateListingDataAccessInterface brokenStore = new CreateListingDataAccessInterface() {
            @Override
            public Optional<User> getCurrentUser() {
                return Optional.of(seller);
            }

            @Override
            public void saveListing(Listing listing) throws IOException {
                throw new IOException("disk full");
            }
        };
        new CreateListingInteractor(brokenStore, uploads, presenter).execute(new CreateListingInputData(
                "Desk", "Desc", "10", "Other", "Good", "St. George", List.of("a.png")));
        assertEquals("Couldn't save the listing. Please try again.", presenter.error);
        assertEquals(List.of("stored-a.png"), uploads.discarded);
    }

    /** Pretends to store photos. */
    private static final class FakeUploads implements ImageUploadGateway {
        private boolean failUpload;
        private final List<String> discarded = new ArrayList<>();

        @Override
        public List<String> uploadImages(List<String> imagePaths) throws IOException {
            if (failUpload) {
                throw new IOException("unreadable");
            }
            final List<String> stored = new ArrayList<>();
            for (String path : imagePaths) {
                stored.add("stored-" + path);
            }
            return stored;
        }

        @Override
        public void discardImages(List<String> imageLocations) {
            discarded.addAll(imageLocations);
        }
    }

    /** Records what the interactor presented. */
    private static final class Recorder implements CreateListingOutputBoundary {
        private CreateListingOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(CreateListingOutputData outputData) {
            success = outputData;
            error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
