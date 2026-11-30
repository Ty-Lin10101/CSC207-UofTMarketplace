package use_case.signup;

import entity.User;

public interface SignupUserDataAccessInterface {
    /**
     * Returns whether a username is taken.
     *
     * @param username the username, lowercased
     * @return true if taken
     */
    boolean existsByUsername(String username);

    /**
     * Returns whether an email already has an account.
     *
     * @param email the email, lowercased
     * @return true if taken
     */
    boolean existsByEmail(String email);

    /**
     * Saves a new account with the given password and signs it in. The password is hashed
     * by the storage, so it is never kept in plain text.
     *
     * @param user the new user's details
     * @param password the password as typed
     * @throws use_case.DataAccessException if storage can't be reached
     * @throws IllegalArgumentException if storage rejects the account, such as a taken username
     */
    void createAccount(User user, String password);
}
