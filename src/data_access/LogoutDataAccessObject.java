package data_access;

import database.SupabaseUserSession;
import use_case.logout.LogoutUserDataAccessInterface;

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
}