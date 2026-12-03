package use_case.view_profile;

/**
 * The profile the user chose to view.
 *
 * @author Tony Lin
 */
public class ViewProfileInputData {
    private final String username;

    public ViewProfileInputData(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }
}
