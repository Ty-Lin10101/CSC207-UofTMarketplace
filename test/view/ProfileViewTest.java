package view;

import Entities.Listing;
import Entities.User;
import Entities.UserProfile;
import interface_adapter.edit_profile.EditProfileController;
import interface_adapter.edit_profile.EditProfilePresenter;
import interface_adapter.view_profile.ProfileViewModel;
import interface_adapter.view_profile.ViewProfileController;
import interface_adapter.view_profile.ViewProfilePresenter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.edit_profile.EditProfileDataAccessInterface;
import use_case.edit_profile.EditProfileInteractor;
import use_case.view_profile.ViewProfileDataAccessInterface;
import use_case.view_profile.ViewProfileInteractor;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Clicks through the profile screen with fake storage.
 *
 * @author Tony Lin
 */
final class ProfileViewTest {
    private final List<Integer> opened = new ArrayList<>();
    private Profiles store;
    private ProfileViewModel model;
    private ViewProfileController viewController;
    private ProfileView view;

    @BeforeEach
    void setUp() throws Exception {
        store = new Profiles();
        User tony = new User("Tony", "Lin", "tony", "tony@utoronto.ca", null, "", "Hi", "St. George");
        Listing lamp = new Listing();
        lamp.setId(42);
        lamp.setName("Desk lamp");
        lamp.setPrice(12.5);
        lamp.setSeller(tony);
        lamp.setStatus(Listing.Status.Active);
        tony.addListing(lamp);
        store.users.put("tony", tony);
        store.users.put("other", new User("Other", "Student", "other", "other@utoronto.ca", null, "", "",
                "Scarborough"));
        onSwing(() -> {
            model = new ProfileViewModel();
            viewController = new ViewProfileController(
                    new ViewProfileInteractor(store, new ViewProfilePresenter(model)));
            view = new ProfileView(model, viewController,
                    new EditProfileController(new EditProfileInteractor(store, new EditProfilePresenter(model))),
                    opened::add);
            viewController.viewOwnProfile();
        });
    }

    @Test
    void showsTheProfile() throws Exception {
        onSwing(() -> {
            assertTrue(labels().contains("Tony Lin"));
            assertTrue(labels().contains("@tony  ·  St. George"));
            assertEquals("Hi", bio().getText());
            assertFalse(bio().isEditable());
        });
    }

    @Test
    void invalidSaveKeepsTheDraftAndStaysInEditMode() throws Exception {
        onSwing(() -> {
            button("Edit profile").doClick();
            nameField().setText(" ");
            button("Save").doClick();

            assertEquals(" ", nameField().getText());
            assertTrue(model.getState().isEditing());
            assertTrue(labels().contains("Display name can't be empty."));
        });
    }

    @Test
    void myProfileIsLockedWhileEditing() throws Exception {
        onSwing(() -> {
            button("Edit profile").doClick();
            assertFalse(button("My profile").isEnabled());
        });
    }

    @Test
    void cancelRestoresTheStoredProfile() throws Exception {
        onSwing(() -> {
            button("Edit profile").doClick();
            nameField().setText("Something else");
            button("Cancel").doClick();

            assertEquals("Tony Lin", nameField().getText());
            assertFalse(model.getState().isEditing());
        });
    }

    @Test
    void saveUpdatesTheAccountAndShowsSaved() throws Exception {
        onSwing(() -> {
            button("Edit profile").doClick();
            nameField().setText("Updated Name");
            bio().setText("New bio");
            button("Save").doClick();

            assertEquals("Updated", store.users.get("tony").getFirstName());
            assertEquals("New bio", store.users.get("tony").getBio());
            assertTrue(labels().contains("Profile saved."));
        });
    }

    @Test
    void otherPeoplesProfilesAreReadOnlyWithNoButtons() throws Exception {
        onSwing(() -> {
            viewController.execute("other");

            assertFalse(button("Edit profile").isEnabled());
            assertFalse(button("Edit profile").getParent().isVisible());
            assertFalse(button("My profile").isVisible());
            assertFalse(nameField().isEditable());
            assertEquals("No bio yet.", bio().getText());
        });
    }

    @Test
    void clickingAListingOpensIt() throws Exception {
        onSwing(() -> {
            JLabel title = label("Desk lamp");
            assertTrue(labels().contains("$12.50   \u203A"));
            Component row = title.getParent();
            for (java.awt.event.MouseListener listener : row.getMouseListeners()) {
                listener.mouseClicked(new MouseEvent(row, MouseEvent.MOUSE_CLICKED, 0, 0, 5, 5, 1, false));
            }
        });
        assertEquals(List.of(42), opened);
    }

    private JLabel label(String text) {
        for (Component component : descendants(view)) {
            if (component instanceof JLabel && text.equals(((JLabel) component).getText())) {
                return (JLabel) component;
            }
        }
        throw new AssertionError("Missing label: " + text);
    }

    private JButton button(String text) {
        for (Component component : descendants(view)) {
            if (component instanceof JButton && text.equals(((JButton) component).getText())) {
                return (JButton) component;
            }
        }
        throw new AssertionError("Missing button: " + text);
    }

    private JTextField nameField() {
        for (Component component : descendants(view)) {
            if (component instanceof JTextField) {
                return (JTextField) component;
            }
        }
        throw new AssertionError("Missing name field");
    }

    private JTextArea bio() {
        for (Component component : descendants(view)) {
            if (component instanceof JTextArea) {
                return (JTextArea) component;
            }
        }
        throw new AssertionError("Missing bio");
    }

    private List<String> labels() {
        List<String> texts = new ArrayList<>();
        for (Component component : descendants(view)) {
            if (component instanceof JLabel && component.isVisible()) {
                texts.add(((JLabel) component).getText());
            }
        }
        return texts;
    }

    private static List<Component> descendants(Container root) {
        List<Component> result = new ArrayList<>();
        for (Component child : root.getComponents()) {
            result.add(child);
            if (child instanceof Container) {
                result.addAll(descendants((Container) child));
            }
        }
        return result;
    }

    private static void onSwing(Runnable body) throws Exception {
        SwingUtilities.invokeAndWait(body);
    }

    /** Stands in for both Supabase profile DAOs; Tony is signed in. */
    private static final class Profiles implements ViewProfileDataAccessInterface, EditProfileDataAccessInterface {
        private final Map<String, User> users = new HashMap<>();

        @Override
        public User getUser(String username) {
            return users.get(username);
        }

        @Override
        public String getCurrentUsername() {
            return "tony";
        }

        @Override
        public boolean updateProfile(String username, UserProfile profile) {
            users.get(username).setProfile(profile);
            return true;
        }
    }
}
