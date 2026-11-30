package use_case.signup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryMarketplaceDataAccessObject;
import entity.User;
import entity.UserBuilder;

class SignupInteractorTest {
    private InMemoryMarketplaceDataAccessObject store;
    private Recorder presenter;
    private SignupInteractor interactor;

    @BeforeEach
    void setUp() {
        store = new InMemoryMarketplaceDataAccessObject();
        presenter = new Recorder();
        interactor = new SignupInteractor(store, presenter);
    }

    private static SignupInputData input(String username, String email, String password, String repeat) {
        return new SignupInputData("Tyler", "Lin", username, email, password, repeat, "St. George");
    }

    @Test
    void validSignupSavesHashedPasswordAndSignsIn() {
        interactor.execute(input("Tyler_L", " Tyler@Mail.UToronto.ca ", "Secret1!", "Secret1!"));
        assertNull(presenter.error);
        assertEquals("tyler_l", presenter.success.getUsername());
        assertEquals("tyler@mail.utoronto.ca", presenter.success.getEmail());
        assertEquals("Tyler", presenter.success.getDisplayName());
        final User saved = store.getUser("tyler_l");
        assertNotNull(saved);
        assertFalse("Secret1!".equals(saved.getPasswordHash()));
        assertTrue(saved.checkPassword("Secret1!"));
        assertEquals("tyler_l", store.getCurrentUsername());
    }

    @Test
    void missingOrNullFieldsAreRejectedWithoutCrashing() {
        interactor.execute(new SignupInputData(null, "Lin", "tyler", "t@mail.utoronto.ca", "Secret1!", "Secret1!",
                "St. George"));
        assertEquals("All fields are required.", presenter.error);
        interactor.execute(new SignupInputData("Tyler", "Lin", "tyler", "t@mail.utoronto.ca", "Secret1!",
                "Secret1!", "  "));
        assertEquals("All fields are required.", presenter.error);
        interactor.execute(input("tyler", "t@mail.utoronto.ca", null, null));
        assertEquals("Please set a password.", presenter.error);
    }

    @Test
    void nonUofTEmailIsRejected() {
        interactor.execute(input("tyler", "tyler@gmail.com", "Secret1!", "Secret1!"));
        assertTrue(presenter.error.contains("UofT email"));
    }

    @Test
    void invalidUsernamesAreRejected() {
        interactor.execute(input("ty ler", "t@mail.utoronto.ca", "Secret1!", "Secret1!"));
        assertTrue(presenter.error.contains("alphanumeric"));
        interactor.execute(input("___", "t@mail.utoronto.ca", "Secret1!", "Secret1!"));
        assertTrue(presenter.error.contains("only underscores"));
    }

    @Test
    void duplicateUsernameOrEmailIsRejected() {
        store.save(new UserBuilder().username("tyler").email("taken@mail.utoronto.ca").build());
        interactor.execute(input("TYLER", "new@mail.utoronto.ca", "Secret1!", "Secret1!"));
        assertEquals("Username is already taken.", presenter.error);
        interactor.execute(input("someone", "Taken@mail.utoronto.ca", "Secret1!", "Secret1!"));
        assertTrue(presenter.error.contains("already exists"));
    }

    @Test
    void passwordsMustMatchAndBeStrong() {
        interactor.execute(input("tyler", "t@utoronto.ca", "Secret1!", "Secret2!"));
        assertEquals("Passwords do not match.", presenter.error);
        for (String weak : new String[] {"Short1!", "nouppercase1!", "NOLOWERCASE1!", "NoDigits!!", "NoSymbol11"}) {
            interactor.execute(input("tyler", "t@utoronto.ca", weak, weak));
            assertTrue(presenter.error.startsWith("Password must be"), weak);
        }
        assertNull(store.getUser("tyler"));
    }

    /** Records what the interactor presented. */
    private static final class Recorder implements SignupOutputBoundary {
        private SignupOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(SignupOutputData outputData) {
            success = outputData;
            error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
