package data_access;

import Entities.User;
import database.SupabaseTable;
import database.SupabaseTableOperations;
import database.SupabaseUserSession;
import use_case.login.LoginUserDataAccessInterface;

import java.io.IOException;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LoginDataAccessObject implements LoginUserDataAccessInterface {
    private final SupabaseTable profilesTable;
    private final SupabaseUserSession session;

    public LoginDataAccessObject(SupabaseTableOperations operations, SupabaseUserSession session) {
        this.profilesTable = new SupabaseTable(operations, "profiles");
        this.session = session;
    }

    @Override
    public User authenticate(String email, String password) throws IOException {
        try {
            session.signIn(email, password);
        }
        catch (SupabaseUserSession.AuthResponseException exception) {
            if (exception.getStatusCode() == 400 || exception.getStatusCode() == 401) {
                return null;
            }
            throw exception;
        }
        try {
            String userId = session.userId()
                    .orElseThrow(() -> new IOException("Supabase Auth returned no user ID."));
            String json = profilesTable.select(
                    Map.of("select", "username,first_name,last_name,profile_image,bio,campus",
                            "id", "eq." + userId),
                    session.getAccessToken());
            User user = json == null || json.trim().equals("[]")
                    ? null
                    : parseFirstUser(json, email);
            if (user == null) {
                session.signOut();
            } else {
                session.setCurrentUser(user);
            }
            return user;
        }
        catch (IOException exception) {
            if (session.isSignedIn()) {
                try {
                    session.signOut();
                }
                catch (IOException signOutException) {
                    exception.addSuppressed(signOutException);
                }
            }
            throw exception;
        }
    }

    @Override
    public void setCurrentUsername(String username) {
        session.setCurrentUsername(username);
    }

    private static User parseFirstUser(String jsonArray, String email) {
        String firstName = extractJsonString(jsonArray, "first_name");
        String lastName = extractJsonString(jsonArray, "last_name");
        String username = extractJsonString(jsonArray, "username");
        String campus = extractJsonString(jsonArray, "campus");
        String profileImage = extractJsonString(jsonArray, "profile_image");
        String bio = extractJsonString(jsonArray, "bio");

        return new User(firstName, lastName, username, email, null,
                profileImage != null ? profileImage : "", bio, campus);
    }

    private static String extractJsonString(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(null|\"((?:\\\\.|[^\"\\\\])*)\")");
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find() || "null".equals(matcher.group(1))) {
            return null;
        }
        return matcher.group(2)
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t");
    }
}