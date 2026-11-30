package use_case.search_listings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryMarketplaceDataAccessObject;
import entity.Listing;
import entity.ListingBuilder;
import entity.User;
import entity.UserBuilder;

class SearchListingsInteractorTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 29, 12, 0);

    private InMemoryMarketplaceDataAccessObject store;
    private Recorder presenter;
    private SearchListingsInteractor interactor;

    @BeforeEach
    void setUp() throws IOException {
        store = new InMemoryMarketplaceDataAccessObject();
        final User seller = new UserBuilder().username("houssam").build();
        store.save(seller);
        add(seller, "Red office chair", "Comfy", 40, "Furniture", "Good", "St. George", 3, Listing.Status.Active);
        add(seller, "Red kettle", "Boils water", 15, "Home & kitchen", "Like new", "Scarborough", 2,
                Listing.Status.Active);
        add(seller, "Blue desk chair", "Sturdy", 25, "Furniture", "Fair", "St. George", 1, Listing.Status.Active);
        add(seller, "Red armchair", "Already sold", 30, "Furniture", "Good", "St. George", 0, Listing.Status.Sold);
        presenter = new Recorder();
        interactor = new SearchListingsInteractor(store, presenter);
    }

    private void add(User seller, String title, String description, double price, String category,
                     String condition, String campus, int daysAgo, Listing.Status status) throws IOException {
        store.saveListing(new ListingBuilder().name(title).description(description).price(price)
                .categories(List.of(category)).condition(condition).campus(campus).seller(seller).status(status)
                .timePosted(NOW.minusDays(daysAgo)).build());
    }

    private List<String> search(String keywords, String min, String max, String category, SearchSortOrder sort) {
        interactor.execute(new SearchListingsInputData(keywords, min, max, category, null, null, sort));
        final List<String> titles = new ArrayList<>();
        if (presenter.output != null) {
            for (ListingSummaryData listing : presenter.output.getListings()) {
                titles.add(listing.getTitle());
            }
        }
        return titles;
    }

    @Test
    void blankSearchShowsActiveListingsNewestFirst() {
        assertEquals(List.of("Blue desk chair", "Red kettle", "Red office chair"),
                search("  ", null, null, null, null));
        assertEquals("", presenter.output.getKeywords());
    }

    @Test
    void everyKeywordMustMatch() {
        assertEquals(List.of("Red office chair"), search("red  CHAIR", "", "", "", SearchSortOrder.NEWEST));
        assertEquals("red CHAIR", presenter.output.getKeywords());
        assertTrue(search("red unicorn", "", "", "", SearchSortOrder.NEWEST).isEmpty());
    }

    @Test
    void keywordsAlsoMatchDescriptionAndCategory() {
        assertEquals(List.of("Red kettle"), search("water", "", "", "", null));
        assertEquals(List.of("Blue desk chair", "Red office chair"), search("furniture", "", "", "", null));
    }

    @Test
    void resultsCanBeSortedByPrice() {
        assertEquals(List.of("Red kettle", "Blue desk chair", "Red office chair"),
                search("", "", "", "", SearchSortOrder.PRICE_LOW_TO_HIGH));
        assertEquals(List.of("Red office chair", "Blue desk chair", "Red kettle"),
                search("", "", "", "", SearchSortOrder.PRICE_HIGH_TO_LOW));
    }

    @Test
    void priceAndCategoryFiltersApply() {
        assertEquals(List.of("Blue desk chair", "Red kettle"), search("", "$10", "30", "", null));
        assertEquals(List.of("Blue desk chair", "Red office chair"), search("", "", "", " furniture ", null));
    }

    @Test
    void conditionAndCampusFiltersApply() {
        interactor.execute(new SearchListingsInputData("", "", "", "", "good", "st. george", null));
        assertEquals(1, presenter.output.getListings().size());
        assertEquals("Red office chair", presenter.output.getListings().get(0).getTitle());
    }

    @Test
    void invalidPriceFiltersShowAnError() {
        search("", "cheap", "", "", null);
        assertTrue(presenter.error.contains("must be a number"));
        search("", "-1", "", "", null);
        assertTrue(presenter.error.contains("negative"));
        search("", "50", "10", "", null);
        assertTrue(presenter.error.contains("more than the maximum"));
    }

    @Test
    void summaryCarriesTheCardFields() {
        search("kettle", "", "", "", null);
        assertNull(presenter.error);
        final ListingSummaryData kettle = presenter.output.getListings().get(0);
        assertEquals(15, kettle.getPrice(), 0.001);
        assertEquals("Home & kitchen", kettle.getCategory());
        assertEquals("Like new", kettle.getCondition());
        assertEquals("Scarborough", kettle.getCampus());
        assertNull(kettle.getMainImage());
        assertEquals(NOW.minusDays(2), kettle.getTimePosted());
    }

    /** Records what the interactor presented. */
    private static final class Recorder implements SearchListingsOutputBoundary {
        private SearchListingsOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(SearchListingsOutputData outputData) {
            output = outputData;
            error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            output = null;
            error = errorMessage;
        }
    }
}
