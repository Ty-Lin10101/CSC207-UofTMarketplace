package use_case.login;

import java.io.IOException;
import Entities.User;

public interface LoginUserDataAccessInterface {
    User authenticate(String email, String password) throws IOException;
    void setCurrentUsername(String username);
}