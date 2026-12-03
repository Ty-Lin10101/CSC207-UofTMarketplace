package interface_adapter.login;

import org.junit.jupiter.api.Test;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests for {@link LoginViewModel}.
 */
final class LoginViewModelTest {
    @Test
    void startsWithAState() {
        assertNotNull(new LoginViewModel().getState());
        assertEquals("log in", LoginViewModel.VIEW_NAME);
    }

    @Test
    void setStateReplacesTheState() {
        LoginViewModel viewModel = new LoginViewModel();
        LoginState state = new LoginState();
        viewModel.setState(state);
        assertSame(state, viewModel.getState());
    }

    @Test
    void firesTheStateToListeners() {
        LoginViewModel viewModel = new LoginViewModel();
        List<PropertyChangeEvent> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(events::add);

        viewModel.firePropertyChanged();

        assertEquals("state", events.get(0).getPropertyName());
        assertSame(viewModel.getState(), events.get(0).getNewValue());
    }
}
