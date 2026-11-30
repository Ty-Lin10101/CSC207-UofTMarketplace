package use_case.create_listing;

import java.io.IOException;
import java.util.Optional;

import entity.Listing;
import entity.User;

public interface CreateListingDataAccessInterface {
    Optional<User> getCurrentUser();

    /**
     * Assigns an ID and saves the listing with its seller as one operation.
     * A failed save leaves both the listing store and the seller unchanged.
     */
    void saveListing(Listing listing) throws IOException;
}
