package interface_adapter.view_profile;

import org.junit.jupiter.api.Test;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests for {@link ProfileViewModel}.
 *
 * @author Tony Lin
 */
final class ProfileViewModelTest {
    @Test
    void startsWithAnEmptyState() {
        assertNotNull(new ProfileViewModel().getState());
        assertEquals("profile", ProfileViewModel.VIEW_NAME);
    }

    @Test
    void setStateReplacesTheState() {
        ProfileViewModel viewModel = new ProfileViewModel();
        ProfileState state = new ProfileState();
        viewModel.setState(state);
        assertSame(state, viewModel.getState());
    }

    @Test
    void firesAStateEventWithTheState() {
        ProfileViewModel viewModel = new ProfileViewModel();
        List<PropertyChangeEvent> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(events::add);

        viewModel.firePropertyChanged();

        assertEquals(1, events.size());
        assertEquals(ProfileViewModel.STATE, events.get(0).getPropertyName());
        assertSame(viewModel.getState(), events.get(0).getNewValue());
    }

    @Test
    void firesAnErrorEventWithTheMessage() {
        ProfileViewModel viewModel = new ProfileViewModel();
        List<PropertyChangeEvent> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(events::add);
        viewModel.getState().setMessage("Oops");

        viewModel.fireError();

        assertEquals(ProfileViewModel.ERROR, events.get(0).getPropertyName());
        assertEquals("Oops", events.get(0).getNewValue());
    }
}
