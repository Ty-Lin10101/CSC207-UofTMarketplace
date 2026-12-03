package database;

import Entities.User;
import data_access.view_profile.ViewProfileDataAccessObject;

import java.io.IOException;

/**
 * Run manually with the team's .env to check that View Profile reads profiles, listings and
 * reviews from Supabase. Read-only. Pass a username, or it looks up "demo".
 *
 * @author Tony Lin
 */
public final class ProfileConnectionCheck {
    private ProfileConnectionCheck() {
    }

    public static void main(String[] args) throws IOException {
        SupabaseRestClient client = SupabaseRestClient.fromEnvironment();
        String username = "demo";
        if (args.length > 0) {
            username = args[0];
        }
        User user = new ViewProfileDataAccessObject(client, client.createUserSession()).getUser(username);
        if (user == null) {
            System.out.println("Connected, but there is no profile with username \"" + username + "\".");
            return;
        }
        System.out.println("Connected. " + username + ": " + (user.getFirstName() + " " + user.getLastName()).trim()
                + ", " + user.getCampus() + ", " + user.getListings().size() + " listing(s), rating "
                + user.getUserRating());
    }
}
