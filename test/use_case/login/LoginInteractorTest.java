package use_case.login;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryMarketplaceDataAccessObject;
import entity.UserBuilder;

class LoginInteractorTest {
    private InMemoryMarketplaceDataAccessObject store;
    private Recorder presenter;
    private LoginInteractor interactor;

    @BeforeEach
    void setUp() {
        store = new InMemoryMarketplaceDataAccessObject();
        store.save(new UserBuilder().firstName("Millie").username("millie").email("millie@mail.utoronto.ca")
                .password("Secret1!").build());
        presenter = new Recorder();
        interactor = new LoginInteractor(store, presenter);
    }

    @Test
    void correctPasswordSignsIn() {
        interactor.execute(new LoginInputData("  MILLIE@mail.utoronto.ca ", "Secret1!"));
        assertNull(presenter.error);
        assertEquals("millie", presenter.success.getUsername());
        assertEquals("Millie", presenter.success.getDisplayName());
        assertEquals("millie", store.getCurrentUsername());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameMessage() {
        interactor.execute(new LoginInputData("millie@mail.utoronto.ca", "wrong"));
        assertEquals("Incorrect email or password.", presenter.error);
        interactor.execute(new LoginInputData("nobody@mail.utoronto.ca", "Secret1!"));
        assertEquals("Incorrect email or password.", presenter.error);
        assertNull(store.getCurrentUsername());
    }

    @Test
    void blankOrNullFieldsAreRejected() {
        interactor.execute(new LoginInputData(null, "Secret1!"));
        assertEquals("Please enter your email.", presenter.error);
        interactor.execute(new LoginInputData("millie@mail.utoronto.ca", ""));
        assertEquals("Please enter a password.", presenter.error);
        interactor.execute(new LoginInputData("millie@mail.utoronto.ca", null));
        assertEquals("Please enter a password.", presenter.error);
    }

    @Test
    void displayNameFallsBackToUsername() {
        store.save(new UserBuilder().username("anon").email("anon@mail.utoronto.ca").password("Secret1!").build());
        interactor.execute(new LoginInputData("anon@mail.utoronto.ca", "Secret1!"));
        assertEquals("anon", presenter.success.getDisplayName());
    }

    /** Records what the interactor presented. */
    private static final class Recorder implements LoginOutputBoundary {
        private LoginOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(LoginOutputData outputData) {
            success = outputData;
            error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
