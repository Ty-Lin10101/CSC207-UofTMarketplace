package use_case.listing_drafts;

import java.io.IOException;
import java.util.UUID;

import use_case.CurrentUserDataAccessInterface;

public final class ListingDraftInteractor implements ListingDraftInputBoundary {
    private final ListingDraftStore store;
    private final CurrentUserDataAccessInterface session;
    private final ListingDraftOutputBoundary presenter;

    public ListingDraftInteractor(ListingDraftStore store, CurrentUserDataAccessInterface session,
                                  ListingDraftOutputBoundary presenter) {
        this.store = store;
        this.session = session;
        this.presenter = presenter;
    }

    @Override
    public String getCurrentUsername() {
        String username = session.getCurrentUsername();
        if (username == null || username.isBlank()) {
            presenter.prepareFailView("Sign in to use your drafts.");
            return null;
        }
        return username;
    }

    @Override
    public void list() {
        String seller = getCurrentUsername();
        if (seller == null) {
            return;
        }
        try {
            presenter.prepareDraftListView(store.list(seller));
        }
        catch (IOException exception) {
            presenter.prepareFailView("Couldn't open your drafts. Please try again.");
        }
    }

    @Override
    public void save(ListingDraft draft) {
        String seller = getCurrentUsername();
        if (seller == null) {
            return;
        }
        try {
            store.save(seller, draft);
            presenter.prepareSavedDraftView();
        }
        catch (IOException exception) {
            presenter.prepareFailView("Couldn't save your draft. Your edits are still here.");
        }
    }

    @Override
    public void removePublished(String owner, UUID id) {
        if (owner == null || !owner.equals(session.getCurrentUsername())) {
            presenter.prepareCleanupWarning("Sign in with the publishing account to remove its draft.");
            return;
        }
        try {
            store.remove(owner, id);
        }
        catch (IOException exception) {
            presenter.prepareCleanupWarning("Your listing was published, but its saved draft could not be removed.");
        }
    }
}
