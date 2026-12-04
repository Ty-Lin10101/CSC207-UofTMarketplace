package data_access.edit_profile;

import Entities.User;
import Entities.UserProfile;
import data_access.JsonReader;
import database.SupabaseTable;
import database.SupabaseTableOperations;
import database.SupabaseUserSession;
import use_case.edit_profile.EditProfileDataAccessInterface;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads and saves the signed-in user's own profile in Supabase for Use Case 4, Edit Profile.
 * Updates are sent with the user's access token and matched on their own {@code profiles.id},
 * so they can only ever change their own row.
 *
 * @author Tony Lin
 */
public class EditProfileDataAccessObject implements EditProfileDataAccessInterface {
    private final SupabaseTable profiles;
    private final SupabaseUserSession session;

    public EditProfileDataAccessObject(SupabaseTableOperations operations, SupabaseUserSession session) {
        this.profiles = new SupabaseTable(operations, "profiles");
        this.session = session;
    }

    @Override
    public User getUser(String username) throws IOException {
        if (username == null || username.isBlank()) {
            return null;
        }
        final List<?> rows = rows(profiles.select(Map.of("select",
                "username,first_name,last_name,profile_image,bio,campus",
                "username", "eq." + normalize(username), "limit", "1"), session.getAccessToken()));
        if (rows.isEmpty()) {
            return null;
        }
        final Map<?, ?> row = (Map<?, ?>) rows.get(0);
        return new User(text(row.get("first_name")), text(row.get("last_name")), text(row.get("username")),
                null, null, text(row.get("profile_image")), text(row.get("bio")), text(row.get("campus")));
    }

    @Override
    public String getCurrentUsername() {
        return session.getCurrentUsername();
    }

    @Override
    public boolean updateProfile(String username, UserProfile profile) throws IOException {
        final String userId = session.userId()
                .orElseThrow(() -> new IOException("Log in again to save your profile."));
        final Map<String, Object> values = new LinkedHashMap<>();
        values.put("first_name", profile.getFirstName());
        values.put("last_name", profile.getLastName());
        values.put("profile_image", profile.getProfileImage());
        values.put("bio", profile.getBio());
        values.put("campus", profile.getCampus());
        final List<?> updated = rows(profiles.update(values,
                Map.of("id", "eq." + userId, "username", "eq." + normalize(username)), session.getAccessToken()));
        if (updated.isEmpty()) {
            return false;
        }
        final User current = session.getCurrentUser();
        if (current != null) {
            current.setProfile(profile);
        }
        return true;
    }

    private static String normalize(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private static List<?> rows(String json) throws IOException {
        final Object parsed;
        try {
            parsed = new JsonReader(json).read();
        }
        catch (IllegalArgumentException | IllegalStateException exception) {
            throw new IOException("Supabase returned invalid JSON.", exception);
        }
        if (!(parsed instanceof List)) {
            throw new IOException("Supabase returned an unexpected response.");
        }
        for (Object row : (List<?>) parsed) {
            if (!(row instanceof Map)) {
                throw new IOException("Supabase returned an unexpected row.");
            }
        }
        return (List<?>) parsed;
    }

    private static String text(Object value) {
        if (value == null) {
            return "";
        }
        return value.toString();
    }
}
