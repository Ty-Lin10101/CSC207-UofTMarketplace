package use_case.listing_drafts;

import java.util.UUID;

import use_case.create_listing.CreateListingInputData;

/** One seller's unfinished Sell form. A price can still be blank or partially typed. */
public final class ListingDraft {
    private final UUID id;
    private final CreateListingInputData form;

    public ListingDraft(UUID id, CreateListingInputData form) {
        this.id = id;
        this.form = form;
    }

    public UUID getId() {
        return id;
    }

    public CreateListingInputData getForm() {
        return form;
    }

    @Override
    public String toString() {
        String title = form.getTitle().trim();
        if (title.isEmpty()) {
            return "Untitled listing";
        }
        return title;
    }
}
