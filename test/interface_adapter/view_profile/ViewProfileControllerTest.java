package interface_adapter.view_profile;

import org.junit.jupiter.api.Test;
import use_case.view_profile.ViewProfileInputBoundary;
import use_case.view_profile.ViewProfileInputData;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link ViewProfileController}.
 *
 * @author Tony Lin
 */
final class ViewProfileControllerTest {
    @Test
    void passesTheChosenUsernameToTheInteractor() {
        RecordingInteractor interactor = new RecordingInteractor();
        new ViewProfileController(interactor).execute("seller");
        assertEquals("seller", interactor.input.getUsername());
    }

    @Test
    void myProfileAsksForTheOwnProfile() {
        RecordingInteractor interactor = new RecordingInteractor();
        new ViewProfileController(interactor).viewOwnProfile();
        assertTrue(interactor.ownProfileRequested);
    }

    /** Remembers what the controller asked for. */
    private static final class RecordingInteractor implements ViewProfileInputBoundary {
        private ViewProfileInputData input;
        private boolean ownProfileRequested;

        @Override
        public void execute(ViewProfileInputData inputData) {
            input = inputData;
        }

        @Override
        public void viewOwnProfile() {
            ownProfileRequested = true;
        }
    }
}
