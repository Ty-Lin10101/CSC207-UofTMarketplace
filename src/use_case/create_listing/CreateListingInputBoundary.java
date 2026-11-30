package use_case.create_listing;

import entity.ListingImages;

public interface CreateListingInputBoundary {
    /** The most photos one listing can have. */
    int MAX_PHOTOS = ListingImages.MAX_PHOTOS;

    /**
     * Validates and publishes a new listing for the signed-in seller.
     *
     * @param inputData what the seller entered
     */
    void execute(CreateListingInputData inputData);
}
