package use_case.logout;

import java.io.IOException;

public interface LogoutUserDataAccessInterface {
    String getCurrentUsername();
    void setCurrentUsername(String username);

    default void logout() throws IOException {
        setCurrentUsername(null);
    }
}