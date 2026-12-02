package use_case.listing_drafts;

import java.util.List;

public interface ListingDraftOutputBoundary {
    void prepareSavedDraftView();
    void prepareDraftListView(List<ListingDraft> drafts);
    void preparePublishResult(List<ListingDraft> drafts, String message);
    void prepareFailView(String message);
    void prepareCleanupWarning(String message);
}
