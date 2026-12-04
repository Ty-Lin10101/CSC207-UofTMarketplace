package view;

import interface_adapter.login.LoginController;
import interface_adapter.login.LoginState;
import interface_adapter.login.LoginViewModel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.*;
import java.awt.font.TextAttribute;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Map;

import static view.MarketplaceStyle.ButtonKind.PLAIN;
import static view.MarketplaceStyle.ButtonKind.PRIMARY;
import static view.MarketplaceStyle.ButtonKind.SECONDARY;

/** Sign-in form for the marketplace shell. */
public final class LoginView extends JPanel implements PropertyChangeListener {
    private static final long serialVersionUID = 1L;
    private static final int CARD_WIDTH = 440;

    private final LoginViewModel loginViewModel;
    private final LoginController loginController;

    private final JTextField emailField = new JTextField(24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton loginButton = MarketplaceStyle.button("Log In", PRIMARY);
    private final JButton cancelButton = MarketplaceStyle.button("Clear", SECONDARY);

    public LoginView(LoginViewModel loginViewModel, LoginController loginController, Runnable showSignup) {
        super(new BorderLayout());
        this.loginViewModel = loginViewModel;
        this.loginController = loginController;
        this.loginViewModel.addPropertyChangeListener(this);

        setBackground(MarketplaceStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel title = MarketplaceStyle.label("Log In", 32, Font.BOLD, MarketplaceStyle.NAVY);

        MarketplaceStyle.field(emailField);
        MarketplaceStyle.field(passwordField);

        JPanel fields = new JPanel();
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.setOpaque(false);
        fields.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, MarketplaceStyle.LINE),
                BorderFactory.createEmptyBorder(18, 0, 18, 0)));
        addAll(fields,
                labeledField("UofT Email", emailField), 14,
                labeledField("Password", passwordField));

        errorLabel.setForeground(MarketplaceStyle.ERROR);
        errorLabel.setFont(MarketplaceStyle.font(12, Font.BOLD));

        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        buttons.add(cancelButton);
        buttons.add(loginButton);

        JButton signupLink = MarketplaceStyle.button("Sign up", PLAIN);
        signupLink.setForeground(MarketplaceStyle.BLUE);
        signupLink.setFont(signupLink.getFont().deriveFont(
                Map.of(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON)));
        signupLink.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
        signupLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        signupLink.addActionListener(event -> showSignup.run());

        JPanel signupPrompt = MarketplaceStyle.clear(new FlowLayout(FlowLayout.CENTER, 3, 0));
        signupPrompt.add(MarketplaceStyle.label("Don’t have an account?", 13, Font.PLAIN, MarketplaceStyle.MUTED));
        signupPrompt.add(signupLink);

        JPanel card = MarketplaceStyle.panel(null, MarketplaceStyle.SURFACE, MarketplaceStyle.LINE, 28);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        addAll(card,
                title, 4,
                fields, 14,
                errorLabel, 12,
                buttons, 14,
                signupPrompt);

        add(MarketplaceStyle.centered(card, CARD_WIDTH), BorderLayout.CENTER);

        loginButton.addActionListener(event -> submit());
        passwordField.addActionListener(event -> submit());
        cancelButton.addActionListener(event -> reset());
    }

    private void submit() {
        errorLabel.setText("Signing in...");
        loginController.execute(
                emailField.getText(),
                new String(passwordField.getPassword())
        );
    }

    private void reset() {
        emailField.setText("");
        passwordField.setText("");
        errorLabel.setText(" ");
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        SwingUtilities.invokeLater(() -> {
            LoginState state = (LoginState) evt.getNewValue();
            if (state.getErrorMessage() != null) {
                errorLabel.setText(state.getErrorMessage());
            } else {
                errorLabel.setText(" ");
                passwordField.setText("");
            }
        });
    }

    private static JPanel labeledField(String text, JComponent input) {
        return MarketplaceStyle.labeledField(text, input, input);
    }

    private static void addAll(JPanel panel, Object... partsAndGaps) {
        for (Object item : partsAndGaps) {
            if (item instanceof Integer) {
                panel.add(Box.createVerticalStrut((Integer) item));
            } else {
                JComponent part = (JComponent) item;
                part.setAlignmentX(Component.LEFT_ALIGNMENT);
                panel.add(part);
            }
        }
    }
}