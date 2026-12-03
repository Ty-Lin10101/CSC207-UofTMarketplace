package view;

import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.signup.SignupInputData;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Clicks through {@link SignupView} with a recording controller.
 */
final class SignupViewTest {
    private final List<SignupInputData> submitted = new ArrayList<>();
    private SignupViewModel viewModel;
    private SignupView view;

    @BeforeEach
    void setUp() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            viewModel = new SignupViewModel();
            view = new SignupView(viewModel, new SignupController(submitted::add));
        });
    }

    @Test
    void createAccountSendsEveryField() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            fillForm();
            button("Create Account").doClick();
        });
        SignupInputData data = submitted.get(0);
        assertEquals("Tony", data.getFirstName());
        assertEquals("Lin", data.getLastName());
        assertEquals("tony", data.getUsername());
        assertEquals("tony@utoronto.ca", data.getEmail());
        assertEquals("StrongPass1!", data.getPassword());
        assertEquals("StrongPass1!", data.getRepeatPassword());
        assertEquals("Scarborough", data.getCampus());
    }

    @Test
    void campusStartsUnselected() throws Exception {
        SwingUtilities.invokeAndWait(() -> assertEquals("Select a campus...", campus().getSelectedItem()));
    }

    @Test
    void errorsAreShownAndTheFormIsKept() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            fillForm();
            viewModel.getState().setErrorMessage("Username is already taken.");
            viewModel.firePropertyChanged();
        });
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(labels().contains("Username is already taken."));
            assertEquals("Tony", textFields().get(0).getText());
        });
    }

    @Test
    void successClearsTheForm() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            fillForm();
            viewModel.getState().setErrorMessage(null);
            viewModel.firePropertyChanged();
        });
        SwingUtilities.invokeAndWait(() -> {
            for (JTextField field : textFields()) {
                assertEquals("", field.getText());
            }
            assertEquals(0, campus().getSelectedIndex());
        });
    }

    @Test
    void clearEmptiesTheForm() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            fillForm();
            button("Clear").doClick();
            for (JTextField field : textFields()) {
                assertEquals("", field.getText());
            }
            assertEquals(0, campus().getSelectedIndex());
        });
        assertTrue(submitted.isEmpty());
    }

    private void fillForm() {
        List<JTextField> fields = textFields();
        fields.get(0).setText("Tony");
        fields.get(1).setText("Lin");
        fields.get(2).setText("tony");
        fields.get(3).setText("tony@utoronto.ca");
        fields.get(4).setText("StrongPass1!");
        fields.get(5).setText("StrongPass1!");
        campus().setSelectedItem("Scarborough");
    }

    /** First name, last name, username, email, password, repeat password, in that order. */
    private List<JTextField> textFields() {
        List<JTextField> fields = new ArrayList<>();
        List<JPasswordField> passwords = new ArrayList<>();
        for (Component component : descendants(view)) {
            if (component instanceof JPasswordField) {
                passwords.add((JPasswordField) component);
            }
            else if (component instanceof JTextField
                    && !(component.getParent() instanceof JComboBox)) {
                fields.add((JTextField) component);
            }
        }
        fields.addAll(passwords);
        return fields;
    }

    @SuppressWarnings("unchecked")
    private JComboBox<String> campus() {
        for (Component component : descendants(view)) {
            if (component instanceof JComboBox) {
                return (JComboBox<String>) component;
            }
        }
        throw new AssertionError("Missing campus box");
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
