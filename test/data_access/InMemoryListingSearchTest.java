package data_access;

import Entities.Listing;
import Entities.User;
import Entities.UserBuilder;
import org.junit.jupiter.api.Test;
import use_case.create_listing.CreateListingInputData;
import use_case.create_listing.CreateListingInteractor;
import use_case.create_listing.CreateListingOutputBoundary;
import use_case.create_listing.CreateListingOutputData;
import use_case.searchListings.searchListingInputData;
import use_case.searchListings.searchListingOutputData;
import use_case.searchListings.searchListingsInteractor;

import java.util.List;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class InMemoryListingSearchTest {
    @Test
    void createdListingIsImmediatelyAvailableToSearch() {
        User seller = new UserBuilder().username("demo-seller").campus("St. George").build();
        InMemoryMarketplaceDataAccessObject dataAccess = new InMemoryMarketplaceDataAccessObject(seller);
        AtomicReference<CreateListingOutputData> created = new AtomicReference<>();

        CreateListingInteractor createInteractor = new CreateListingInteractor(
                dataAccess,
                new LocalImageUploadGateway(Path.of(System.getProperty("java.io.tmpdir"), "marketplace-test-unused")),
                new CreateListingOutputBoundary() {
                    @Override
                    public void prepareSuccessView(CreateListingOutputData outputData) {
                        created.set(outputData);
                    }

                    @Override
                    public void prepareFailView(String errorMessage) {
                        throw new AssertionError(errorMessage);
                    }
                });
        createInteractor.execute(new CreateListingInputData(
                "Physics Textbook", "Introductory physics course book", "25.50",
                "Books", "Good", List.of()));

        assertEquals(1, created.get().getListingId());
        AtomicReference<searchListingOutputData> results = new AtomicReference<>();
        searchListingsInteractor searchInteractor = new searchListingsInteractor(
                dataAccess, results::set);
        searchInteractor.execute(new searchListingInputData("physics"));

        assertEquals(1, results.get().getListings().size());
        assertEquals("Physics Textbook", results.get().getListings().get(0).getName());
        assertEquals(25.5, results.get().getListings().get(0).getPrice());
    }
}
