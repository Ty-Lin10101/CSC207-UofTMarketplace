package interface_adapter.searchListings;

import org.junit.jupiter.api.Test;
import use_case.searchListings.searchListingInputData;
import use_case.searchListings.searchListingOutputData;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class SearchListingsControllerTest {
    @Test
    void translatesViewValuesIntoUseCaseInput() {
        AtomicReference<searchListingInputData> capturedInput = new AtomicReference<>();
        searchListingsController controller = new searchListingsController(input -> {
            capturedInput.set(input);
            return new searchListingOutputData(input.getUserInput(), new ArrayList<>());
        });

        controller.execute("physics", 10.0, 50.0, " Books ", "Good", "St. George");

        searchListingInputData input = capturedInput.get();
        assertEquals("physics", input.getUserInput());
        assertEquals(10.0, input.getFilters().getMinimumPrice());
        assertEquals(50.0, input.getFilters().getMaximumPrice());
        assertEquals("Books", input.getFilters().getCategory());
        assertEquals("Good", input.getFilters().getCondition());
        assertEquals("St. George", input.getFilters().getCampus());
    }
}
