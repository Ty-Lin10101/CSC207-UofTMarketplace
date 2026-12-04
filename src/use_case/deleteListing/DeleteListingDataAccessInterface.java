package use_case.deleteListing;

import java.io.IOException;

public interface DeleteListingDataAccessInterface {
    boolean deleteListing(int listingId) throws IOException;
}
