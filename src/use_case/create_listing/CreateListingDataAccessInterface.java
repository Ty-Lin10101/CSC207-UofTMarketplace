package use_case.create_listing;

import Entities.Listing;
import Entities.User;

import java.io.IOException;
import java.util.Optional;

public interface CreateListingDataAccessInterface {
    Optional<User> getCurrentUser();

    /**
     * Assigns an ID and records the listing on its seller after saving the listing and photo references.
     * A confirmed failure leaves both the listing store and the seller unchanged.
     */
    void saveListing(Listing listing) throws IOException;

    /** The save may have completed. Its uploaded photos may already belong to a listing. */
    final class UnconfirmedSaveException extends IOException {
        public UnconfirmedSaveException(Throwable cause) {
            super("Couldn't confirm whether the listing was saved.", cause);
        }
    }
}
