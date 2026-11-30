package profile;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import profile.data_access.InMemoryProfileRepository;
import profile.entity.ProfileDetails;
import profile.entity.ProfileListing;
import profile.entity.PublicProfile;
import profile.interface_adapter.ProfileController;
import profile.interface_adapter.ProfilePresenter;
import profile.interface_adapter.ProfileViewModel;
import profile.use_case.CurrentUser;
import profile.use_case.ProfileReader;
import profile.use_case.ProfileResponse;
import profile.use_case.ProfileStorageException;
import profile.use_case.ProfileWriter;
import profile.use_case.edit_profile.EditProfileInteractor;
import profile.use_case.edit_profile.EditProfileRequest;
import profile.use_case.view_profile.ViewProfileInteractor;
import profile.view.ProfilePanel;

/** Behaviour tests for public profiles (Use Cases 3 and 4). */
class ProfileTest {
    @Test
    @DisplayName("public view includes fields, rating, and only active listings")
    void publicViewIncludesFieldsRatingAndOnlyActiveListings() {
        Fixture f = new Fixture();
        f.controller.viewProfile("other");
        ProfileResponse p = f.model.getProfile();
        assertTrue(p.displayName.equals("Other Student") && p.campus.equals("Scarborough"));
        assertTrue(p.bio.equals("Books") && p.picture.equals("photo.png") && p.rating == 4.5);
        assertTrue(p.listings.size() == 1 && p.listings.get(0).id.equals("active"));
        assertTrue(!p.editable && !f.model.isEditing());
    }

    @Test
    @DisplayName("own profile and edit prefill")
    void ownProfileAndEditPrefill() {
        Fixture f = new Fixture();
        f.controller.myProfile();
        f.controller.edit("tony");
        assertTrue(f.model.getProfile().editable && f.model.isEditing());
        assertTrue(f.model.getProfile().displayName.equals("Tony Lin"));
    }

    @Test
    @DisplayName("save updates all editable fields and preserves other public data")
    void saveUpdatesAllEditableFieldsAndPreservesOtherPublicData() {
        Fixture f = new Fixture();
        f.controller.save("tony", "  New Name  ", "new.png", " New bio ", "Mississauga");
        PublicProfile p = f.repository.findById("tony").orElseThrow();
        assertTrue(p.details.displayName.equals("New Name") && p.details.picture.equals("new.png"));
        assertTrue(p.details.bio.equals("New bio") && p.details.campus.equals("Mississauga"));
        assertTrue(p.userId.equals("tony") && p.rating == 4.5 && p.listings.size() == 2);
        assertTrue(!f.model.isEditing() && f.model.getMessage().equals("Profile saved."));
        f.controller.myProfile();
        assertTrue(f.model.getProfile().displayName.equals("New Name"));
    }

    @Test
    @DisplayName("cancel does not persist draft changes")
    void cancelDoesNotPersistDraftChanges() {
        Fixture f = new Fixture();
        PublicProfile before = f.repository.findById("tony").orElseThrow();
        f.controller.edit("tony");
        f.controller.cancel("tony");
        assertTrue(!f.model.isEditing() && f.repository.findById("tony").orElseThrow() == before);
    }

    @Test
    @DisplayName("invalid fields do not change repository or leave edit mode")
    void invalidFieldsDoNotChangeRepositoryOrLeaveEditMode() {
        String[][] invalid = {{" ", "", "", "St. George"}, {"x".repeat(81), "", "", "St. George"},
                {"Tony", "", "x".repeat(1001), "St. George"}, {"Tony", "", "", "Unknown"},
                {"Tony", "x".repeat(2049), "", "St. George"}, {null, "", "", "St. George"},
                {"Tony", "", "", null}};
        for (String[] values : invalid) {
            Fixture f = new Fixture();
            f.controller.edit("tony");
            PublicProfile before = f.repository.findById("tony").orElseThrow();
            f.controller.save("tony", values[0], values[1], values[2], values[3]);
            assertTrue(f.repository.findById("tony").orElseThrow() == before);
            assertTrue(f.model.isEditing() && !f.model.getMessage().isEmpty());
        }
    }

    @Test
    @DisplayName("valid limits and optional fields")
    void validLimitsAndOptionalFields() {
        Fixture f = new Fixture();
        f.controller.save("tony", "x".repeat(80), null, "x".repeat(1000), "St. George");
        assertTrue(f.model.getProfile().displayName.length() == 80 && f.model.getProfile().picture.isEmpty());
        f.controller.save("tony", "Tony", "", null, "Scarborough");
        assertTrue(f.model.getProfile().bio.isEmpty());
    }

    @Test
    @DisplayName("other account cannot be edited even through a forged request")
    void otherAccountCannotBeEditedEvenThroughAForgedRequest() {
        Fixture f = new Fixture();
        PublicProfile before = f.repository.findById("other").orElseThrow();
        f.controller.edit("other");
        assertTrue(f.model.getMessage().contains("own profile"));
        f.controller.save("other", "Hacked", "", "", "St. George");
        assertTrue(f.repository.findById("other").orElseThrow() == before);
        f.controller.cancel("other");
        assertTrue(f.model.getMessage().contains("own profile"));
    }

    @Test
    @DisplayName("logged-out visitors can view but cannot edit")
    void loggedOutVisitorsCanViewButCannotEdit() {
        Fixture f = new Fixture();
        f.session.id = null;
        f.controller.viewProfile("tony");
        assertTrue(!f.model.getProfile().editable);
        f.controller.myProfile();
        assertTrue(f.model.getMessage().contains("Log in"));
        f.controller.edit("tony");
        assertTrue(f.model.getMessage().contains("Log in"));
        f.controller.save("tony", "Changed", "", "", "St. George");
        assertTrue(f.repository.findById("tony").orElseThrow().details.displayName.equals("Tony Lin"));
    }

    @Test
    @DisplayName("session change rejects a stale edit form")
    void sessionChangeRejectsAStaleEditForm() {
        Fixture f = new Fixture();
        f.controller.edit("tony");
        f.session.id = "other";
        f.controller.save("tony", "Changed", "", "", "St. George");
        assertTrue(f.model.getMessage().contains("own profile"));
        assertTrue(f.repository.findById("tony").orElseThrow().details.displayName.equals("Tony Lin"));
    }

    @Test
    @DisplayName("missing and invalid IDs produce the specified error")
    void missingAndInvalidIdsProduceTheSpecifiedError() {
        for (String id : new String[]{"missing", "", null}) {
            Fixture f = new Fixture();
            f.controller.viewProfile(id);
            assertTrue(f.model.getMessage().equals("This user is no longer available"));
        }
        Fixture f = new Fixture();
        f.session.id = "deleted";
        f.controller.edit("deleted");
        assertTrue(f.model.getMessage().contains("no longer available"));
        f.controller.save("deleted", "Name", "", "", "St. George");
        assertTrue(f.model.getMessage().contains("no longer available"));
        assertTrue(f.repository.findById("deleted").isEmpty());
    }

    @Test
    @DisplayName("storage errors are presented and never report save success")
    void storageErrorsArePresentedAndNeverReportSaveSuccess() {
        Fixture f = new Fixture();
        f.controller.edit("tony");
        ProfileReader brokenReader = id -> { throw new ProfileStorageException("internal", null); };
        ProfileWriter brokenWriter = (id, details) -> { throw new ProfileStorageException("internal", null); };
        ProfilePresenter presenter = new ProfilePresenter(f.model);
        new ViewProfileInteractor(brokenReader, f.session, presenter).execute("tony");
        assertTrue(f.model.getMessage().contains("Unable to load"));
        EditProfileInteractor edit = new EditProfileInteractor(brokenReader, brokenWriter, f.session, presenter);
        edit.begin("tony");
        assertTrue(f.model.getMessage().contains("Unable to load"));
        edit.save(new EditProfileRequest("tony", "New", "", "", "St. George"));
        assertTrue(f.model.getMessage().contains("Unable to save") && f.model.isEditing());
        assertTrue(f.repository.findById("tony").orElseThrow().details.displayName.equals("Tony Lin"));
    }

    @Test
    @DisplayName("deletion between load and save does not recreate an account")
    void deletionBetweenLoadAndSaveDoesNotRecreateAnAccount() {
        Fixture f = new Fixture();
        ProfilePresenter presenter = new ProfilePresenter(f.model);
        EditProfileInteractor edit = new EditProfileInteractor(f.repository,
                (id, details) -> Optional.empty(), f.session, presenter);
        edit.begin("tony");
        edit.save(new EditProfileRequest("tony", "New", "", "", "St. George"));
        assertTrue(f.model.getMessage().contains("no longer available"));
    }

    @Test
    @DisplayName("null request produces a useful validation error")
    void nullRequestProducesAUsefulValidationError() {
        Fixture f = new Fixture();
        new EditProfileInteractor(f.repository, f.repository, f.session,
                new ProfilePresenter(f.model)).save(null);
        assertTrue(f.model.getMessage().equals("Provide profile details."));
    }

    @Test
    @DisplayName("snapshot collections cannot be changed by callers")
    void snapshotCollectionsCannotBeChangedByCallers() {
        ArrayList<ProfileListing> source = new ArrayList<>();
        PublicProfile p = new PublicProfile("id", details("Student"), 0, source);
        source.add(new ProfileListing("1", "Title", 2, true));
        assertTrue(p.listings.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> p.listings.add(source.get(0)));
        ProfileResponse response = new ProfileResponse(p, false);
        assertThrows(UnsupportedOperationException.class, () -> response.listings.clear());
    }

    @Test
    @DisplayName("Swing buttons preserve invalid drafts, cancel, save, and enforce read-only views")
    void swingButtonsPreserveInvalidDraftsCancelSaveAndEnforceReadOnlyViews() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture f = new Fixture();
            ProfilePanel panel = new ProfilePanel(f.model, f.controller);
            f.controller.myProfile();
            button(panel, "Edit profile").doClick();
            JTextField name = fields(panel).stream().filter(field -> field.getText().equals("Tony Lin"))
                    .findFirst().orElseThrow();
            name.setText(" ");
            button(panel, "Save").doClick();
            assertTrue(name.getText().equals(" ") && f.model.isEditing());
            assertTrue(!button(panel, "My profile").isEnabled());
            button(panel, "Cancel").doClick();
            assertTrue(name.getText().equals("Tony Lin"));
            button(panel, "Edit profile").doClick();
            name.setText("Updated in Swing");
            button(panel, "Save").doClick();
            assertTrue(f.repository.findById("tony").orElseThrow().details.displayName.equals("Updated in Swing"));
            f.controller.viewProfile("other");
            assertTrue(!button(panel, "Edit profile").isEnabled() && !name.isEditable());
        });
    }

    private static ProfileDetails details(String name) {
        return new ProfileDetails(name, "photo.png", "Books", "Scarborough");
    }

    private static final class Session implements CurrentUser {
        String id = "tony";
        @Override
        public String userId() {
            return id;
        }
    }

    private static final class Fixture {
        final Session session = new Session();
        final ProfileViewModel model = new ProfileViewModel();
        final InMemoryProfileRepository repository;
        final ProfileController controller;

        Fixture() {
            List<ProfileListing> listings = List.of(new ProfileListing("active", "Book", 20, true),
                    new ProfileListing("sold", "Notebook", 5, false));
            repository = new InMemoryProfileRepository(List.of(
                    new PublicProfile("tony", details("Tony Lin"), 4.5, listings),
                    new PublicProfile("other", details("Other Student"), 4.5, listings)));
            ProfilePresenter presenter = new ProfilePresenter(model);
            controller = new ProfileController(new ViewProfileInteractor(repository, session, presenter),
                    new EditProfileInteractor(repository, repository, session, presenter));
        }
    }

    private static JButton button(Container container, String text) {
        for (Component component : descendants(container)) {
            if (component instanceof JButton && ((JButton) component).getText().equals(text)) {
                return (JButton) component;
            }
        }
        throw new AssertionError("Missing button: " + text);
    }

    private static List<JTextField> fields(Container container) {
        List<JTextField> result = new ArrayList<>();
        for (Component component : descendants(container)) {
            if (component instanceof JTextField) {
                result.add((JTextField) component);
            }
        }
        return result;
    }

    private static List<Component> descendants(Container container) {
        List<Component> result = new ArrayList<>();
        for (Component component : container.getComponents()) {
            result.add(component);
            if (component instanceof Container) {
                result.addAll(descendants((Container) component));
            }
        }
        return result;
    }
}
