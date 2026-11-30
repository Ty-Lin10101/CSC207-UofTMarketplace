package view;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.concurrent.ExecutionException;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNames;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupState;
import interface_adapter.signup.SignupViewModel;
import view.components.Dropdown;
import view.components.PasswordInput;
import view.components.Stack;
import view.components.StyledButton;
import view.components.TextInput;
import view.components.Theme;
import view.components.Ui;

/**
 * The sign-up screen (Use Case 1).
 *
 * @author Tony Lin
 */
public class SignupView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String[] CAMPUSES = {"", "St. George", "Mississauga", "Scarborough"};

    private final transient SignupController controller;
    private final TextInput firstName = new TextInput("First");
    private final TextInput lastName = new TextInput("Last");
    private final TextInput username = new TextInput("letters, numbers, _");
    private final TextInput email = new TextInput("you@mail.utoronto.ca");
    private final Dropdown<String> campus = new Dropdown<>(CAMPUSES, "Choose your campus");
    private final PasswordInput password = new PasswordInput("At least 8 characters");
    private final PasswordInput repeatPassword = new PasswordInput("Type it again");
    private final JLabel error = Ui.errorLabel();
    private final StyledButton create = new StyledButton("Create account", StyledButton.Variant.PRIMARY);

    /**
     * Creates the screen.
     *
     * @param viewModel the form state
     * @param controller runs the sign-up use case
     * @param viewManagerModel for the link back to log in
     */
    public SignupView(SignupViewModel viewModel, SignupController controller, ViewManagerModel viewManagerModel) {
        super(new BorderLayout());
        this.controller = controller;

        final StyledButton logIn = new StyledButton("Log in", StyledButton.Variant.LINK);
        logIn.addActionListener(event -> viewManagerModel.setActiveView(ViewNames.LOGIN));

        final JPanel names = new JPanel(new GridLayout(1, 2, 12, 0));
        names.setOpaque(false);
        names.add(Ui.field("First name", firstName));
        names.add(Ui.field("Last name", lastName));

        final JLabel rules = Ui.muted("<html>Use 8+ characters with upper and lowercase letters, "
                + "a number and a symbol.</html>");
        rules.setFont(Theme.sans(Font.PLAIN, 12.5f));

        final Stack form = Stack.vertical()
                .add(Ui.label("Create your account", Theme.serif(30), Theme.NAVY), 0)
                .add(Ui.muted("It's free. You'll need a UofT email address."), 6)
                .add(names, 24)
                .add(Ui.field("Username", username), 14)
                .add(Ui.field("UofT email", email), 14)
                .add(Ui.field("Campus", campus), 14)
                .add(Ui.field("Password", password), 14)
                .add(Ui.field("Confirm password", repeatPassword), 14)
                .add(rules, 8)
                .add(error, 10)
                .add(create, 8)
                .add(Stack.horizontal().addCentered(Ui.muted("Already have an account?"), 0)
                        .addCentered(logIn, 4).addSpring(), 16);
        add(AuthLayout.wrap(form), BorderLayout.CENTER);

        create.addActionListener(event -> signUp());
        repeatPassword.addActionListener(event -> signUp());

        viewModel.addPropertyChangeListener(event -> Ui.onEdt(() -> {
            final SignupState state = viewModel.getState();
            if (state.getErrorMessage() == null) {
                error.setText(" ");
                clear();
            }
            else {
                error.setText(state.getErrorMessage());
            }
        }));
    }

    private void signUp() {
        if (!create.isEnabled()) {
            return;
        }
        final String[] values = {firstName.getText(), lastName.getText(), username.getText(), email.getText(),
            new String(password.getPassword()), new String(repeatPassword.getPassword()), campus.getSelectedText()};
        create.setEnabled(false);
        create.setText("Creating account\u2026");
        error.setText(" ");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.execute(values[0], values[1], values[2], values[3], values[4], values[5], values[6]);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                }
                catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
                catch (ExecutionException exception) {
                    error.setText("Something went wrong. Please try again.");
                }
                create.setEnabled(true);
                create.setText("Create account");
            }
        }.execute();
    }

    private void clear() {
        firstName.setText("");
        lastName.setText("");
        username.setText("");
        email.setText("");
        campus.setSelectedIndex(0);
        password.setText("");
        repeatPassword.setText("");
    }
}
