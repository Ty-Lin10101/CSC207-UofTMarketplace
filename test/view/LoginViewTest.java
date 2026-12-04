package view;

import interface_adapter.login.LoginController;
import interface_adapter.login.LoginViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.login.LoginInputData;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Clicks through {@link LoginView} with a recording controller.
 */
final class LoginViewTest {
    private final List<LoginInputData> submitted = new ArrayList<>();
    private final AtomicInteger signupRequests = new AtomicInteger();
    private LoginViewModel viewModel;
    private LoginView view;

    @BeforeEach
    void setUp() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            viewModel = new LoginViewModel();
            view = new LoginView(viewModel, new LoginController(submitted::add), signupRequests::incrementAndGet);
        });
    }

    @Test
    void logInSendsTheEmailAndPassword() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            email().setText("demo@utoronto.ca");
            password().setText("CampusDemo1!");
            button("Log In").doClick();
        });
        assertEquals("demo@utoronto.ca", submitted.get(0).getEmail());
        assertEquals("CampusDemo1!", submitted.get(0).getPassword());
    }

    @Test
    void errorsAreShown() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            viewModel.getState().setErrorMessage("Please enter a password.");
            viewModel.firePropertyChanged();
        });
        SwingUtilities.invokeAndWait(() -> assertTrue(labels().contains("Please enter a password.")));
    }

    @Test
    void successClearsThePassword() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            password().setText("CampusDemo1!");
            viewModel.getState().setErrorMessage(null);
            viewModel.firePropertyChanged();
        });
        SwingUtilities.invokeAndWait(() -> assertEquals("", new String(password().getPassword())));
    }

    @Test
    void clearEmptiesTheForm() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            email().setText("demo@utoronto.ca");
            password().setText("CampusDemo1!");
            button("Clear").doClick();
            assertEquals("", email().getText());
            assertEquals("", new String(password().getPassword()));
        });
        assertTrue(submitted.isEmpty());
    }

    @Test
    void signupLinkOpensRegistrationWithoutSubmittingTheLoginForm() throws Exception {
        SwingUtilities.invokeAndWait(() -> button("Sign up").doClick(0));
        assertEquals(1, signupRequests.get());
        assertTrue(submitted.isEmpty());
    }

    private JTextField email() {
        for (Component component : descendants(view)) {
            if (component instanceof JTextField && !(component instanceof JPasswordField)) {
                return (JTextField) component;
            }
        }
        throw new AssertionError("Missing email field");
    }

    private JPasswordField password() {
        for (Component component : descendants(view)) {
            if (component instanceof JPasswordField) {
                return (JPasswordField) component;
            }
        }
        throw new AssertionError("Missing password field");
    }

    private JButton button(String text) {
        for (Component component : descendants(view)) {
            if (component instanceof JButton && text.equals(((JButton) component).getText())) {
                return (JButton) component;
            }
        }
        throw new AssertionError("Missing button: " + text);
    }

    private List<String> labels() {
        List<String> texts = new ArrayList<>();
        for (Component component : descendants(view)) {
            if (component instanceof JLabel) {
                texts.add(((JLabel) component).getText());
            }
        }
        return texts;
    }

    private static List<Component> descendants(Container root) {
        List<Component> result = new ArrayList<>();
        for (Component child : root.getComponents()) {
            result.add(child);
            if (child instanceof Container) {
                result.addAll(descendants((Container) child));
            }
        }
        return result;
    }
}
