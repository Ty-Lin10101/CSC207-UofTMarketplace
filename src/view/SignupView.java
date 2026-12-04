package view;

import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupState;
import interface_adapter.signup.SignupViewModel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import static view.MarketplaceStyle.ButtonKind.PRIMARY;
import static view.MarketplaceStyle.ButtonKind.SECONDARY;

/** Registration form for the marketplace shell. */
public final class SignupView extends JPanel implements PropertyChangeListener {
    private static final long serialVersionUID = 1L;
    private static final int CARD_WIDTH = 520;

    private final SignupController signupController;

    private final JTextField firstNameField = new JTextField(15);
    private final JTextField lastNameField = new JTextField(15);
    private final JTextField usernameField = new JTextField(24);
    private final JTextField emailField = new JTextField(24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JPasswordField repeatPasswordField = new JPasswordField(24);
    private final JComboBox<String> campusBox = new JComboBox<>(new String[]{
            "Select a campus...", "St. George", "Scarborough", "Mississauga"});
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton signUpButton = MarketplaceStyle.button("Create Account", PRIMARY);
    private final JButton cancelButton = MarketplaceStyle.button("Clear", SECONDARY);

    public SignupView(SignupViewModel signupViewModel, SignupController signupController) {
        super(new BorderLayout());
        this.signupController = signupController;
        signupViewModel.addPropertyChangeListener(this);

        setBackground(MarketplaceStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel title = MarketplaceStyle.label("Create an Account", 32, Font.BOLD, MarketplaceStyle.NAVY);

        JLabel subtitle = new JLabel("Register with your @mail.utoronto.ca or @utoronto.ca email.");
        subtitle.setForeground(MarketplaceStyle.MUTED);
        subtitle.setFont(subtitle.getFont().deriveFont(13f));

        MarketplaceStyle.field(firstNameField);
        MarketplaceStyle.field(lastNameField);
        MarketplaceStyle.field(usernameField);
        MarketplaceStyle.field(emailField);
        MarketplaceStyle.field(passwordField);
        MarketplaceStyle.field(repeatPasswordField);
        MarketplaceStyle.field(campusBox);

        JPanel nameRow = new JPanel(new GridLayout(1, 2, 12, 0));
        nameRow.setOpaque(false);
        nameRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        nameRow.add(labeledField("First Name", firstNameField));
        nameRow.add(labeledField("Last Name", lastNameField));

        JPanel passwordRow = new JPanel(new GridLayout(1, 2, 12, 0));
        passwordRow.setOpaque(false);
        passwordRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        passwordRow.add(labeledField("Password", passwordField));
        passwordRow.add(labeledField("Confirm Password", repeatPasswordField));

        JPanel fields = new JPanel();
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.setOpaque(false);
        fields.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, MarketplaceStyle.LINE),
                BorderFactory.createEmptyBorder(18, 0, 18, 0)));
        addAll(fields,
                nameRow, 12,
                labeledField("Username", usernameField), 12,
                labeledField("UofT Email", emailField), 12,
                passwordRow, 12,
                labeledField("Campus", campusBox));

        errorLabel.setForeground(MarketplaceStyle.ERROR);
        errorLabel.setFont(errorLabel.getFont().deriveFont(Font.BOLD, 12f));

        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        buttons.add(cancelButton);
        buttons.add(signUpButton);

        JPanel card = MarketplaceStyle.panel(null, MarketplaceStyle.SURFACE, MarketplaceStyle.LINE, 28);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        addAll(card,
                title, 4,
                subtitle, 18,
                fields, 14,
                errorLabel, 12,
                buttons);

        add(MarketplaceStyle.centered(card, CARD_WIDTH), BorderLayout.CENTER);

        signUpButton.addActionListener(event -> submit());
        repeatPasswordField.addActionListener(event -> submit());
        cancelButton.addActionListener(event -> clearFields());
    }

    private void submit() {
        errorLabel.setText("Creating account...");
        signupController.execute(
                firstNameField.getText(),
                lastNameField.getText(),
                usernameField.getText(),
                emailField.getText(),
                new String(passwordField.getPassword()),
                new String(repeatPasswordField.getPassword()),
                (String) campusBox.getSelectedItem()
        );
    }

    private void clearFields() {
        firstNameField.setText("");
        lastNameField.setText("");
        usernameField.setText("");
        emailField.setText("");
        passwordField.setText("");
        repeatPasswordField.setText("");
        campusBox.setSelectedIndex(0);
        errorLabel.setText(" ");
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        SwingUtilities.invokeLater(() -> {
            SignupState state = (SignupState) evt.getNewValue();
            if (state.getErrorMessage() != null) {
                errorLabel.setText(state.getErrorMessage());
            } else {
                errorLabel.setText(" ");
                clearFields();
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