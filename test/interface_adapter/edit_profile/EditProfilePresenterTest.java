package interface_adapter.edit_profile;

import interface_adapter.view_profile.ProfileState;
import interface_adapter.view_profile.ProfileViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.edit_profile.EditProfileOutputData;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link EditProfilePresenter}.
 *
 * @author Tony Lin
 */
final class EditProfilePresenterTest {
    private static final EditProfileOutputData PROFILE =
            new EditProfileOutputData("tony", "Tony Lin", "pic.png", "Hi", "St. George");
    private static final ProfileState.ListingRow LAMP = new ProfileState.ListingRow(1, "Lamp", "$12.50");

    private ProfileViewModel viewModel;
    private List<String> events;
    private EditProfilePresenter presenter;

    @BeforeEach
    void setUp() {
        viewModel = new ProfileViewModel();
        viewModel.getState().setRating("Rating: 4.0 / 5");
        viewModel.getState().setListings(List.of(LAMP));
        events = new ArrayList<>();
        viewModel.addPropertyChangeListener(event -> events.add(event.getPropertyName()));
        presenter = new EditProfilePresenter(viewModel);
    }

    @Test
    void editViewOpensTheFormWithTheCurrentInformation() {
        presenter.prepareEditView(PROFILE);

        ProfileState state = viewModel.getState();
        assertTrue(state.isEditing());
        assertTrue(state.isOwnProfile());
        assertEquals("Tony Lin", state.getDisplayName());
        assertEquals("pic.png", state.getProfileImage());
        assertEquals("Hi", state.getBio());
        assertEquals("St. George", state.getCampus());
        assertEquals(List.of(ProfileViewModel.STATE), events);
    }

    @Test
    void successLeavesEditModeAndSaysSaved() {
        presenter.prepareEditView(PROFILE);
        presenter.prepareSuccessView(PROFILE);

        assertFalse(viewModel.getState().isEditing());
        assertEquals("Profile saved.", viewModel.getState().getMessage());
    }

    @Test
    void savingKeepsTheRatingAndListings() {
        presenter.prepareSuccessView(PROFILE);
        assertEquals("Rating: 4.0 / 5", viewModel.getState().getRating());
        assertEquals(List.of(LAMP), viewModel.getState().getListings());
    }

    @Test
    void cancelLeavesEditModeWithNoMessage() {
        presenter.prepareEditView(PROFILE);
        presenter.prepareCancelView(PROFILE);

        assertFalse(viewModel.getState().isEditing());
        assertEquals("", viewModel.getState().getMessage());
    }

    @Test
    void failureShowsTheMessageAndKeepsTheForm() {
        presenter.prepareEditView(PROFILE);
        events.clear();
        presenter.prepareFailView("Display name can't be empty.");

        assertTrue(viewModel.getState().isEditing());
        assertEquals("Display name can't be empty.", viewModel.getState().getMessage());
        assertEquals(List.of(ProfileViewModel.ERROR), events);
    }
}
