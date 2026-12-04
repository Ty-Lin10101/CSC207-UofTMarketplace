package interface_adapter.searchListings;

import Entities.Listing;
import org.junit.jupiter.api.Test;
import use_case.searchListings.searchListingOutputData;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class SearchListingsPresenterTest {
    @Test
    void mapsInteractorResultsToPresentationData() {
        Listing listing = new Listing();
        listing.setId(42);
        listing.setName("Physics textbook");
        listing.setDescription("Lightly used edition");
        listing.setPrice(25.5);
        listing.setCategories(List.of("Books"));
        listing.setCondition("Good");
        listing.setCampus("St. George");
        listing.setMainImage("https://example.invalid/textbook.jpg");
        listing.setTimePosted(LocalDateTime.of(2026, 1, 2, 3, 4));
        searchListingsViewModel viewModel = new searchListingsViewModel();
        AtomicReference<searchListingsViewModel.SearchResults> presented = new AtomicReference<>();
        viewModel.addListener(event -> presented.set(
                (searchListingsViewModel.SearchResults) event.getNewValue()));
        searchListingsPresenter presenter = new searchListingsPresenter(viewModel);

        presenter.prepareSuccessView(new searchListingOutputData("physics", List.of(listing)));

        searchListingsViewModel.SearchResult result = presented.get().getListings().get(0);
        assertEquals(42, result.getId());
        assertEquals("Physics textbook", result.getName());
        assertEquals("Lightly used edition", result.getDescription());
        assertEquals(25.5, result.getPrice());
        assertEquals(List.of("Books"), result.getCategories());
        assertEquals("Good", result.getCondition());
        assertEquals("St. George", result.getCampus());
        assertEquals("https://example.invalid/textbook.jpg", result.getMainImage());
        assertEquals(LocalDateTime.of(2026, 1, 2, 3, 4), result.getTimePosted());
    }
}
