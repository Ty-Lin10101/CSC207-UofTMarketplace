package use_case.edit_profile;

import Entities.User;
import Entities.UserProfile;
import interface_adapter.edit_profile.EditProfileController;
import interface_adapter.edit_profile.EditProfilePresenter;
import interface_adapter.view_profile.ProfileState;
import interface_adapter.view_profile.ProfileViewModel;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Tests for Use Case 4, Edit Profile. Run main(); assertions don't depend on -ea.
 *
 * @author Tony Lin
 */
public final class EditProfileInteractorTest {
    private static int passed;

    private EditProfileInteractorTest() {
    }

    public static void main(String[] args) {
        test("edit opens the form with the current information", () -> {
            Fixture f = new Fixture();
            f.controller.startEditing("tony");
            ProfileState s = f.model.getState();
            check(s.isEditing() && s.isOwnProfile() && s.getDisplayName().equals("Tony Lin"));
            check(s.getCampus().equals("St. George"));
        });
        test("save updates every editable field and presents the updated profile", () -> {
            Fixture f = new Fixture();
            f.controller.startEditing("tony");
            f.controller.execute("tony", "  New  Name  ", "new.png", " New bio ", "Mississauga");
            User tony = f.store.users.get("tony");
            check(tony.getFirstName().equals("New") && tony.getLastName().equals("Name"));
            check(tony.getProfileImage().equals("new.png") && tony.getBio().equals("New bio"));
            check(tony.getCampus().equals("Mississauga") && tony.getEmail().equals("tony@utoronto.ca"));
            check(!f.model.getState().isEditing() && f.model.getState().getMessage().equals("Profile saved."));
            check(f.model.getState().getDisplayName().equals("New Name"));
        });
        test("3a: cancel leaves the profile unchanged", () -> {
            Fixture f = new Fixture();
            UserProfile before = f.store.users.get("tony").getProfile();
            f.controller.startEditing("tony");
            f.controller.cancel("tony");
            check(!f.model.getState().isEditing());
            check(f.store.users.get("tony").getProfile() == before);
        });
        test("4a: invalid input shows an error, saves nothing and stays in edit", () -> {
            String[][] invalid = {{" ", "", "", "St. George"}, {"x".repeat(81), "", "", "St. George"},
                {"Tony", "", "x".repeat(1001), "St. George"}, {"Tony", "", "", "Unknown"},
                {"Tony", "x".repeat(2049), "", "St. George"}, {null, "", "", "St. George"},
                {"Tony", "", "", null}};
            for (String[] values : invalid) {
                Fixture f = new Fixture();
                f.controller.startEditing("tony");
                UserProfile before = f.store.users.get("tony").getProfile();
                f.controller.execute("tony", values[0], values[1], values[2], values[3]);
                check(f.store.users.get("tony").getProfile() == before);
                check(f.model.getState().isEditing() && !f.model.getState().getMessage().isEmpty());
            }
        });
        test("empty display name gets a clear error", () -> {
            Fixture f = new Fixture();
            f.controller.startEditing("tony");
            f.controller.execute("tony", "", "", "", "St. George");
            check(f.model.getState().getMessage().equals("Display name can't be empty."));
        });
        test("limits and optional fields are accepted", () -> {
            Fixture f = new Fixture();
            f.controller.execute("tony", "x".repeat(80), null, "x".repeat(1000), "St. George");
            check(f.model.getState().getDisplayName().length() == 80);
            check(f.model.getState().getProfileImage().isEmpty());
            f.controller.execute("tony", "Tony", "", null, "Scarborough");
            check(f.store.users.get("tony").getBio().isEmpty());
        });
        test("another account can't be edited, even with a forged request", () -> {
            Fixture f = new Fixture();
            UserProfile before = f.store.users.get("other").getProfile();
            f.controller.startEditing("other");
            check(f.model.getState().getMessage().contains("own profile"));
            f.controller.execute("other", "Hacked", "", "", "St. George");
            check(f.store.users.get("other").getProfile() == before);
            f.controller.cancel("other");
            check(f.model.getState().getMessage().contains("own profile"));
        });
        test("logged-out users can't edit", () -> {
            Fixture f = new Fixture();
            f.store.current = null;
            f.controller.startEditing("tony");
            check(f.model.getState().getMessage().contains("Log in"));
            f.controller.execute("tony", "Changed", "", "", "St. George");
            check(f.store.users.get("tony").getFirstName().equals("Tony"));
        });
        test("a stale form is rejected after the session changes", () -> {
            Fixture f = new Fixture();
            f.controller.startEditing("tony");
            f.store.current = "other";
            f.controller.execute("tony", "Changed", "", "", "St. George");
            check(f.model.getState().getMessage().contains("own profile"));
            check(f.store.users.get("tony").getFirstName().equals("Tony"));
        });
        test("a deleted account isn't recreated", () -> {
            Fixture f = new Fixture();
            ProfileViewModel model = new ProfileViewModel();
            EditProfileInteractor edit = new EditProfileInteractor(new Storage(f.store) {
                @Override
                public boolean updateProfile(String username, UserProfile profile) {
                    return false;
                }
            }, new EditProfilePresenter(model));
            edit.execute(new EditProfileInputData("tony", "New", "", "", "St. George"));
            check(model.getState().getMessage().equals("This user is no longer available"));
        });
        test("a storage failure keeps the form open and never reports success", () -> {
            Fixture f = new Fixture();
            ProfileViewModel model = new ProfileViewModel();
            EditProfileInteractor edit = new EditProfileInteractor(new Storage(f.store) {
                @Override
                public boolean updateProfile(String username, UserProfile profile) throws IOException {
                    throw new IOException("offline");
                }
            }, new EditProfilePresenter(model));
            edit.startEditing("tony");
            edit.execute(new EditProfileInputData("tony", "New", "", "", "St. George"));
            check(model.getState().getMessage().startsWith("Unable to save") && model.getState().isEditing());
            check(f.store.users.get("tony").getFirstName().equals("Tony"));
        });
        test("a null request gets a useful error", () -> {
            Fixture f = new Fixture();
            new EditProfileInteractor(f.store, new EditProfilePresenter(f.model)).execute(null);
            check(f.model.getState().getMessage().equals("Provide profile details."));
        });
        test("a database failure while loading shows a retry message", () -> {
            Fixture f = new Fixture();
            f.store.offline = true;
            f.controller.startEditing("tony");
            check(f.model.getState().getMessage().equals("Unable to load profile. Please try again."));
        });
        System.out.println("Passed " + passed + " Edit Profile tests.");
    }

    /** Stands in for the Supabase DAO. */
    static class FakeProfiles implements EditProfileDataAccessInterface {
        final Map<String, User> users = new HashMap<>();
        String current = "tony";
        boolean offline;

        @Override
        public User getUser(String username) throws IOException {
            if (offline) {
                throw new IOException("offline");
            }
            return users.get(username);
        }

        @Override
        public String getCurrentUsername() {
            return current;
        }

        @Override
        public boolean updateProfile(String username, UserProfile profile) throws IOException {
            User user = users.get(username);
            if (user == null) {
                return false;
            }
            user.setProfile(profile);
            return true;
        }
    }

    /** Delegates to the fake, so a test can replace one method. */
    private static class Storage extends FakeProfiles {
        private final FakeProfiles store;

        Storage(FakeProfiles store) {
            this.store = store;
        }

        @Override
        public User getUser(String username) throws IOException {
            return store.getUser(username);
        }

        @Override
        public String getCurrentUsername() {
            return store.getCurrentUsername();
        }
    }

    /** Tony (signed in) and another student. */
    private static final class Fixture {
        final FakeProfiles store = new FakeProfiles();
        final ProfileViewModel model = new ProfileViewModel();
        final EditProfileController controller;

        Fixture() {
            store.users.put("tony", new User("Tony", "Lin", "tony", "tony@utoronto.ca", null, "", "UofT student",
                    "St. George"));
            store.users.put("other", new User("Other", "Student", "other", "other@utoronto.ca", null, "", "Books",
                    "Scarborough"));
            controller = new EditProfileController(new EditProfileInteractor(store, new EditProfilePresenter(model)));
        }
    }

    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError("Expectation failed");
        }
    }

    private static void test(String name, Runnable body) {
        try {
            body.run();
            passed++;
            System.out.println("PASS " + name);
        }
        catch (RuntimeException | AssertionError error) {
            throw new AssertionError("FAIL " + name, error);
        }
    }
}
