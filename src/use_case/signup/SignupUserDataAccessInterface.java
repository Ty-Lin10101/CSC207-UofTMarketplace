package use_case.signup;

import Entities.User;

import java.io.IOException;

public interface SignupUserDataAccessInterface {
    boolean existsByUsername(String username) throws IOException;
    boolean existsByEmail(String email) throws IOException;
    void save(User user) throws IOException;
    void setCurrentUsername(String username);

    default void createAccount(User user, String password) throws IOException {
        save(user);
        setCurrentUsername(user.getUsername());
    }
}
