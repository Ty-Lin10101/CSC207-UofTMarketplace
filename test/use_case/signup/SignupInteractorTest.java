package use_case.signup;

import Entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for UC1, Sign Up.
 */
final class SignupInteractorTest {
    private static final String GOOD_PASSWORD = "StrongPass1!";

    private FakeAccounts accounts;
    private RecordingPresenter presenter;
    private SignupInteractor interactor;

    @BeforeEach
    void setUp() {
        accounts = new FakeAccounts();
        presenter = new RecordingPresenter();
        interactor = new SignupInteractor(accounts, presenter);
    }

    @Test
    void validSignupCreatesTheAccountAndSignsIn() {
        signUp("Tony", "Lin", "Tony_L", " Tony@Mail.UToronto.ca ", GOOD_PASSWORD, GOOD_PASSWORD, "St. George");

        assertNull(presenter.error);
        assertEquals("tony_l", presenter.output.getUsername());
        assertEquals("tony@mail.utoronto.ca", presenter.output.getEmail());
        assertEquals("tony_l", accounts.saved.getUsername());
        assertEquals("St. George", accounts.saved.getCampus());
        assertEquals(GOOD_PASSWORD, accounts.password);
        assertEquals("tony_l", accounts.current);
    }

    @Test
    void namesAndCampusAreTrimmed() {
        signUp("  Tony ", " Lin ", "tony", "tony@utoronto.ca", GOOD_PASSWORD, GOOD_PASSWORD, " Scarborough ");
        assertEquals("Tony", accounts.saved.getFirstName());
        assertEquals("Lin", accounts.saved.getLastName());
        assertEquals("Scarborough", accounts.saved.getCampus());
    }

    @Test
    void missingFieldsAreRejected() {
        String[][] missing = {
            {"", "Lin", "tony", "tony@utoronto.ca", "St. George"},
            {"Tony", " ", "tony", "tony@utoronto.ca", "St. George"},
            {"Tony", "Lin", null, "tony@utoronto.ca", "St. George"},
            {"Tony", "Lin", "tony", "", "St. George"},
            {"Tony", "Lin", "tony", "tony@utoronto.ca", ""},
            {"Tony", "Lin", "tony", "tony@utoronto.ca", "Select a campus..."},
        };
        for (String[] fields : missing) {
            presenter.error = null;
            signUp(fields[0], fields[1], fields[2], fields[3], GOOD_PASSWORD, GOOD_PASSWORD, fields[4]);
            assertEquals("All fields are required.", presenter.error);
        }
        assertNull(accounts.saved);
    }

    @Test
    void nameLongerThanEightyCharactersIsRejected() {
        signUp("x".repeat(40), "y".repeat(40), "tony", "tony@utoronto.ca", GOOD_PASSWORD, GOOD_PASSWORD, "St. George");
        assertEquals("Your profile name must be 80 characters or fewer.", presenter.error);
    }

    @Test
    void nonUofTEmailIsRejected() {
        signUp("Tony", "Lin", "tony", "tony@gmail.com", GOOD_PASSWORD, GOOD_PASSWORD, "St. George");
        assertTrue(presenter.error.startsWith("Please enter a valid UofT email"));
    }

    @Test
    void bothUofTEmailDomainsAreAccepted() {
        signUp("Tony", "Lin", "tony", "tony@utoronto.ca", GOOD_PASSWORD, GOOD_PASSWORD, "St. George");
        assertNull(presenter.error);
        signUp("Ada", "L", "ada", "ada@mail.utoronto.ca", GOOD_PASSWORD, GOOD_PASSWORD, "St. George");
        assertNull(presenter.error);
    }

    @Test
    void usernameWithSymbolsIsRejected() {
        signUp("Tony", "Lin", "tony lin!", "tony@utoronto.ca", GOOD_PASSWORD, GOOD_PASSWORD, "St. George");
        assertEquals("Username must contain only alphanumeric characters or underscores.", presenter.error);
    }

    @Test
    void usernameOfOnlyUnderscoresIsRejected() {
        signUp("Tony", "Lin", "___", "tony@utoronto.ca", GOOD_PASSWORD, GOOD_PASSWORD, "St. George");
        assertEquals("Username cannot contain only underscores.", presenter.error);
    }

    @Test
    void takenUsernameIsRejected() {
        accounts.usernames.add("tony");
        signUp("Tony", "Lin", "TONY", "tony@utoronto.ca", GOOD_PASSWORD, GOOD_PASSWORD, "St. George");
        assertEquals("Username is already taken.", presenter.error);
    }

    @Test
    void takenEmailIsRejected() {
        accounts.emails.add("tony@utoronto.ca");
        signUp("Tony", "Lin", "tony", "tony@utoronto.ca", GOOD_PASSWORD, GOOD_PASSWORD, "St. George");
        assertEquals("An account with this UofT email already exists.", presenter.error);
    }

    @Test
    void failedAvailabilityCheckAsksToRetry() {
        accounts.offline = true;
        signUp("Tony", "Lin", "tony", "tony@utoronto.ca", GOOD_PASSWORD, GOOD_PASSWORD, "St. George");
        assertEquals("Unable to verify your account details. Please try again.", presenter.error);
    }

    @Test
    void missingPasswordIsRejected() {
        signUp("Tony", "Lin", "tony", "tony@utoronto.ca", null, null, "St. George");
        assertEquals("Please set a password.", presenter.error);
    }

    @Test
    void mismatchedPasswordsAreRejected() {
        signUp("Tony", "Lin", "tony", "tony@utoronto.ca", GOOD_PASSWORD, "StrongPass2!", "St. George");
        assertEquals("Passwords do not match.", presenter.error);
    }

    @Test
    void weakPasswordsAreRejected() {
        for (String weak : new String[] {"Sh0rt!", "alllower1!", "ALLUPPER1!", "NoDigits!!", "NoSymbol12"}) {
            presenter.error = null;
            signUp("Tony", "Lin", "tony", "tony@utoronto.ca", weak, weak, "St. George");
            assertTrue(presenter.error.startsWith("Password must be at least 8 characters"), weak);
        }
        assertNull(accounts.saved);
    }

    @Test
    void storageFailureShowsItsMessage() {
        accounts.createFails = true;
        signUp("Tony", "Lin", "tony", "tony@utoronto.ca", GOOD_PASSWORD, GOOD_PASSWORD, "St. George");
        assertEquals("Supabase is down", presenter.error);
        assertNull(presenter.output);
    }

    @Test
    void defaultCreateAccountSavesAndSignsIn() throws IOException {
        SimpleAccounts simple = new SimpleAccounts();
        User user = new User("A", "B", "ab", "ab@utoronto.ca", null, "", "", "St. George");
        simple.createAccount(user, GOOD_PASSWORD);
        assertEquals(user, simple.saved);
        assertEquals("ab", simple.current);
    }

    private void signUp(String first, String last, String username, String email, String password,
                        String repeat, String campus) {
        interactor.execute(new SignupInputData(first, last, username, email, password, repeat, campus));
    }

    /** Stands in for the Supabase signup DAO. */
    private static final class FakeAccounts implements SignupUserDataAccessInterface {
        private final Set<String> usernames = new HashSet<>();
        private final Set<String> emails = new HashSet<>();
        private boolean offline;
        private boolean createFails;
        private User saved;
        private String password;
        private String current;

        @Override
        public boolean existsByUsername(String username) throws IOException {
            if (offline) {
                throw new IOException("offline");
            }
            return usernames.contains(username);
        }

        @Override
        public boolean existsByEmail(String email) {
            return emails.contains(email);
        }

        @Override
        public void save(User user) {
            saved = user;
        }

        @Override
        public void setCurrentUsername(String username) {
            current = username;
        }

        @Override
        public void createAccount(User user, String accountPassword) throws IOException {
            if (createFails) {
                throw new IOException("Supabase is down");
            }
            password = accountPassword;
            save(user);
            setCurrentUsername(user.getUsername());
        }
    }

    /** Uses the interface's default createAccount. */
    private static final class SimpleAccounts implements SignupUserDataAccessInterface {
        private User saved;
        private String current;

        @Override
        public boolean existsByUsername(String username) {
            return false;
        }

        @Override
        public boolean existsByEmail(String email) {
            return false;
        }

        @Override
        public void save(User user) {
            saved = user;
        }

        @Override
        public void setCurrentUsername(String username) {
            current = username;
        }
    }

    /** Remembers what the interactor presented. */
    private static final class RecordingPresenter implements SignupOutputBoundary {
        private SignupOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(SignupOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
