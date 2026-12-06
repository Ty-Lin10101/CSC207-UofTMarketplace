package use_case.listing_drafts;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/** Private storage for unfinished listings, scoped to one signed-in seller. */
public interface ListingDraftStore {
    List<ListingDraft> list(String seller) throws IOException;
    /** Returns the ID assigned by this store. */
    UUID save(String seller, ListingDraft draft) throws IOException;
    void remove(String seller, UUID id) throws IOException;

    /** A storage failure with a message safe to display alongside the draft form. */
    final class SaveFailure extends IOException {
        public SaveFailure(String message, IOException cause) {
            super(message, cause);
        }
    }
}
