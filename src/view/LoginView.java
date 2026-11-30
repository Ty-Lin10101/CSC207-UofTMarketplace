package view;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNames;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginState;
import interface_adapter.login.LoginViewModel;
import view.components.PasswordInput;
import view.components.Stack;
import view.components.StyledButton;
import view.components.TextInput;
import view.components.Theme;
import view.components.Ui;

/**
 * The log-in screen (Use Case 2).
 *
 * @author Tony Lin
 */
public class LoginView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String DEMO_EMAIL = "demo@mail.utoronto.ca";
    private static final String DEMO_PASSWORD = "Password1!";

    private final transient LoginController controller;
    private final TextInput email = new TextInput("you@mail.utoronto.ca");
    private final PasswordInput password = new PasswordInput("Your password");
    private final JLabel error = Ui.errorLabel();
    private final StyledButton logIn = new StyledButton("Log in", StyledButton.Variant.PRIMARY);

    /**
     * Creates the screen.
     *
     * @param viewModel the form state
     * @param controller runs the log-in use case
     * @param viewManagerModel for the link to the sign-up screen
     */
    public LoginView(LoginViewModel viewModel, LoginController controller, ViewManagerModel viewManagerModel) {
        super(new BorderLayout());
        this.controller = controller;

        final StyledButton signUp = new StyledButton("Create an account", StyledButton.Variant.LINK);
        signUp.addActionListener(event -> viewManagerModel.setActiveView(ViewNames.SIGNUP));
        final StyledButton useDemo = new StyledButton("Use the demo account", StyledButton.Variant.LINK);
        useDemo.addActionListener(event -> {
            email.setText(DEMO_EMAIL);
            password.setText(DEMO_PASSWORD);
            logIn();
        });

        final Stack demoBox = Stack.vertical()
                .add(Ui.label("Just looking around?", Theme.sans(Font.BOLD, 13), Theme.INK), 0)
                .add(Ui.muted(DEMO_EMAIL + "  \u00b7  " + DEMO_PASSWORD), 2)
                .addCentered(useDemo, 4);
        demoBox.setOpaque(true);
        demoBox.setBackground(Theme.TINT);
        demoBox.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        final Stack form = Stack.vertical()
                .add(Ui.label("Welcome back", Theme.serif(30), Theme.NAVY), 0)
                .add(Ui.muted("Log in with your UofT email to buy and sell."), 6)
                .add(Ui.field("UofT email", email), 26)
                .add(Ui.field("Password", password), 16)
                .add(error, 12)
                .add(logIn, 8)
                .add(Stack.horizontal().addCentered(Ui.muted("New here?"), 0).addCentered(signUp, 4)
                        .addSpring(), 16)
                .add(demoBox, 22);
        add(AuthLayout.wrap(form), BorderLayout.CENTER);

        logIn.addActionListener(event -> logIn());
        email.addActionListener(event -> password.requestFocusInWindow());
        password.addActionListener(event -> logIn());

        viewModel.addPropertyChangeListener(event -> Ui.onEdt(() -> {
            final LoginState state = viewModel.getState();
            if (state.getErrorMessage() == null) {
                error.setText(" ");
            }
            else {
                error.setText(state.getErrorMessage());
            }
            if (!state.getEmail().isEmpty()) {
                email.setText(state.getEmail());
            }
            password.setText("");
        }));
    }

    private void logIn() {
        if (!logIn.isEnabled()) {
            return;
        }
        final String enteredEmail = email.getText();
        final String enteredPassword = new String(password.getPassword());
        logIn.setEnabled(false);
        logIn.setText("Logging in\u2026");
        error.setText(" ");
        // Checking a password hash takes a moment, so do it off the Swing thread.
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.execute(enteredEmail, enteredPassword);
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
                logIn.setEnabled(true);
                logIn.setText("Log in");
            }
        }.execute();
    }
}
