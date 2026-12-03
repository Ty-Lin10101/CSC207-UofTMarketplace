package data_access;

import database.SupabaseUserSession;
import use_case.logout.LogoutUserDataAccessInterface;

import java.io.IOException;

public class LogoutDataAccessObject implements LogoutUserDataAccessInterface {
    private final SupabaseUserSession session;

    public LogoutDataAccessObject(SupabaseUserSession session) {
        this.session = session;
    }

    @Override
    public String getCurrentUsername() {
        return session.getCurrentUsername();
    }

    @Override
    public void setCurrentUsername(String username) {
        if (username == null) {
            session.clear();
        } else {
            session.setCurrentUsername(username);
        }
    }

    @Override
    public void logout() throws IOException {
        session.signOut();
    }
}