package use_case;

/** Reads the username from the signed-in session. */
public interface CurrentUserDataAccessInterface {
    String getCurrentUsername();
}
