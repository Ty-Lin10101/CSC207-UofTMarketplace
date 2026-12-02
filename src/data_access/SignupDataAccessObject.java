package data_access;

import Entities.User;
import database.SupabaseTable;
import database.SupabaseTableOperations;
import database.SupabaseUserSession;
import use_case.signup.SignupUserDataAccessInterface;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class SignupDataAccessObject implements SignupUserDataAccessInterface {
    private final SupabaseTable usersTable;
    private final SupabaseUserSession session;

    public SignupDataAccessObject(SupabaseTableOperations operations, SupabaseUserSession session) {
        this.usersTable = new SupabaseTable(operations, "users");
        this.session = session;
    }

    @Override
    public boolean existsByUsername(String username) {
        try {
            String json = usersTable.select(
                    Map.of("select", "username", "username", "eq." + username.toLowerCase()),
                    session.getAccessToken()
            );
            return !isEmptyJsonArray(json);
        } catch (IOException e) {
            throw new RuntimeException("Failed to check username in Supabase.", e);
        }
    }

    @Override
    public boolean existsByEmail(String email) {
        try {
            String json = usersTable.select(
                    Map.of("select", "email", "email", "eq." + email.toLowerCase()),
                    session.getAccessToken()
            );
            return !isEmptyJsonArray(json);
        } catch (IOException e) {
            throw new RuntimeException("Failed to check email in Supabase.", e);
        }
    }

    @Override
    public void save(User user) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("first_name", user.getFirstName());
        row.put("last_name", user.getLastName());
        row.put("username", user.getUsername().toLowerCase());
        row.put("email", user.getEmail().toLowerCase());
        row.put("password", user.getPassword());
        row.put("campus", user.getCampus());
        row.put("profile_image", user.getProfileImage());
        row.put("bio", user.getBio());

        try {
            usersTable.insert(row, session.getAccessToken());
            session.setCurrentUser(user);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save user to Supabase.", e);
        }
    }

    @Override
    public void setCurrentUsername(String username) {
        session.setCurrentUsername(username);
    }

    private static boolean isEmptyJsonArray(String json) {
        return json == null || json.trim().equals("[]");
    }
}