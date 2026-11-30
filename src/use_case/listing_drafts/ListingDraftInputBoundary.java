package use_case.listing_drafts;

import java.util.UUID;

public interface ListingDraftInputBoundary {
    void list();
    void save(ListingDraft draft);
    String getCurrentUsername();
    void removePublished(String owner, UUID id);
}
