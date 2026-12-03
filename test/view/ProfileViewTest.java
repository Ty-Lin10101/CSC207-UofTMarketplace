package view;

import Entities.User;
import Entities.UserProfile;
import interface_adapter.edit_profile.EditProfileController;
import interface_adapter.edit_profile.EditProfilePresenter;
import interface_adapter.view_profile.ProfileViewModel;
import interface_adapter.view_profile.ViewProfileController;
import interface_adapter.view_profile.ViewProfilePresenter;
import use_case.edit_profile.EditProfileDataAccessInterface;
import use_case.edit_profile.EditProfileInteractor;
import use_case.view_profile.ViewProfileDataAccessInterface;
import use_case.view_profile.ViewProfileInteractor;

import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Clicks through the profile screen: an invalid save keeps the draft, cancel restores the
 * stored profile, save works, and other people's profiles are read-only.
 *
 * @author Tony Lin
 */
public final class ProfileViewTest {
    private ProfileViewTest() {
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(ProfileViewTest::run);
        System.out.println("PASS profile screen keeps drafts, cancels, saves and is read-only for others");
    }

    private static void run() {
        Profiles store = new Profiles();
        store.users.put("tony", new User("Tony", "Lin", "tony", "tony@utoronto.ca", null, "", "", "St. George"));
        store.users.put("other", new User("Other", "Student", "other", "other@utoronto.ca", null, "", "",
                "Scarborough"));
        ProfileViewModel model = new ProfileViewModel();
        ViewProfileController viewController = new ViewProfileController(
                new ViewProfileInteractor(store, new ViewProfilePresenter(model)));
        ProfileView view = new ProfileView(model, viewController,
                new EditProfileController(new EditProfileInteractor(store, new EditProfilePresenter(model))));

        viewController.viewOwnProfile();
        button(view, "Edit profile").doClick();
        JTextField name = fields(view).stream().filter(field -> "Tony Lin".equals(field.getText()))
                .findFirst().orElseThrow();
        name.setText(" ");
        button(view, "Save").doClick();
        check(" ".equals(name.getText()) && model.getState().isEditing(), "Invalid draft was cleared");
        check(!button(view, "My profile").isEnabled(), "Navigation should be locked while editing");
        button(view, "Cancel").doClick();
        check("Tony Lin".equals(name.getText()), "Cancel didn't restore the stored name");
        button(view, "Edit profile").doClick();
        name.setText("Updated in Swing");
        button(view, "Save").doClick();
        check("Updated".equals(store.users.get("tony").getFirstName()), "Save didn't update the account");
        viewController.execute("other");
        check(!button(view, "Edit profile").isEnabled() && !name.isEditable(), "Other profile should be read-only");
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

    private static JButton button(Container root, String text) {
        for (Component component : descendants(root)) {
            if (component instanceof JButton && text.equals(((JButton) component).getText())) {
                return (JButton) component;
            }
        }
        throw new AssertionError("Missing button: " + text);
    }

    private static List<JTextField> fields(Container root) {
        List<JTextField> result = new ArrayList<>();
        for (Component component : descendants(root)) {
            if (component instanceof JTextField) {
                result.add((JTextField) component);
            }
        }
        return result;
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

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
