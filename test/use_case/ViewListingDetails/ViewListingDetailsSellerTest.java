package use_case.ViewListingDetails;

import Entities.Listing;
import Entities.ListingBuilder;
import Entities.User;
import interface_adapter.ViewListingDetails.ViewListingDetailsPresenter;
import interface_adapter.ViewListingDetails.ViewListingDetailsViewModel;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ViewListingDetailsSellerTest {
    @Test void passesSellerUsernameToViewModelAndClearsItOnFailure() {
        User seller = new User();
        seller.setUsername("seller-account");
        seller.setFirstName("Sam");
        seller.setLastName("Lee");
        Listing listing = new ListingBuilder().id(7).seller(seller).build();
        ViewListingDetailsViewModel model = new ViewListingDetailsViewModel();
        ViewListingDetailsInteractor interactor = new ViewListingDetailsInteractor(
                new ViewListingDetailsPresenter(model), id -> id == 7 ? listing : null);

        interactor.execute(new ViewListingDetailsInputData(7));
        assertEquals("seller-account", model.getSellerUsername());
        assertEquals("Sam Lee", model.getSellerName());
        assertNull(model.getErrorMessage());

        interactor.execute(new ViewListingDetailsInputData(8));
        assertEquals("", model.getSellerUsername());
        assertNotNull(model.getErrorMessage());
    }
}
