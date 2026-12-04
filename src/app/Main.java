package app;

import Entities.Listing;
import Entities.User;
import data_access.InMemoryMarketplaceDataAccessObject;
import data_access.LocalListingDraftStore;
import data_access.deleteListing.DeleteListingDataAccessObject;
import data_access.LoginDataAccessObject;
import data_access.LogoutDataAccessObject;
import data_access.SignupDataAccessObject;
import data_access.SupabaseCreateListingDataAccessObject;
import data_access.SupabaseImageUploadGateway;
import data_access.edit_profile.EditProfileDataAccessObject;
import data_access.view_profile.ViewProfileDataAccessObject;
import data_access.searchListing.searchListingsDataAccessObject;
import data_access.supabase.MarketplaceSession;
import data_access.supabase.SupabaseBookmarkDataAccess;
import data_access.supabase.SupabaseChatDataAccess;
import data_access.supabase.SupabaseAddReviewDataAccess;
import database.SupabaseTable;
import database.SupabaseRestClient;
import database.SupabaseUserSession;
import interface_adapter.ViewListingDetails.ViewListingDetailsController;
import interface_adapter.ViewListingDetails.ViewListingDetailsPresenter;
import interface_adapter.ViewListingDetails.ViewListingDetailsViewModel;
import interface_adapter.bookmark_listing.BookmarkListingController;
import interface_adapter.bookmark_listing.BookmarkListingPresenter;
import interface_adapter.bookmark_listing.BookmarkListingViewModel;
import interface_adapter.chat.ChatController;
import interface_adapter.chat.ChatPresenter;
import interface_adapter.chat.ChatViewModel;
import interface_adapter.create_listing.CreateListingController;
import interface_adapter.create_listing.CreateListingPresenter;
import interface_adapter.create_listing.CreateListingViewModel;
import interface_adapter.deleteListing.DeleteListingController;
import interface_adapter.deleteListing.DeleteListingPresenter;
import interface_adapter.deleteListing.DeleteListingViewModel;
import interface_adapter.edit_profile.EditProfileController;
import interface_adapter.edit_profile.EditProfilePresenter;
import interface_adapter.listing_drafts.ListingDraftController;
import interface_adapter.listing_drafts.ListingDraftPresenter;
import interface_adapter.listing_drafts.ListingDraftViewModel;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginViewModel;
import interface_adapter.logout.LogoutController;
import interface_adapter.logout.LogoutPresenter;
import interface_adapter.add_review.AddReviewController;
import interface_adapter.searchListings.searchListingsController;
import interface_adapter.searchListings.searchListingsPresenter;
import interface_adapter.searchListings.searchListingsViewModel;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupPresenter;
import interface_adapter.signup.SignupViewModel;
import interface_adapter.view_bookmarks.ViewBookmarksController;
import interface_adapter.view_bookmarks.ViewBookmarksPresenter;
import interface_adapter.view_bookmarks.ViewBookmarksViewModel;
import interface_adapter.view_profile.ProfileViewModel;
import interface_adapter.view_profile.ViewProfileController;
import interface_adapter.view_profile.ViewProfilePresenter;
import use_case.ViewListingDetails.ViewListingDetailsInteractor;
import use_case.bookmark_listing.BookmarkListingInteractor;
import use_case.chat.ChatInteractor;
import use_case.create_listing.CreateListingInteractor;
import use_case.deleteListing.DeleteListingInteractor;
import use_case.edit_profile.EditProfileInteractor;
import use_case.listing_drafts.ListingDraft;
import use_case.listing_drafts.ListingDraftInteractor;
import use_case.login.LoginInteractor;
import use_case.logout.LogoutInteractor;
import use_case.add_review.AddReviewInteractor;
import use_case.searchListings.searchListingsInteractor;
import use_case.signup.SignupInteractor;
import use_case.view_bookmarks.ViewBookmarksInteractor;
import use_case.view_profile.ViewProfileInteractor;
import view.CreateListingView;
import view.ChatView;
import view.ListingDraftsView;
import view.LoginView;
import view.MarketplaceShell;
import view.MarketplaceShell.Destination;
import view.ProfileView;
import view.ViewListingDetailsView;
import view.SignupView;
import view.ViewBookmarksView;
import view.SearchListingsView;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import data_access.ViewListingDetails.SupabaseViewListingDetailsDataAccessObject;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("UofT Marketplace");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            try {
                frame.setContentPane(new Marketplace());
            }
            catch (IllegalStateException exception) {
                JOptionPane.showMessageDialog(null, exception.getMessage(),
                        "Supabase configuration error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            frame.setMinimumSize(new Dimension(820, 650));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    static final class Marketplace extends JPanel {
        private final MarketplaceShell shell = new MarketplaceShell(this::navigate);
        private final InMemoryMarketplaceDataAccessObject store;
        private final SupabaseRestClient supabase;
        private final searchListingsDataAccessObject databaseListings;
        private SupabaseBookmarkDataAccess bookmarkData;
        private final SupabaseUserSession supabaseSession;
        private final LoginDataAccessObject loginDataAccess;
        private final SignupDataAccessObject signupDataAccess;
        private final SupabaseCreateListingDataAccessObject listingWrites;
        private final SupabaseImageUploadGateway listingPhotos;
        private MarketplaceSession marketplaceSession;
        private final ListingDraftViewModel draftModel = new ListingDraftViewModel();
        private final ListingDraftController drafts;
        private final SupabaseViewListingDetailsDataAccessObject listingDetailsDao;

        Marketplace() {
            this(Path.of(System.getProperty("user.home"), ".uoft-marketplace", "demo-drafts"));
        }

        Marketplace(Path draftDirectory) {
            super(new BorderLayout());
            add(shell, BorderLayout.CENTER);
            supabase = SupabaseRestClient.fromEnvironment();
            databaseListings = new searchListingsDataAccessObject(new SupabaseTable(supabase, "listings"));
            supabaseSession = supabase.createUserSession();
            listingWrites = new SupabaseCreateListingDataAccessObject(supabase, supabaseSession);
            listingPhotos = new SupabaseImageUploadGateway(supabase, supabaseSession);
            loginDataAccess = new LoginDataAccessObject(supabase, supabaseSession);
            signupDataAccess = new SignupDataAccessObject(supabase, supabaseSession);
            listingDetailsDao = new SupabaseViewListingDetailsDataAccessObject(
                    supabase, supabaseSession);
            User seller = new User("Demo", "Seller", "demo", "demo@utoronto.ca",
                    "CampusDemo1!", "", "", "St. George");
            store = new InMemoryMarketplaceDataAccessObject(seller);
            drafts = new ListingDraftController(new ListingDraftInteractor(new LocalListingDraftStore(draftDirectory),
                    store, new ListingDraftPresenter(draftModel)));


            Listing textbook = new Listing();
            textbook.setName("CSC207 textbook");
            textbook.setDescription("Used course textbook with clean pages.");
            textbook.setPrice(30);
            textbook.setCondition("Good");
            textbook.setCategories(List.of("Books"));
            textbook.setCampus(seller.getCampus());
            textbook.setSeller(seller);
            try {
                store.saveListing(textbook);
            } catch (IOException exception) {
                throw new IllegalStateException("Could not load the demo listing.", exception);
            }
            store.setCurrentUsername(null);
            showHome();
        }

        private static JButton button(String name, Runnable action) {
            JButton button = new JButton(name);
            button.addActionListener(event -> action.run());
            return button;
        }

        private void display(Destination destination, JComponent content) {
            shell.showPage(destination, content, store.getCurrentUsername());
        }

        private void navigate(Destination destination) {
            switch (destination) {
                case BROWSE:
                    showHome();
                    break;
                case SAVED:
                    withAccount(this::bookmarks);
                    break;
                case MESSAGES:
                    chat(0);
                    break;
                case SELL:
                    withAccount(() -> createListing(null));
                    break;
                case DRAFTS:
                    withAccount(this::showDrafts);
                    break;
                case PROFILE:
                    withAccount(() -> profile(store.getCurrentUsername()));
                    break;
                case QUICK_CHAT:
                    showQuickChat();
                    break;
                case SIGN_IN:
                    login(this::showHome);
                    break;
                case SIGN_UP:
                    signup();
                    break;
                case SIGN_OUT:
                    logout();
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported navigation destination: " + destination);
            }
        }

        private void withAccount(Runnable action) {
            if (store.getCurrentUsername() == null) {
                login(action);
            } else {
                action.run();
            }
        }

        private void showHome() {
            showListings(false);
        }

        private void showListings(boolean localDemo) {
            SearchListingsView searchView = new SearchListingsView(id -> details(id, localDemo),
                    localDemo ? "Marketplace listings" : "Local demo listings", () -> showListings(!localDemo));
            searchListingsViewModel searchViewModel = new searchListingsViewModel();
            searchListingsPresenter searchPresenter = new searchListingsPresenter(searchViewModel);
            searchListingsController searchController = new searchListingsController(
                    new searchListingsInteractor(localDemo ? store : databaseListings, searchPresenter));
            searchView.connect(searchController, searchViewModel);
            display(Destination.BROWSE, searchView);
        }

        private void login(Runnable afterLogin) {
            LoginViewModel model = new LoginViewModel();
            LoginController controller = new LoginController(
                    new LoginInteractor(loginDataAccess, new LoginPresenter(model)));
            LoginView view = new LoginView(model, controller);
            model.addPropertyChangeListener(event -> {
                if (model.getState().getErrorMessage() == null && syncAuthenticatedUserToStore()) {
                    afterLogin.run();
                }
            });
            display(Destination.SIGN_IN, view);
        }

        private void signup() {
            SignupViewModel model = new SignupViewModel();
            SignupPresenter presenter = new SignupPresenter(model, new LoginViewModel());
            SignupView view = new SignupView(model,
                    new SignupController(new SignupInteractor(signupDataAccess, presenter)));
            model.addPropertyChangeListener(event -> {
                if (model.getState().getErrorMessage() == null && syncAuthenticatedUserToStore()) {
                    showHome();
                }
            });
            display(Destination.SIGN_UP, view);
        }

        private boolean syncAuthenticatedUserToStore() {
            User user = supabaseSession.getCurrentUser();
            if (user == null) {
                JOptionPane.showMessageDialog(this, "Supabase did not return an authenticated user.",
                        "Authentication error", JOptionPane.ERROR_MESSAGE);
                return false;
            }
            marketplaceSession = new MarketplaceSession(supabaseSession.userId().orElse(null),
                    user.getUsername(), supabaseSession.getAccessToken());
            bookmarkData = new SupabaseBookmarkDataAccess(supabase, marketplaceSession);
            store.save(user);
            store.setCurrentUsername(user.getUsername());
            return true;
        }

        private void logout() {
            LoginViewModel model = new LoginViewModel();
            model.addPropertyChangeListener(event -> {
                String error = model.getState().getErrorMessage();
                if (error == null) {
                    shell.closeQuickChat();
                    bookmarkData = null;
                    marketplaceSession = null;
                    store.setCurrentUsername(null);
                    showHome();
                } else {
                    JOptionPane.showMessageDialog(this, error, "Logout error", JOptionPane.ERROR_MESSAGE);
                }
            });
            LogoutController controller = new LogoutController(new LogoutInteractor(
                    new LogoutDataAccessObject(supabaseSession), new LogoutPresenter(model)));
            controller.execute(store.getCurrentUsername());
        }

        private void showDrafts() {
            drafts.list();
            display(Destination.DRAFTS, new ListingDraftsView(draftModel, this::createListing,
                    id -> drafts.publish(id, listingWrites, listingPhotos), this::showHome));
        }

        private void createListing(ListingDraft draft) {
            CreateListingViewModel model = new CreateListingViewModel();
            CreateListingController controller = new CreateListingController(new CreateListingInteractor(
                    listingWrites, listingPhotos, new CreateListingPresenter(model)));
            CreateListingView view = new CreateListingView(controller, model,
                    draft == null ? this::showHome : this::showDrafts,
                    result -> {
                        if (draft != null) {
                            drafts.published(store.getCurrentUsername(), draft.getId());
                        }
                        details(result.getListingId(), false);
                    });
            view.enableDraftSaving(draft, form -> {
                UUID id = draft == null ? null : draft.getId();
                if (drafts.save(id, form) != null) {
                    showDrafts();
                } else {
                    view.showDraftError(draftModel.getMessage());
                }
            });
            display(Destination.SELL, view);
        }

        private void details(int id, boolean localDemo) {
            ViewListingDetailsViewModel model = new ViewListingDetailsViewModel();
            use_case.ViewListingDetails.ViewListingDetailsDataAccessInterface detailsData =
                    localDemo ? store::getListing : listingDetailsDao;
            ViewListingDetailsController controller = new ViewListingDetailsController(
                    new ViewListingDetailsInteractor(new ViewListingDetailsPresenter(model), detailsData));
            ViewListingDetailsView item = new ViewListingDetailsView(model, controller, this::showHome);
            item.load(id);
            if (model.getErrorMessage() != null) {
                JPanel error = new JPanel();
                error.add(new JLabel(model.getErrorMessage()));
                display(Destination.DETAIL, error);
                return;
            }

            JPanel actions = new JPanel();
            actions.add(button("Seller profile", () -> profile(model.getSellerUsername())));
            if (localDemo) {
                actions.add(new JLabel("Bookmarks are available on marketplace listings."));
            } else if (bookmarkData != null) {
                BookmarkListingViewModel bookmark = new BookmarkListingViewModel();
                try {
                    bookmark.setBookmarked(bookmarkData.isBookmarked(id));
                    BookmarkListingController toggle = new BookmarkListingController(new BookmarkListingInteractor(
                            bookmarkData, new BookmarkListingPresenter(bookmark)));
                    actions.add(new view.BookmarkListingView(id, toggle, bookmark));
                } catch (IOException exception) {
                    actions.add(new JLabel("Could not load bookmark status."));
                }
                actions.add(button("My bookmarks", this::bookmarks));
            } else {
                actions.add(button("Log in to bookmark", () -> login(() -> details(id, false))));
            }
            boolean ownListing = marketplaceSession != null && model.getSellerUsername() != null
                    && model.getSellerUsername().equals(store.getCurrentUsername());
            if (!localDemo && !ownListing) {
                if (marketplaceSession == null) {
                    actions.add(button("Log in to message seller", () -> login(() -> chat(id))));
                } else {
                    actions.add(button("Message seller", () -> chat(id)));
                }
            }
            if (!localDemo && ownListing) {
                DeleteListingViewModel deleteModel = new DeleteListingViewModel();
                DeleteListingController deleteController = new DeleteListingController(new DeleteListingInteractor(
                        new DeleteListingDataAccessObject(new SupabaseTable(supabase, "listings"), marketplaceSession),
                        marketplaceSession, new DeleteListingPresenter(deleteModel)));
                actions.add(new view.deleteListingView(id, deleteController, deleteModel, this::showHome));
            }
            item.setActions(actions);
            display(Destination.DETAIL, item);
        }

        private void bookmarks() {
            ViewBookmarksViewModel model = new ViewBookmarksViewModel();
            ViewBookmarksController controller = new ViewBookmarksController(new ViewBookmarksInteractor(
                    bookmarkData, new ViewBookmarksPresenter(model)));
            display(Destination.SAVED, new ViewBookmarksView(controller, model, id -> details(id, false)));
            controller.execute();
        }

        private void chat(int listingId) {
            if (marketplaceSession == null) {
                login(() -> chat(listingId));
                return;
            }
            shell.closeQuickChat();
            ChatView view = newChatView();
            display(Destination.MESSAGES, view);
            view.open(listingId);
        }

        private void showQuickChat() {
            if (marketplaceSession == null) {
                login(() -> {
                    showHome();
                    showQuickChat();
                });
                return;
            }
            shell.showQuickChat(() -> {
                ChatView view = newChatView();
                SwingUtilities.invokeLater(() -> view.open(0));
                return view;
            });
        }

        private ChatView newChatView() {
            ChatViewModel model = new ChatViewModel();
            ChatController controller = new ChatController(new ChatInteractor(
                    new SupabaseChatDataAccess(supabase, marketplaceSession), new ChatPresenter(model)));
            AddReviewController addReview = new AddReviewController(new AddReviewInteractor(
                    new SupabaseAddReviewDataAccess(supabase, marketplaceSession)));
            return new ChatView(controller, model, addReview);
        }

        private void profile(String username) {
            ProfileViewModel model = new ProfileViewModel();
            ViewProfileController viewController = new ViewProfileController(
                    new ViewProfileInteractor(new ViewProfileDataAccessObject(supabase, supabaseSession),
                            new ViewProfilePresenter(model)));
            EditProfileController editController = new EditProfileController(
                    new EditProfileInteractor(new EditProfileDataAccessObject(supabase, supabaseSession),
                            new EditProfilePresenter(model)));
            ProfileView view = new ProfileView(model, viewController, editController,
                    listingId -> details(listingId, false));
            viewController.execute(username);
            boolean ownProfile = username != null && username.equals(store.getCurrentUsername());
            display(ownProfile ? Destination.PROFILE : Destination.DETAIL, view);
        }
    }
}
