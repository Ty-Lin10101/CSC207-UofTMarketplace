package use_case.login;

import entity.User;

public interface LoginUserDataAccessInterface {
    /**
     * Checks an email and password and, if they match, signs that user in. The password
     * may be checked by remote storage, so it is passed through rather than compared here.
     *
     * @param email the email, already trimmed and lowercased
     * @param password the password as typed
     * @return the signed-in user, or null if the email or password is wrong
     * @throws use_case.DataAccessException if storage can't be reached
     */
    User logIn(String email, String password);
}
