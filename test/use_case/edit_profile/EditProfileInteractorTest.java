package use_case.edit_profile;

import Entities.User;
import Entities.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for Use Case 4, Edit Profile.
 *
 * @author Tony Lin
 */
final class EditProfileInteractorTest {
    private FakeProfiles profiles;
    private RecordingPresenter presenter;
    private EditProfileInteractor interactor;

    @BeforeEach
    void setUp() {
        profiles = new FakeProfiles();
        profiles.users.put("tony", new User("Tony", "Lin", "tony", "tony@utoronto.ca", null, "", "UofT student",
                "St. George"));
        profiles.users.put("other", new User("Other", "Student", "other", "other@utoronto.ca", null, "", "Books",
                "Scarborough"));
        presenter = new RecordingPresenter();
        interactor = new EditProfileInteractor(profiles, presenter);
    }

    @Test
    void editOpensTheFormWithTheCurrentInformation() {
        interactor.startEditing("tony");

        assertNotNull(presenter.editView);
        assertEquals("Tony Lin", presenter.editView.getDisplayName());
        assertEquals("UofT student", presenter.editView.getBio());
        assertEquals("St. George", presenter.editView.getCampus());
    }

    @Test
    void saveUpdatesEveryEditableFieldAndPresentsTheUpdatedProfile() {
        interactor.execute(new EditProfileInputData("tony", "  New  Name  ", "new.png", " New bio ", "Mississauga"));

        User tony = profiles.users.get("tony");
        assertEquals("New", tony.getFirstName());
        assertEquals("Name", tony.getLastName());
        assertEquals("new.png", tony.getProfileImage());
        assertEquals("New bio", tony.getBio());
        assertEquals("Mississauga", tony.getCampus());
        assertEquals("tony@utoronto.ca", tony.getEmail());
        assertEquals("New Name", presenter.saved.getDisplayName());
        assertNull(presenter.error);
    }

    @Test
    void cancelLeavesTheProfileUnchanged() {
        UserProfile before = profiles.users.get("tony").getProfile();
        interactor.startEditing("tony");
        interactor.cancel("tony");

        assertSame(before, profiles.users.get("tony").getProfile());
        assertEquals("Tony Lin", presenter.cancelled.getDisplayName());
        assertEquals(0, profiles.updates);
    }

    @Test
    void emptyDisplayNameShowsAnErrorAndSavesNothing() {
        interactor.execute(new EditProfileInputData("tony", "  ", "", "", "St. George"));
        assertEquals("Display name can't be empty.", presenter.error);
        assertEquals(0, profiles.updates);
    }

    @Test
    void invalidInputIsRejected() {
        String[][] invalid = {
            {"x".repeat(81), "", "", "St. George"},
            {"Tony", "", "x".repeat(1001), "St. George"},
            {"Tony", "x".repeat(2049), "", "St. George"},
            {"Tony", "", "", "Unknown campus"},
            {null, "", "", "St. George"},
            {"Tony", "", "", null},
        };
        for (String[] values : invalid) {
            presenter.error = null;
            interactor.execute(new EditProfileInputData("tony", values[0], values[1], values[2], values[3]));
            assertNotNull(presenter.error);
        }
        assertEquals(0, profiles.updates);
        assertNull(presenter.saved);
    }

    @Test
    void limitsAndOptionalFieldsAreAccepted() {
        interactor.execute(new EditProfileInputData("tony", "x".repeat(80), null, "x".repeat(1000), "St. George"));
        assertEquals(80, presenter.saved.getDisplayName().length());
        assertEquals("", presenter.saved.getProfileImage());
    }

    @Test
    void anotherAccountCannotBeEdited() {
        UserProfile before = profiles.users.get("other").getProfile();

        interactor.startEditing("other");
        assertTrue(presenter.error.contains("own profile"));
        interactor.execute(new EditProfileInputData("other", "Hacked", "", "", "St. George"));
        interactor.cancel("other");

        assertSame(before, profiles.users.get("other").getProfile());
        assertEquals(0, profiles.updates);
    }

    @Test
    void loggedOutUsersCannotEdit() {
        profiles.current = null;
        interactor.startEditing("tony");
        assertEquals("Log in to edit your profile.", presenter.error);
        interactor.execute(new EditProfileInputData("tony", "Changed", "", "", "St. George"));
        assertEquals(0, profiles.updates);
    }

    @Test
    void staleFormIsRejectedAfterTheSessionChanges() {
        interactor.startEditing("tony");
        profiles.current = "other";
        interactor.execute(new EditProfileInputData("tony", "Changed", "", "", "St. George"));

        assertEquals("You can only edit your own profile.", presenter.error);
        assertEquals("Tony", profiles.users.get("tony").getFirstName());
    }

    @Test
    void deletedAccountIsNotRecreated() {
        profiles.accountGone = true;
        interactor.execute(new EditProfileInputData("tony", "New", "", "", "St. George"));
        assertEquals("This user is no longer available", presenter.error);
        assertNull(presenter.saved);
    }

    @Test
    void storageFailureNeverReportsSuccess() {
        profiles.saveFails = true;
        interactor.execute(new EditProfileInputData("tony", "New", "", "", "St. George"));
        assertTrue(presenter.error.startsWith("Unable to save profile"));
        assertNull(presenter.saved);
    }

    @Test
    void loadFailureShowsRetryMessage() {
        profiles.offline = true;
        interactor.startEditing("tony");
        assertEquals("Unable to load profile. Please try again.", presenter.error);
    }

    @Test
    void nullRequestGetsAUsefulError() {
        interactor.execute(null);
        assertEquals("Provide profile details.", presenter.error);
    }

    /** Stands in for the Supabase DAO. */
    private static final class FakeProfiles implements EditProfileDataAccessInterface {
        private final Map<String, User> users = new HashMap<>();
        private String current = "tony";
        private boolean offline;
        private boolean saveFails;
        private boolean accountGone;
        private int updates;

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
            if (saveFails) {
                throw new IOException("offline");
            }
            if (accountGone) {
                return false;
            }
            users.get(username).setProfile(profile);
            updates++;
            return true;
        }
    }

    /** Remembers what the interactor presented. */
    private static final class RecordingPresenter implements EditProfileOutputBoundary {
        private EditProfileOutputData editView;
        private EditProfileOutputData saved;
        private EditProfileOutputData cancelled;
        private String error;

        @Override
        public void prepareEditView(EditProfileOutputData outputData) {
            editView = outputData;
        }

        @Override
        public void prepareSuccessView(EditProfileOutputData outputData) {
            saved = outputData;
        }

        @Override
        public void prepareCancelView(EditProfileOutputData outputData) {
            cancelled = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
