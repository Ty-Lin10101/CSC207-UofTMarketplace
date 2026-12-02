package interface_adapter.listing_drafts;

import java.util.UUID;
import use_case.create_listing.CreateListingDataAccessInterface;
import use_case.create_listing.ImageUploadGateway;
import use_case.create_listing.CreateListingInputData;
import use_case.listing_drafts.ListingDraft;
import use_case.listing_drafts.ListingDraftInputBoundary;

/** Entry points for the Sell feature; publishing continues to use UC5's validation. */
public final class ListingDraftController {
    private final ListingDraftInputBoundary drafts;

    public ListingDraftController(ListingDraftInputBoundary drafts) {
        this.drafts = drafts;
    }

    public void list() {
        drafts.list();
    }

    public UUID save(UUID id, CreateListingInputData form) {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (drafts.save(new ListingDraft(id, form))) {
            return id;
        }
        return null;
    }

    public void publish(UUID id, CreateListingDataAccessInterface listings, ImageUploadGateway images) {
        drafts.publish(id, listings, images);
    }

    public void published(String owner, UUID id) {
        drafts.removePublished(owner, id);
    }
}
