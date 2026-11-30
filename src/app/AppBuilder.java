package app;

import java.awt.Dimension;
import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JFrame;
import javax.swing.WindowConstants;

import data_access.InMemoryMarketplaceDataAccessObject;
import data_access.LocalImageUploadGateway;
import data_access.MarketplaceProfileRepository;
import data_access.MarketplaceStore;
import data_access.supabase.JavaHttpTransport;
import data_access.supabase.SupabaseClient;
import data_access.supabase.SupabaseImageUploadGateway;
import data_access.supabase.SupabaseMarketplaceDataAccessObject;
import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNames;
import interface_adapter.bookmark_listing.BookmarkListingController;
import interface_adapter.bookmark_listing.BookmarkListingPresenter;
import interface_adapter.bookmark_listing.BookmarkListingViewModel;
import interface_adapter.chat.ChatController;
import interface_adapter.chat.ChatPresenter;
import interface_adapter.chat.ChatViewModel;
import interface_adapter.conversations.ConversationsController;
import interface_adapter.conversations.ConversationsPresenter;
import interface_adapter.conversations.ConversationsViewModel;
import interface_adapter.create_listing.CreateListingController;
import interface_adapter.create_listing.CreateListingPresenter;
import interface_adapter.create_listing.CreateListingViewModel;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginViewModel;
import interface_adapter.logout.LogoutController;
import interface_adapter.logout.LogoutPresenter;
import interface_adapter.search_listings.SearchListingsController;
import interface_adapter.search_listings.SearchListingsPresenter;
import interface_adapter.search_listings.SearchListingsViewModel;
import interface_adapter.session.SessionViewModel;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupPresenter;
import interface_adapter.signup.SignupViewModel;
import interface_adapter.view_bookmarks.ViewBookmarksController;
import interface_adapter.view_bookmarks.ViewBookmarksPresenter;
import interface_adapter.view_bookmarks.ViewBookmarksViewModel;
import interface_adapter.view_listing_details.ViewListingDetailsController;
import interface_adapter.view_listing_details.ViewListingDetailsPresenter;
import interface_adapter.view_listing_details.ViewListingDetailsViewModel;
import profile.interface_adapter.ProfileController;
import profile.interface_adapter.ProfilePresenter;
import profile.interface_adapter.ProfileViewModel;
import profile.use_case.edit_profile.EditProfileInteractor;
import profile.use_case.view_profile.ViewProfileInteractor;
import profile.view.ProfilePanel;
import use_case.bookmark_listing.BookmarkListingInputBoundary;
import use_case.bookmark_listing.BookmarkListingInteractor;
import use_case.create_listing.CreateListingInteractor;
import use_case.create_listing.ImageUploadGateway;
import use_case.login.LoginInteractor;
import use_case.logout.LogoutInputBoundary;
import use_case.logout.LogoutInteractor;
import use_case.open_conversation.OpenConversationInputBoundary;
import use_case.open_conversation.OpenConversationInteractor;
import use_case.search_listings.SearchListingsInputBoundary;
import use_case.search_listings.SearchListingsInteractor;
import use_case.send_message.SendMessageInputBoundary;
import use_case.send_message.SendMessageInteractor;
import use_case.signup.SignupInteractor;
import use_case.view_bookmarks.ViewBookmarksInputBoundary;
import use_case.view_bookmarks.ViewBookmarksInteractor;
import use_case.view_conversations.ViewConversationsInputBoundary;
import use_case.view_conversations.ViewConversationsInteractor;
import use_case.view_listing_details.ViewListingDetailsInputBoundary;
import use_case.view_listing_details.ViewListingDetailsInteractor;
import view.BookmarksView;
import view.BrowseView;
import view.ChatView;
import view.CreateListingView;
import view.ListingDetailsView;
import view.LoginView;
import view.MessagesView;
import view.NavBar;
import view.SignupView;
import view.ViewManager;

/**
 * The composition root: creates every use case, presenter, controller and screen, and
 * connects them. Nothing else in the app creates these objects.
 *
 * @author Tony Lin
 */
public final class AppBuilder {
    private static final int WIDTH = 1280;
    private static final int HEIGHT = 840;
    private static final int MIN_WIDTH = 1080;
    private static final int MIN_HEIGHT = 680;

    private static final Logger LOGGER = Logger.getLogger(AppBuilder.class.getName());

    private final MarketplaceStore store;
    private final boolean online;
    private final Background background = new Background();
    private final ViewManagerModel viewManagerModel = new ViewManagerModel();
    private final SessionViewModel sessionViewModel = new SessionViewModel();

    private final ViewListingDetailsViewModel detailsViewModel = new ViewListingDetailsViewModel();
    private final ViewListingDetailsController detailsController;

    private final ViewBookmarksViewModel bookmarksViewModel = new ViewBookmarksViewModel();
    private final ViewBookmarksController bookmarksController;

    private final ProfileViewModel profileViewModel = new ProfileViewModel();
    private final ProfileController profileController;

    private final ChatViewModel chatViewModel = new ChatViewModel();
    private final ChatController chatController;
    private final ConversationsViewModel conversationsViewModel = new ConversationsViewModel();
    private final ConversationsController conversationsController;

    private final CreateListingView createListingView;
    private final BrowseView browseView;

    /**
     * Builds the app on the team's Supabase project, or on the offline demo if Supabase
     * can't be reached or offline mode is turned on.
     */
    public AppBuilder() {
        MarketplaceStore chosenStore = null;
        ImageUploadGateway uploads = null;
        if (!SupabaseSettings.offline()) {
            try {
                final SupabaseClient client = new SupabaseClient(SupabaseSettings.url(), SupabaseSettings.key(),
                        new JavaHttpTransport());
                final SupabaseMarketplaceDataAccessObject supabase = new SupabaseMarketplaceDataAccessObject(client);
                supabase.checkConnection();
                chosenStore = supabase;
                uploads = new SupabaseImageUploadGateway(client);
            }
            catch (IOException | IllegalArgumentException exception) {
                LOGGER.log(Level.WARNING, "Couldn't reach Supabase, so the offline demo is running instead.",
                        exception);
            }
        }
        if (chosenStore == null) {
            final InMemoryMarketplaceDataAccessObject demo = new InMemoryMarketplaceDataAccessObject();
            DemoData.load(demo);
            chosenStore = demo;
            uploads = new LocalImageUploadGateway(Path.of(System.getProperty("java.io.tmpdir"),
                    "uoft-marketplace-photos", UUID.randomUUID().toString()));
        }
        store = chosenStore;
        online = store instanceof SupabaseMarketplaceDataAccessObject;

        final ViewListingDetailsInputBoundary details = new ViewListingDetailsInteractor(store,
                new ViewListingDetailsPresenter(detailsViewModel, viewManagerModel));
        detailsController = new ViewListingDetailsController(input -> background.run(() -> details.execute(input)));
        final ViewBookmarksInputBoundary bookmarks = new ViewBookmarksInteractor(store,
                new ViewBookmarksPresenter(bookmarksViewModel, viewManagerModel));
        bookmarksController = new ViewBookmarksController(() -> background.run(bookmarks::execute));

        // Chat, by Tony Lin.
        final ChatPresenter chatPresenter = new ChatPresenter(chatViewModel, viewManagerModel);
        final OpenConversationInputBoundary openChat = new OpenConversationInteractor(store, chatPresenter);
        final SendMessageInputBoundary sendMessage = new SendMessageInteractor(store, chatPresenter);
        chatController = new ChatController(input -> background.run(() -> openChat.execute(input)),
                input -> background.run(() -> sendMessage.execute(input)));
        final ViewConversationsInputBoundary inbox = new ViewConversationsInteractor(store,
                new ConversationsPresenter(conversationsViewModel, viewManagerModel));
        conversationsController = new ConversationsController(() -> background.run(inbox::execute));

        final MarketplaceProfileRepository profiles = new MarketplaceProfileRepository(store);
        final ProfilePresenter profilePresenter = new ProfilePresenter(profileViewModel);
        profileController = new ProfileController(
                background.viewProfile(new ViewProfileInteractor(profiles, profiles, profilePresenter)),
                background.editProfile(new EditProfileInteractor(profiles, profiles, profiles, profilePresenter)));

        final SearchListingsViewModel searchViewModel = new SearchListingsViewModel();
        final SearchListingsInputBoundary search = new SearchListingsInteractor(store,
                new SearchListingsPresenter(searchViewModel));
        final SearchListingsController searchController = new SearchListingsController(
                input -> background.run(() -> search.execute(input)));
        browseView = new BrowseView(searchViewModel, searchController, detailsController::execute);

        // Publishing already runs in the background from its own screen.
        final CreateListingViewModel createViewModel = new CreateListingViewModel();
        final CreateListingController createController = new CreateListingController(
                new CreateListingInteractor(store, uploads, new CreateListingPresenter(createViewModel)));
        createListingView = new CreateListingView(createController, createViewModel,
                () -> viewManagerModel.setActiveView(ViewNames.BROWSE), detailsController::execute);
    }

    /**
     * Creates the main window.
     *
     * @return the window, not yet visible
     */
    public JFrame build() {
        final LogoutInputBoundary logout = new LogoutInteractor(store,
                new LogoutPresenter(sessionViewModel, viewManagerModel));
        final LogoutController logoutController = new LogoutController(() -> background.run(logout::execute));
        final NavBar navBar = new NavBar(sessionViewModel, new NavBar.Actions(
                () -> viewManagerModel.setActiveView(ViewNames.BROWSE),
                () -> viewManagerModel.setActiveView(ViewNames.CREATE_LISTING),
                bookmarksController::execute,
                conversationsController::execute,
                this::openOwnProfile,
                () -> {
                    createListingView.reset();
                    logoutController.execute();
                }));
        final ViewManager viewManager = new ViewManager(viewManagerModel, navBar);

        final LoginViewModel loginViewModel = new LoginViewModel();
        viewManager.addScreen(ViewNames.LOGIN, new LoginView(loginViewModel,
                new LoginController(new LoginInteractor(store,
                        new LoginPresenter(loginViewModel, sessionViewModel, viewManagerModel))),
                viewManagerModel));

        final SignupViewModel signupViewModel = new SignupViewModel();
        viewManager.addScreen(ViewNames.SIGNUP, new SignupView(signupViewModel,
                new SignupController(new SignupInteractor(store,
                        new SignupPresenter(signupViewModel, sessionViewModel, viewManagerModel))),
                viewManagerModel));

        viewManager.addScreen(ViewNames.BROWSE, browseView);
        viewManager.onShow(ViewNames.BROWSE, browseView::refresh);
        viewManager.addScreen(ViewNames.CREATE_LISTING, createListingView);

        final BookmarkListingViewModel bookmarkViewModel = new BookmarkListingViewModel();
        final BookmarkListingInputBoundary bookmark = new BookmarkListingInteractor(store,
                new BookmarkListingPresenter(bookmarkViewModel, detailsViewModel));
        final BookmarkListingController bookmarkController = new BookmarkListingController(
                input -> background.run(() -> bookmark.execute(input)));
        viewManager.addScreen(ViewNames.LISTING_DETAILS, new ListingDetailsView(detailsViewModel,
                bookmarkViewModel, bookmarkController, this::goBack, this::openProfile,
                new ListingDetailsView.ChatActions(chatController::messageSeller, sessionViewModel::getUsername)));
        viewManager.addScreen(ViewNames.MESSAGES, new MessagesView(conversationsViewModel, chatController::open,
                () -> viewManagerModel.setActiveView(ViewNames.BROWSE)));
        viewManager.addScreen(ViewNames.CHAT, new ChatView(chatViewModel, chatController, this::leaveChat,
                detailsController::execute));

        viewManager.addScreen(ViewNames.BOOKMARKS, new BookmarksView(bookmarksViewModel,
                detailsController::execute, () -> viewManagerModel.setActiveView(ViewNames.BROWSE)));

        final ProfilePanel profilePanel = new ProfilePanel(profileViewModel, profileController);
        profilePanel.setListingOpener(id -> detailsController.execute(Integer.parseInt(id)));
        viewManager.addScreen(ViewNames.PROFILE, profilePanel);

        String title = "UofT Marketplace";
        if (!online) {
            title += " (offline demo)";
        }
        final JFrame frame = new JFrame(title);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setContentPane(viewManager);
        frame.setSize(WIDTH, HEIGHT);
        frame.setMinimumSize(new Dimension(MIN_WIDTH, MIN_HEIGHT));
        frame.setLocationRelativeTo(null);
        viewManagerModel.setActiveView(ViewNames.LOGIN);
        return frame;
    }

    private void openOwnProfile() {
        profileController.myProfile();
        viewManagerModel.setActiveView(ViewNames.PROFILE);
    }

    private void openProfile(String username) {
        profileController.viewProfile(username);
        viewManagerModel.setActiveView(ViewNames.PROFILE);
    }

    private void leaveChat() {
        if (ViewNames.LISTING_DETAILS.equals(viewManagerModel.getPreviousView())) {
            viewManagerModel.setActiveView(ViewNames.LISTING_DETAILS);
        }
        else {
            conversationsController.execute();
        }
    }

    private void goBack() {
        String previous = viewManagerModel.getPreviousView();
        if (previous.isEmpty() || ViewNames.LISTING_DETAILS.equals(previous)
                || ViewNames.CREATE_LISTING.equals(previous)) {
            previous = ViewNames.BROWSE;
        }
        if (ViewNames.CHAT.equals(previous)) {
            leaveChat();
            return;
        }
        if (ViewNames.BOOKMARKS.equals(previous)) {
            // Refresh, in case the listing was just unsaved.
            bookmarksController.execute();
        }
        else {
            viewManagerModel.setActiveView(previous);
        }
    }
}
