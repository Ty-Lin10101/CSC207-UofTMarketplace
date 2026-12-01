package app;

import Entities.Listing;
import Entities.User;
import data_access.InMemoryMarketplaceDataAccessObject;
import data_access.LocalImageUploadGateway;
import data_access.LocalListingDraftStore;
import data_access.deleteListing.InMemoryDeleteListingDataAccessObject;
import interface_adapter.ViewListingDetails.ViewListingDetailsController;
import interface_adapter.ViewListingDetails.ViewListingDetailsPresenter;
import interface_adapter.ViewListingDetails.ViewListingDetailsViewModel;
import interface_adapter.bookmark_listing.BookmarkListingController;
import interface_adapter.bookmark_listing.BookmarkListingPresenter;
import interface_adapter.bookmark_listing.BookmarkListingViewModel;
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
import use_case.create_listing.CreateListingInteractor;
import use_case.deleteListing.DeleteListingInteractor;
import use_case.edit_profile.EditProfileInteractor;
import use_case.listing_drafts.ListingDraft;
import use_case.listing_drafts.ListingDraftInteractor;
import use_case.login.LoginInteractor;
import use_case.searchListings.searchListingsInteractor;
import use_case.signup.SignupInteractor;
import use_case.view_bookmarks.ViewBookmarksInteractor;
import use_case.view_profile.ViewProfileInteractor;
import view.CreateListingView;
import view.ListingDraftsView;
import view.LoginView;
import view.ProfileView;
import view.PublishedListingView;
import view.SignupView;
import view.ViewBookmarksView;
import view.searchListingsView;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("UofT Marketplace");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new Marketplace());
            frame.setMinimumSize(new Dimension(780, 650));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    static final class Marketplace extends JPanel {
        private final InMemoryMarketplaceDataAccessObject store;
        private final LocalImageUploadGateway images = new LocalImageUploadGateway(
                Path.of(System.getProperty("java.io.tmpdir"), "uoft-marketplace-photos", UUID.randomUUID().toString()));
        private final ListingDraftViewModel draftModel = new ListingDraftViewModel();
        private final ListingDraftController drafts;

        Marketplace() {
            this(Path.of(System.getProperty("user.home"), ".uoft-marketplace", "demo-drafts"));
        }

        Marketplace(Path draftDirectory) {
            super(new BorderLayout(6, 8));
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

        private void display(JPanel header, JPanel content) {
            removeAll();
            if (header != null) {
                add(header, BorderLayout.NORTH);
            }
            add(content, BorderLayout.CENTER);
            revalidate();
            repaint();
        }

        private JPanel backBar() {
            JPanel bar = new JPanel();
            bar.add(button("Back to marketplace", this::showHome));
            return bar;
        }

        private void showHome() {
            JPanel bar = new JPanel();
            if (store.getCurrentUsername() == null) {
                bar.add(button("Sign up", this::signup));
                bar.add(button("Log in", () -> login(this::showHome)));
            } else {
                bar.add(new JLabel("Signed in as " + store.getCurrentUsername()));
                bar.add(button("Create Listing", () -> createListing(null)));
                bar.add(button("My Drafts", this::showDrafts));
                bar.add(button("My bookmarks", this::bookmarks));
                bar.add(button("My profile", () -> profile(store.getCurrentUsername())));
                bar.add(button("Log out", () -> {
                    store.setCurrentUsername(null);
                    showHome();
                }));
            }

            searchListingsView searchView = new searchListingsView(this::details);
            searchListingsViewModel searchViewModel = new searchListingsViewModel();
            searchListingsPresenter searchPresenter = new searchListingsPresenter(searchViewModel);
            searchListingsController searchController = new searchListingsController(
                    new searchListingsInteractor(
                            store,
                            searchPresenter));
            searchView.connect(searchController, searchViewModel);
            display(bar, searchView);
        }

        private void login(Runnable afterLogin) {
            LoginViewModel model = new LoginViewModel();
            LoginController controller = new LoginController(
                    new LoginInteractor(store, new LoginPresenter(model)));
            LoginView view = new LoginView(model, controller);
            model.addPropertyChangeListener(event -> {
                if (model.getState().getErrorMessage() == null) {
                    afterLogin.run();
                }
            });
            display(backBar(), view);
        }

        private void signup() {
            SignupViewModel model = new SignupViewModel();
            SignupPresenter presenter = new SignupPresenter(model, new LoginViewModel());
            SignupView view = new SignupView(model, new SignupController(
                    new SignupInteractor(store, presenter)));
            model.addPropertyChangeListener(event -> {
                if (model.getState().getErrorMessage() == null) {
                    showHome();
                }
            });
            display(backBar(), view);
        }

        private void showDrafts() {
            drafts.list();
            display(null, new ListingDraftsView(draftModel, this::createListing,
                    id -> drafts.publish(id, store, images), this::showHome));
        }

        private void createListing(ListingDraft draft) {
            CreateListingViewModel model = new CreateListingViewModel();
            CreateListingController controller = new CreateListingController(new CreateListingInteractor(
                    store, images, new CreateListingPresenter(model)));
            CreateListingView view = new CreateListingView(controller, model,
                    draft == null ? this::showHome : this::showDrafts,
                    result -> details(result.getListingId()));
            view.enableDraftSaving(draft, form -> {
                UUID id = draft == null ? null : draft.getId();
                if (drafts.save(id, form) != null) {
                    showDrafts();
                } else {
                    view.showDraftError(draftModel.getMessage());
                }
            });
            display(null, view);
        }

        private void details(int id) {
            ViewListingDetailsViewModel model = new ViewListingDetailsViewModel();
            new ViewListingDetailsController(new ViewListingDetailsInteractor(
                    new ViewListingDetailsPresenter(model), store)).execute(id);
            if (model.getErrorMessage() != null) {
                JPanel error = new JPanel();
                error.add(new JLabel(model.getErrorMessage()));
                display(backBar(), error);
                return;
            }

            PublishedListingView item = new PublishedListingView(this::showHome);
            item.setListing(model);
            Listing listing = store.getListingByID(id);
            if (listing == null) {
                JPanel error = new JPanel();
                error.add(new JLabel("This listing is no longer available."));
                display(backBar(), error);
                return;
            }
            JPanel navigation = new JPanel();
            navigation.add(button("Seller profile", () -> profile(listing.getSeller().getUsername())));
            if (store.getCurrentUser().isPresent()) {
                BookmarkListingViewModel bookmark = new BookmarkListingViewModel();
                bookmark.setBookmarked(store.getCurrentUser().get().getBookmarks().contains(listing));
                BookmarkListingController toggle = new BookmarkListingController(new BookmarkListingInteractor(
                        store, new BookmarkListingPresenter(bookmark)));
                navigation.add(new view.BookmarkListingView(id, toggle, bookmark));
                navigation.add(button("My bookmarks", this::bookmarks));
            } else {
                navigation.add(button("Log in to bookmark", () -> login(() -> details(id))));
            }
            JPanel actions = new JPanel(new BorderLayout());
            actions.add(navigation, BorderLayout.WEST);
            if (store.getCurrentUser().isPresent()
                    && listing.getSeller() != null
                    && store.getCurrentUser().get().getUsername()
                    .equals(listing.getSeller().getUsername())) {
                DeleteListingViewModel deleteModel = new DeleteListingViewModel();
                DeleteListingController deleteController = new DeleteListingController(new DeleteListingInteractor(
                        new InMemoryDeleteListingDataAccessObject(store), store,
                        new DeleteListingPresenter(deleteModel)));
                actions.add(new view.deleteListingView(id, deleteController, deleteModel, () -> {
                    images.discardImages(listing.getImageGallery());
                    showHome();
                }), BorderLayout.EAST);
            }
            display(actions, item);
        }

        private void bookmarks() {
            ViewBookmarksViewModel model = new ViewBookmarksViewModel();
            ViewBookmarksController controller = new ViewBookmarksController(new ViewBookmarksInteractor(
                    store, new ViewBookmarksPresenter(model)));
            display(backBar(), new ViewBookmarksView(controller, model, this::details));
            controller.execute();
        }

        private void profile(String username) {
            ProfileViewModel model = new ProfileViewModel();
            ViewProfileController viewController = new ViewProfileController(
                    new ViewProfileInteractor(store, new ViewProfilePresenter(model)));
            EditProfileController editController = new EditProfileController(
                    new EditProfileInteractor(store, new EditProfilePresenter(model)));
            ProfileView view = new ProfileView(model, viewController, editController);
            viewController.execute(username);
            display(backBar(), view);
        }
    }
}
