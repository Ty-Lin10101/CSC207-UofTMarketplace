package use_case.signup;

public class SignupOutputData {
    private final String username;
    private final String email;
    private final String displayName;

    /**
     * Creates the output for a signed-in user.
     *
     * @param username the username
     * @param email the email
     * @param displayName the name to greet them by
     */
    public SignupOutputData(String username, String email, String displayName) {
        this.username = username;
        this.email = email;
        this.displayName = displayName;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }
}
