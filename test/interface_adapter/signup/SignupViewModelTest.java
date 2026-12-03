package interface_adapter.signup;

import org.junit.jupiter.api.Test;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests for {@link SignupViewModel}.
 */
final class SignupViewModelTest {
    @Test
    void startsWithAState() {
        assertNotNull(new SignupViewModel().getState());
        assertEquals("sign up", SignupViewModel.VIEW_NAME);
    }

    @Test
    void setStateReplacesTheState() {
        SignupViewModel viewModel = new SignupViewModel();
        SignupState state = new SignupState();
        viewModel.setState(state);
        assertSame(state, viewModel.getState());
    }

    @Test
    void firesTheStateToListeners() {
        SignupViewModel viewModel = new SignupViewModel();
        List<PropertyChangeEvent> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(events::add);

        viewModel.firePropertyChanged();

        assertEquals("state", events.get(0).getPropertyName());
        assertSame(viewModel.getState(), events.get(0).getNewValue());
    }
}
