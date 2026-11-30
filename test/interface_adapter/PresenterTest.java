package interface_adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import interface_adapter.bookmark_listing.BookmarkListingPresenter;
import interface_adapter.bookmark_listing.BookmarkListingViewModel;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginViewModel;
import interface_adapter.logout.LogoutPresenter;
import interface_adapter.search_listings.SearchListingsPresenter;
import interface_adapter.search_listings.SearchListingsViewModel;
import interface_adapter.session.SessionViewModel;
import interface_adapter.shared.DisplayFormat;
import interface_adapter.view_bookmarks.ViewBookmarksPresenter;
import interface_adapter.view_bookmarks.ViewBookmarksViewModel;
import interface_adapter.view_listing_details.ViewListingDetailsPresenter;
import interface_adapter.view_listing_details.ViewListingDetailsViewModel;
import use_case.bookmark_listing.BookmarkListingOutputData;
import use_case.login.LoginOutputData;
import use_case.search_listings.ListingSummaryData;
import use_case.search_listings.SearchListingsOutputData;
import use_case.view_bookmarks.BookmarkedListingData;
import use_case.view_bookmarks.ViewBookmarksOutputData;
import use_case.view_listing_details.ViewListingDetailsOutputData;

class PresenterTest {
    @Test
    void pricesAndDatesAreFormattedForPeople() {
        assertEquals("Free", DisplayFormat.price(0));
        assertEquals("$35", DisplayFormat.price(35));
        assertEquals("$12.50", DisplayFormat.price(12.5));
        assertEquals("$1,200", DisplayFormat.price(1200));
        assertEquals("St. George  \u00b7  Good", DisplayFormat.joinDetails("St. George", " ", null, "Good"));
        final LocalDateTime now = LocalDateTime.of(2026, 11, 29, 12, 0);
        assertEquals("Just now", DisplayFormat.timeAgo(now, now));
        assertEquals("1 minute ago", DisplayFormat.timeAgo(now.minusMinutes(1), now));
        assertEquals("3 hours ago", DisplayFormat.timeAgo(now.minusHours(3), now));
        assertEquals("2 days ago", DisplayFormat.timeAgo(now.minusDays(2), now));
        assertEquals("Nov 1", DisplayFormat.timeAgo(now.minusDays(28), now));
        assertEquals("", DisplayFormat.timeAgo(null, now));
    }

    @Test
    void loginSuccessSignsInAndOpensBrowse() {
        final SessionViewModel session = new SessionViewModel();
        final ViewManagerModel views = new ViewManagerModel();
        final LoginViewModel login = new LoginViewModel();
        final LoginPresenter presenter = new LoginPresenter(login, session, views);
        presenter.prepareFailView("Incorrect email or password.");
        assertEquals("Incorrect email or password.", login.getState().getErrorMessage());
        presenter.prepareSuccessView(new LoginOutputData("tyler", "t@mail.utoronto.ca", "Tyler"));
        assertNull(login.getState().getErrorMessage());
        assertTrue(session.isSignedIn());
        assertEquals("Tyler", session.getDisplayName());
        assertEquals(ViewNames.BROWSE, views.getActiveView());
    }

    @Test
    void logoutReturnsToLoginAndRemembersPreviousScreen() {
        final SessionViewModel session = new SessionViewModel();
        session.signIn("tyler", "Tyler");
        final ViewManagerModel views = new ViewManagerModel();
        views.setActiveView(ViewNames.BROWSE);
        new LogoutPresenter(session, views).prepareSuccessView("tyler");
        assertFalse(session.isSignedIn());
        assertEquals(ViewNames.LOGIN, views.getActiveView());
        assertEquals(ViewNames.BROWSE, views.getPreviousView());
    }

    @Test
    void searchResultsBecomeCards() {
        final SearchListingsViewModel viewModel = new SearchListingsViewModel();
        final SearchListingsPresenter presenter = new SearchListingsPresenter(viewModel);
        presenter.prepareSuccessView(new SearchListingsOutputData("lamp", List.of(new ListingSummaryData(
                3, "Lamp", 12, "Home & kitchen", "Good", "St. George", null, LocalDateTime.now()))));
        assertEquals("Results for \u201clamp\u201d", viewModel.getHeading());
        assertEquals("1 item", viewModel.getCountText());
        assertEquals("$12", viewModel.getCards().get(0).getPriceText());
        assertEquals("St. George  \u00b7  Good", viewModel.getCards().get(0).getDetailText());
        presenter.prepareFailView("Minimum price must be a number, like 25 or 12.50.");
        assertEquals(1, viewModel.getCards().size());
        assertTrue(viewModel.getErrorMessage().startsWith("Minimum price"));
        presenter.prepareSuccessView(new SearchListingsOutputData("", List.of()));
        assertEquals("All listings", viewModel.getHeading());
        assertEquals("0 items", viewModel.getCountText());
        assertNull(viewModel.getErrorMessage());
    }

    @Test
    void listingDetailsAreFormattedAndBookmarkStateFollows() {
        final ViewManagerModel views = new ViewManagerModel();
        final ViewListingDetailsViewModel details = new ViewListingDetailsViewModel();
        new ViewListingDetailsPresenter(details, views).prepareSuccessView(new ViewListingDetailsOutputData(
                new ViewListingDetailsOutputData.ListingFields(5, "Bike", "Fast", 120.5, "Good", List.of("Bikes"),
                        "Mississauga", "Active", LocalDateTime.now().minusHours(2), List.of()),
                new ViewListingDetailsOutputData.SellerData("Arjun Patel", "arjunp", 4.5f, 2), false));
        assertEquals(ViewNames.LISTING_DETAILS, views.getActiveView());
        assertEquals("$120.50", details.getPriceText());
        assertEquals("Bikes", details.getCategory());
        assertEquals("Active", details.getStatusText());
        assertEquals("2 hours ago", details.getPostedText());
        assertEquals("4.5  \u00b7  2 reviews", details.getSellerRatingText());
        assertFalse(details.isBookmarked());

        final BookmarkListingViewModel bookmark = new BookmarkListingViewModel();
        final BookmarkListingPresenter bookmarkPresenter = new BookmarkListingPresenter(bookmark, details);
        bookmarkPresenter.prepareSuccessView(new BookmarkListingOutputData(5, true));
        assertTrue(details.isBookmarked());
        bookmarkPresenter.prepareSuccessView(new BookmarkListingOutputData(6, false));
        assertTrue(details.isBookmarked());
        bookmarkPresenter.prepareFailView("Log in to bookmark a listing.");
        assertEquals("Log in to bookmark a listing.", bookmark.getErrorMessage());

        new ViewListingDetailsPresenter(details, views).prepareFailView("This listing is no longer available.");
        assertEquals("This listing is no longer available.", details.getErrorMessage());
    }

    @Test
    void sellerWithoutReviewsSaysSo() {
        final ViewListingDetailsViewModel details = new ViewListingDetailsViewModel();
        new ViewListingDetailsPresenter(details, new ViewManagerModel()).prepareSuccessView(
                new ViewListingDetailsOutputData(new ViewListingDetailsOutputData.ListingFields(1, "Lamp", "", 0,
                        "", List.of(), "", "Sold", null, List.of()),
                        new ViewListingDetailsOutputData.SellerData("Sofia", "sofiar", 0f, 0), true));
        assertEquals("No reviews yet", details.getSellerRatingText());
        assertEquals("Free", details.getPriceText());
        assertEquals("Sold", details.getStatusText());
        assertEquals("", details.getCategory());
    }

    @Test
    void bookmarksPageShowsCardsOrAMessage() {
        final ViewManagerModel views = new ViewManagerModel();
        final ViewBookmarksViewModel viewModel = new ViewBookmarksViewModel();
        final ViewBookmarksPresenter presenter = new ViewBookmarksPresenter(viewModel, views);
        presenter.prepareSuccessView(new ViewBookmarksOutputData(List.of()));
        assertEquals(ViewBookmarksPresenter.EMPTY_MESSAGE, viewModel.getMessage());
        assertEquals(ViewNames.BOOKMARKS, views.getActiveView());
        presenter.prepareSuccessView(new ViewBookmarksOutputData(List.of(
                new BookmarkedListingData(1, "Lamp", 5, "Home", "Good", "St. George", null))));
        assertEquals("", viewModel.getMessage());
        assertEquals("$5", viewModel.getBookmarks().get(0).getPriceText());
        presenter.prepareFailView("Log in to view your bookmarks.");
        assertTrue(viewModel.getBookmarks().isEmpty());
        assertEquals("Log in to view your bookmarks.", viewModel.getMessage());
    }
}
