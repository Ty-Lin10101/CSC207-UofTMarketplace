package use_case.listing_drafts;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import Entities.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.create_listing.CreateListingDataAccessInterface;
import use_case.create_listing.CreateListingInteractor;
import use_case.create_listing.CreateListingOutputBoundary;
import use_case.create_listing.CreateListingOutputData;
import use_case.create_listing.ImageUploadGateway;

public final class ListingDraftInteractor implements ListingDraftInputBoundary {
    private final ListingDraftStore store;
    private final CurrentUserDataAccessInterface session;
    private final ListingDraftOutputBoundary presenter;

    // If draft cleanup fails, a second click should retry cleanup only.
    private final Map<UUID, String> publishedPendingRemoval = new HashMap<>();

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
    public UUID save(ListingDraft draft) {
        String seller = getCurrentUsername();
        if (seller == null) {
            return null;
        }
        try {
            UUID savedId = store.save(seller, draft);
            presenter.prepareSavedDraftView();
            return savedId;
        }
        catch (ListingDraftStore.SaveFailure exception) {
            presenter.prepareFailView(exception.getMessage() + " Your edits are still here.");
            return null;
        }
        catch (IOException exception) {
            presenter.prepareFailView("Couldn't save your draft. Your edits are still here.");
            return null;
        }
    }

    @Override
    public synchronized void publish(UUID id, CreateListingDataAccessInterface listings, ImageUploadGateway images) {
        String seller = getCurrentUsername();
        if (seller == null) {
            return;
        }
        User publishingUser = listings.getCurrentUser().orElse(null);
        if (publishingUser == null || !seller.equals(publishingUser.getUsername())) {
            presenter.prepareFailView("Sign in with the draft owner's account to publish.");
            return;
        }

        List<ListingDraft> saved;
        try {
            saved = new ArrayList<>(store.list(seller));
        } catch (IOException exception) {
            presenter.prepareFailView("Couldn't open your drafts. Please try again.");
            return;
        }
        for (ListingDraft draft : saved) {
            if (draft.getId().equals(id)) {
                if (seller.equals(publishedPendingRemoval.get(id))) {
                    finishPublish(seller, draft, saved);
                    return;
                }
                CreateListingOutputBoundary result = new CreateListingOutputBoundary() {
                    @Override
                    public void prepareSuccessView(CreateListingOutputData listing) {
                        publishedPendingRemoval.put(id, seller);
                        finishPublish(seller, draft, saved);
                    }

                    @Override
                    public void prepareFailView(String message) {
                        presenter.preparePublishResult(saved, message);
                    }
                };
                new CreateListingInteractor(listings, images, result).execute(draft.getForm());
                return;
            }
        }
        presenter.preparePublishResult(saved, "This draft is no longer available.");
    }

    private void finishPublish(String seller, ListingDraft draft, List<ListingDraft> saved) {
        try {
            store.remove(seller, draft.getId());
        } catch (IOException exception) {
            presenter.preparePublishResult(saved, "Listing published. Its saved draft still needs to be removed.");
            return;
        }
        publishedPendingRemoval.remove(draft.getId());
        saved.remove(draft);
        presenter.preparePublishResult(saved, "Listing published.");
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
