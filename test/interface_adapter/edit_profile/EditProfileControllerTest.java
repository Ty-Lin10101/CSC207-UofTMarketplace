package interface_adapter.edit_profile;

import org.junit.jupiter.api.Test;
import use_case.edit_profile.EditProfileInputBoundary;
import use_case.edit_profile.EditProfileInputData;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link EditProfileController}.
 *
 * @author Tony Lin
 */
final class EditProfileControllerTest {
    @Test
    void startEditingPassesTheUsername() {
        RecordingInteractor interactor = new RecordingInteractor();
        new EditProfileController(interactor).startEditing("tony");
        assertEquals("tony", interactor.started);
    }

    @Test
    void savePacksTheFormIntoInputData() {
        RecordingInteractor interactor = new RecordingInteractor();
        new EditProfileController(interactor).execute("tony", "Tony Lin", "pic.png", "Hi", "Scarborough");

        assertEquals("tony", interactor.saved.getUsername());
        assertEquals("Tony Lin", interactor.saved.getDisplayName());
        assertEquals("pic.png", interactor.saved.getProfileImage());
        assertEquals("Hi", interactor.saved.getBio());
        assertEquals("Scarborough", interactor.saved.getCampus());
    }

    @Test
    void cancelPassesTheUsername() {
        RecordingInteractor interactor = new RecordingInteractor();
        new EditProfileController(interactor).cancel("tony");
        assertEquals("tony", interactor.cancelled);
    }

    /** Remembers what the controller asked for. */
    private static final class RecordingInteractor implements EditProfileInputBoundary {
        private String started;
        private EditProfileInputData saved;
        private String cancelled;

        @Override
        public void startEditing(String username) {
            started = username;
        }

        @Override
        public void execute(EditProfileInputData inputData) {
            saved = inputData;
        }

        @Override
        public void cancel(String username) {
            cancelled = username;
        }
    }
}
