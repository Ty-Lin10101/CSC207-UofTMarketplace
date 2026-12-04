package interface_adapter.searchListings;

import Entities.Listing;
import org.junit.jupiter.api.Test;
import use_case.searchListings.searchListingOutputData;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

final class SearchListingsPresenterTest {
    @Test
    void presentsInteractorResultsThroughTheViewModel() {
        Listing listing = new Listing();
        listing.setName("Physics textbook");
        searchListingsViewModel viewModel = new searchListingsViewModel();
        AtomicReference<searchListingsViewModel.SearchResults> presented = new AtomicReference<>();
        viewModel.addListener(event -> presented.set(
                (searchListingsViewModel.SearchResults) event.getNewValue()));
        searchListingsPresenter presenter = new searchListingsPresenter(viewModel);

        presenter.prepareSuccessView(new searchListingOutputData("physics", List.of(listing)));

        assertEquals("Physics textbook", presented.get().getListings().get(0).getName());
        assertSame(listing, presented.get().getListings().get(0));
    }
}
