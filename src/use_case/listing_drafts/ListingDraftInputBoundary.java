package use_case.listing_drafts;

import java.util.UUID;
import use_case.create_listing.CreateListingDataAccessInterface;
import use_case.create_listing.ImageUploadGateway;

public interface ListingDraftInputBoundary {
    void list();
    boolean save(ListingDraft draft);
    String getCurrentUsername();
    void publish(UUID id, CreateListingDataAccessInterface listings, ImageUploadGateway images);
    void removePublished(String owner, UUID id);
}
