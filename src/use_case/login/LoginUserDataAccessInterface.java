package use_case.login;

import entity.User;

public interface LoginUserDataAccessInterface {
    User getByEmail(String email);
    void setCurrentUsername(String username);
}