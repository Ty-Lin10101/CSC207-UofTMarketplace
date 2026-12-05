package app;

import database.SupabaseTableOperations;
import data_access.supabase.MarketplaceSession;
import data_access.supabase.SupabaseBookmarkDataAccess;
import interface_adapter.bookmark_listing.BookmarkListingController;
import interface_adapter.bookmark_listing.BookmarkListingPresenter;
import interface_adapter.bookmark_listing.BookmarkListingViewModel;
import interface_adapter.listing_drafts.ListingDraftController;
import interface_adapter.listing_drafts.ListingDraftPresenter;
import interface_adapter.listing_drafts.ListingDraftViewModel;
import interface_adapter.view_bookmarks.ViewBookmarksController;
import interface_adapter.view_bookmarks.ViewBookmarksPresenter;
import interface_adapter.view_bookmarks.ViewBookmarksViewModel;
import use_case.bookmark_listing.BookmarkListingInteractor;
import use_case.listing_drafts.ListingDraftInteractor;
import use_case.listing_drafts.ListingDraftStore;
import use_case.view_bookmarks.ViewBookmarksInteractor;

/** Wires the bookmark and draft controllers for the offline integration checks. */
public final class SavedListingFeatures {
    public final BookmarkListingViewModel bookmarkState = new BookmarkListingViewModel();
    public final ViewBookmarksViewModel bookmarksState = new ViewBookmarksViewModel();
    public final ListingDraftViewModel draftsState = new ListingDraftViewModel();
    public final BookmarkListingController bookmark;
    public final ViewBookmarksController bookmarks;
    public final ListingDraftController drafts;

    public SavedListingFeatures(SupabaseTableOperations client, MarketplaceSession session, ListingDraftStore draftStore) {
        SupabaseBookmarkDataAccess repo = new SupabaseBookmarkDataAccess(client, session);
        bookmark = new BookmarkListingController(new BookmarkListingInteractor(
                repo, new BookmarkListingPresenter(bookmarkState)));
        bookmarks = new ViewBookmarksController(new ViewBookmarksInteractor(
                repo, new ViewBookmarksPresenter(bookmarksState)));
        drafts = new ListingDraftController(new ListingDraftInteractor(
                draftStore, session, new ListingDraftPresenter(draftsState)));
    }
}
