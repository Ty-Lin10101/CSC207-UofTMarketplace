package app;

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
import view.MarketplaceStyle;
import view.MarketplaceStyle.ButtonKind;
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
import java.util.UUID;
import data_access.ViewListingDetails.SupabaseViewListingDetailsDataAccessObject;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MarketplaceStyle.installTypography();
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
            store = new InMemoryMarketplaceDataAccessObject(null);
            drafts = new ListingDraftController(new ListingDraftInteractor(new LocalListingDraftStore(draftDirectory),
                    store, new ListingDraftPresenter(draftModel)));
            showHome();
        }

        private static JButton button(String name, ButtonKind kind, Runnable action) {
            JButton button = MarketplaceStyle.button(name, kind);
            button.addActionListener(event -> action.run());
            return button;
        }

        private void display(Destination destination, JComponent content) {
            shell.showPage(destination, content, store.getCurrentUsername());
        }

        private void goBack() {
            if (!shell.goBack()) {
                showHome();
            }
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
            User user = supabaseSession.getCurrentUser();
            String campus = user == null ? null : user.getCampus();
            SearchListingsView searchView = new SearchListingsView(this::details, campus);
            searchListingsViewModel searchViewModel = new searchListingsViewModel();
            searchListingsPresenter searchPresenter = new searchListingsPresenter(searchViewModel);
            searchListingsController searchController = new searchListingsController(
                    new searchListingsInteractor(databaseListings, searchPresenter));
            searchView.connect(searchController, searchViewModel);
            display(Destination.BROWSE, searchView);
        }

        private void login(Runnable afterLogin) {
            LoginViewModel model = new LoginViewModel();
            LoginController controller = new LoginController(
                    new LoginInteractor(loginDataAccess, new LoginPresenter(model)));
            LoginView view = new LoginView(model, controller, this::signup);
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
            ListingDraftsView view = new ListingDraftsView(draftModel, this::createListing,
                    id -> drafts.publish(id, listingWrites, listingPhotos), this::goBack);
            shell.showPage(Destination.DRAFTS, view, store.getCurrentUsername(), () -> {
                drafts.list();
                view.refresh();
            });
        }

        private void createListing(ListingDraft draft) {
            CreateListingViewModel model = new CreateListingViewModel();
            CreateListingController controller = new CreateListingController(new CreateListingInteractor(
                    listingWrites, listingPhotos, new CreateListingPresenter(model)));
            CreateListingView view = new CreateListingView(controller, model,
                    this::goBack,
                    result -> {
                        if (draft != null) {
                            drafts.published(store.getCurrentUsername(), draft.getId());
                        }
                        details(result.getListingId());
                    });
            view.enableDraftSaving(draft, form -> {
                UUID id = draft == null ? null : draft.getId();
                if (drafts.save(id, form) != null) {
                    if (draft == null) {
                        showDrafts();
                    } else {
                        goBack();
                    }
                } else {
                    view.showDraftError(draftModel.getMessage());
                }
            });
            display(Destination.SELL, view);
        }

        private void details(int id) {
            ViewListingDetailsViewModel model = new ViewListingDetailsViewModel();
            ViewListingDetailsController controller = new ViewListingDetailsController(
                    new ViewListingDetailsInteractor(new ViewListingDetailsPresenter(model), listingDetailsDao));
            ViewListingDetailsView item = new ViewListingDetailsView(model, controller, this::goBack,
                    () -> profile(model.getSellerUsername()));
            item.load(id);
            if (model.getErrorMessage() != null) {
                JPanel error = new JPanel();
                error.add(button("Back", ButtonKind.NAVIGATION, this::goBack));
                error.add(new JLabel(model.getErrorMessage()));
                display(Destination.DETAIL, error);
                return;
            }

            JPanel actions = new JPanel();
            if (bookmarkData != null) {
                BookmarkListingViewModel bookmark = new BookmarkListingViewModel();
                try {
                    bookmark.setBookmarked(bookmarkData.isBookmarked(id));
                    BookmarkListingController toggle = new BookmarkListingController(new BookmarkListingInteractor(
                            bookmarkData, new BookmarkListingPresenter(bookmark)));
                    actions.add(new view.BookmarkListingView(id, toggle, bookmark));
                } catch (IOException exception) {
                    actions.add(new JLabel("Could not load bookmark status."));
                }
                actions.add(button("My bookmarks", ButtonKind.SECONDARY, this::bookmarks));
            } else {
                actions.add(button("Log in to bookmark", ButtonKind.SECONDARY,
                        () -> login(() -> details(id))));
            }
            boolean ownListing = marketplaceSession != null && model.getSellerUsername() != null
                    && model.getSellerUsername().equals(store.getCurrentUsername());
            if (!ownListing) {
                if (marketplaceSession == null) {
                    actions.add(button("Log in to message seller", ButtonKind.PRIMARY,
                            () -> login(() -> chat(id))));
                } else {
                    actions.add(button("Message seller", ButtonKind.PRIMARY, () -> chat(id)));
                }
            }
            if (ownListing) {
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
            ViewBookmarksView view = new ViewBookmarksView(controller, model, this::details, this::goBack);
            shell.showPage(Destination.SAVED, view, store.getCurrentUsername(), controller::execute);
            controller.execute();
        }

        private void chat(int listingId) {
            if (marketplaceSession == null) {
                login(() -> chat(listingId));
                return;
            }

            ChatViewModel model = new ChatViewModel();
            ChatController controller = new ChatController(new ChatInteractor(
                    new SupabaseChatDataAccess(supabase, marketplaceSession), new ChatPresenter(model)));
            AddReviewController addReview = new AddReviewController(new AddReviewInteractor(
                    new SupabaseAddReviewDataAccess(supabase, marketplaceSession)));
            ChatView view = new ChatView(controller, model, addReview, this::details);
            display(Destination.MESSAGES, view);
            view.open(listingId);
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
                    this::details, this::goBack);
            viewController.execute(username);
            boolean ownProfile = username != null && username.equals(store.getCurrentUsername());
            display(ownProfile ? Destination.PROFILE : Destination.DETAIL, view);
        }
    }
}
