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
    private final SupabaseTable usersTable;
    private final SupabaseUserSession session;

    public LoginDataAccessObject(SupabaseTableOperations operations, SupabaseUserSession session) {
        this.usersTable = new SupabaseTable(operations, "users");
        this.session = session;
    }

    @Override
    public User getByEmail(String email) {
        try {
            String json = usersTable.select(
                    Map.of("select", "*", "email", "eq." + email.toLowerCase()),
                    session.getAccessToken()
            );
            if (json == null || json.trim().equals("[]")) {
                return null;
            }
            User user = parseFirstUser(json);
            session.setCurrentUser(user);
            return user;
        } catch (IOException e) {
            throw new RuntimeException("Failed to fetch user from Supabase.", e);
        }
    }

    @Override
    public void setCurrentUsername(String username) {
        session.setCurrentUsername(username);
    }

    private static User parseFirstUser(String jsonArray) {
        String firstName = extractJsonString(jsonArray, "first_name");
        String lastName = extractJsonString(jsonArray, "last_name");
        String username = extractJsonString(jsonArray, "username");
        String email = extractJsonString(jsonArray, "email");
        String password = extractJsonString(jsonArray, "password");
        String campus = extractJsonString(jsonArray, "campus");
        String profileImage = extractJsonString(jsonArray, "profile_image");
        String bio = extractJsonString(jsonArray, "bio");

        User user = new User(firstName, lastName, username, email, password,
                profileImage != null ? profileImage : "", "", campus);
        if (bio != null) {
            user.setBio(bio);
        }
        return user;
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