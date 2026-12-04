package interface_adapter.view_profile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.view_profile.ViewProfileOutputData;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link ViewProfilePresenter}.
 *
 * @author Tony Lin
 */
final class ViewProfilePresenterTest {
    private ProfileViewModel viewModel;
    private List<String> events;
    private ViewProfilePresenter presenter;

    @BeforeEach
    void setUp() {
        viewModel = new ProfileViewModel();
        events = new ArrayList<>();
        viewModel.addPropertyChangeListener(event -> events.add(event.getPropertyName()));
        presenter = new ViewProfilePresenter(viewModel);
    }

    @Test
    void successFillsTheStateAndRedrawsTheScreen() {
        presenter.prepareSuccessView(new ViewProfileOutputData("tony", "Tony Lin", "pic.png", "Hi", "St. George",
                4.25, true, List.of(new ViewProfileOutputData.ListingSummary(1, "Lamp", 12.5))));

        ProfileState state = viewModel.getState();
        assertEquals("tony", state.getUsername());
        assertEquals("Tony Lin", state.getDisplayName());
        assertEquals("pic.png", state.getProfileImage());
        assertEquals("Hi", state.getBio());
        assertEquals("St. George", state.getCampus());
        assertEquals("Rating: 4.3 / 5", state.getRating());
        assertEquals(1, state.getListings().size());
        assertEquals(1, state.getListings().get(0).getId());
        assertEquals("Lamp", state.getListings().get(0).getTitle());
        assertEquals("$12.50", state.getListings().get(0).getPrice());
        assertTrue(state.isOwnProfile());
        assertFalse(state.isEditing());
        assertEquals("", state.getMessage());
        assertEquals(List.of(ProfileViewModel.STATE), events);
    }

    @Test
    void noRatingSaysSo() {
        presenter.prepareSuccessView(new ViewProfileOutputData("a", "A", "", "", "", 0, false, List.of()));
        assertEquals("No ratings yet", viewModel.getState().getRating());
    }

    @Test
    void failureShowsTheMessageWithoutRedrawing() {
        viewModel.getState().setDisplayName("Kept");
        presenter.prepareFailView("This user is no longer available");

        assertEquals("This user is no longer available", viewModel.getState().getMessage());
        assertEquals("Kept", viewModel.getState().getDisplayName());
        assertEquals(List.of(ProfileViewModel.ERROR), events);
    }
}
