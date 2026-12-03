package interface_adapter.listing_drafts;

import java.util.List;
import use_case.listing_drafts.ListingDraft;
import use_case.listing_drafts.ListingDraftOutputBoundary;

public final class ListingDraftPresenter implements ListingDraftOutputBoundary {
    private final ListingDraftViewModel model;

    public ListingDraftPresenter(ListingDraftViewModel model) {
        this.model = model;
    }

    @Override
    public void prepareSavedDraftView() {
        model.show(model.getDrafts(), "Draft saved.");
    }

    @Override
    public void prepareDraftListView(List<ListingDraft> drafts) {
        String message = "";
        if (drafts.isEmpty()) {
            message = "You have no saved drafts yet.";
        }
        model.show(drafts, message);
    }

    @Override
    public void preparePublishResult(List<ListingDraft> drafts, String message) {
        model.show(drafts, message);
    }

    @Override
    public void prepareFailView(String message) {
        model.show(List.of(), message);
    }

    @Override
    public void prepareCleanupWarning(String message) {
        model.show(List.of(), message);
    }
}
