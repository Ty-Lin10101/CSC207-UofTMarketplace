package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.InMemoryMarketplaceDataAccessObject;
import data_access.deleteListing.InMemoryDeleteListingDataAccessObject;
import Entities.Listing;
import Entities.User;
import interface_adapter.deleteListing.DeleteListingController;
import interface_adapter.deleteListing.DeleteListingPresenter;
import interface_adapter.deleteListing.DeleteListingViewModel;

import java.io.IOException;
import javax.swing.JButton;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import use_case.deleteListing.DeleteListingInteractor;

class DeleteListingViewTest {
    @Test
    void cancelingConfirmationDoesNotDeleteTheListing() throws Exception {
        Fixture fixture = new Fixture();
        SwingUtilities.invokeAndWait(() -> {
            deleteListingView view = fixture.view(() -> false, () -> {
                throw new AssertionError("Cancellation must not navigate away.");
            });
            button(view).doClick(0);
            assertEquals(fixture.listing, fixture.store.getListingByID(fixture.listing.getId()));
        });
    }

    @Test
    void confirmingDeletionDeletesAndReturnsToMarketplace() throws Exception {
        Fixture fixture = new Fixture();
        boolean[] returnedHome = {false};
        SwingUtilities.invokeAndWait(() -> {
            deleteListingView view = fixture.view(() -> true, () -> returnedHome[0] = true);
            button(view).doClick(0);
            assertTrue(returnedHome[0]);
            assertTrue(fixture.store.findListingsByKeyword("desk").isEmpty());
        });
    }

    private static JButton button(deleteListingView view) {
        for (java.awt.Component component : view.getComponents()) {
            if (component instanceof JButton) {
                return (JButton) component;
            }
        }
        throw new AssertionError("Delete listing button is missing.");
    }

    private static final class Fixture {
        private final User seller = new User("Test", "Seller", "seller", "seller@utoronto.ca",
                "Password123!", "", "", "St. George");
        private final InMemoryMarketplaceDataAccessObject store = new InMemoryMarketplaceDataAccessObject(seller);
        private final Listing listing = new Listing();
        private Fixture() throws IOException {
            listing.setName("Oak desk");
            listing.setSeller(seller);
            store.saveListing(listing);
        }

        private deleteListingView view(java.util.function.BooleanSupplier confirm, Runnable onDeleted) {
            DeleteListingViewModel model = new DeleteListingViewModel();
            DeleteListingController controller = new DeleteListingController(new DeleteListingInteractor(
                    new InMemoryDeleteListingDataAccessObject(store),
                    store::getCurrentUsername, new DeleteListingPresenter(model)));
            return new deleteListingView(listing.getId(), controller, model, onDeleted, confirm);
        }
    }
}
