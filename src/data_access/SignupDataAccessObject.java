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
    private final SupabaseTable profilesTable;
    private final SupabaseUserSession session;

    public SignupDataAccessObject(SupabaseTableOperations operations, SupabaseUserSession session) {
        this.profilesTable = new SupabaseTable(operations, "profiles");
        this.session = session;
    }

    @Override
    public boolean existsByUsername(String username) throws IOException {
        String json = profilesTable.select(
                Map.of("select", "username", "username", "eq." + username.toLowerCase()),
                session.getAccessToken());
        return !isEmptyJsonArray(json);
    }

    @Override
    public boolean existsByEmail(String email) throws IOException {
        // Supabase Auth is the source of truth for email uniqueness; profiles contain no email.
        return false;
    }

    @Override
    public void save(User user) throws IOException {
        String userId = session.userId()
                .orElseThrow(() -> new IOException("Supabase Auth returned no user ID."));
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("id", userId);
        profile.put("username", user.getUsername().toLowerCase());
        profile.put("first_name", user.getFirstName());
        profile.put("last_name", user.getLastName());
        profile.put("profile_image", user.getProfileImage());
        profile.put("bio", user.getBio());
        profile.put("campus", user.getCampus());

        profilesTable.insert(profile, session.getAccessToken());
        session.setCurrentUser(user);
    }

    @Override
    public void createAccount(User user, String password) throws IOException {
        session.signUp(user.getEmail(), password);
        try {
            save(user);
        }
        catch (IOException exception) {
            try {
                session.signOut();
            }
            catch (IOException signOutException) {
                exception.addSuppressed(signOutException);
            }
            throw exception;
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