package interface_adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import interface_adapter.search_listings.SearchListingsController;
import use_case.search_listings.SearchListingsInputData;
import use_case.search_listings.SearchSortOrder;

class ControllerTest {
    @Test
    void searchControllerPassesEveryFieldAndMapsSortLabels() {
        final SearchListingsInputData[] received = new SearchListingsInputData[1];
        final SearchListingsController controller = new SearchListingsController(input -> received[0] = input);
        assertEquals(3, SearchListingsController.SORT_OPTIONS.length);

        controller.execute(new SearchListingsController.SearchQuery()
                .keywords("lamp")
                .priceRange("5", "50")
                .filters("Home & kitchen", "Good", "Scarborough")
                .sortOrder(SearchListingsController.SORT_OPTIONS[2]));
        assertEquals("lamp", received[0].getKeywords());
        assertEquals("5", received[0].getMinimumPrice());
        assertEquals("50", received[0].getMaximumPrice());
        assertEquals("Home & kitchen", received[0].getCategory());
        assertEquals("Good", received[0].getCondition());
        assertEquals("Scarborough", received[0].getCampus());
        assertEquals(SearchSortOrder.PRICE_HIGH_TO_LOW, received[0].getSortOrder());

        controller.execute(new SearchListingsController.SearchQuery().sortOrder("Not a real option"));
        assertEquals(SearchSortOrder.NEWEST, received[0].getSortOrder());
    }
}
