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
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

/** Registration screen styled after ViewListingDetailsView. */
public final class SignupView extends JPanel implements PropertyChangeListener {
    private static final long serialVersionUID = 1L;
    private static final int RADIUS = 14;
    private static final int CARD_WIDTH = 520;

    // Colours matching ViewListingDetailsView.
    private static final Color PAPER = new Color(0xF8F7F3);
    private static final Color NAVY = new Color(0x10264A);
    private static final Color BLUE = new Color(0x224B96);
    private static final Color INK = new Color(0x152642);
    private static final Color MUTED = new Color(0x52617A);
    private static final Color LINE = new Color(0xE3E4E8);
    private static final Color FIELD_BACKGROUND = new Color(0xFBFDFF);
    private static final Color ERROR_RED = new Color(0xA6141E);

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
    private final JButton signUpButton = new JButton("Create Account");
    private final JButton cancelButton = new JButton("Clear");

    public SignupView(SignupViewModel signupViewModel, SignupController signupController) {
        super(new BorderLayout());
        this.signupController = signupController;
        signupViewModel.addPropertyChangeListener(this);

        setBackground(PAPER);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel badge = new JLabel("UOFT MARKETPLACE");
        badge.setForeground(BLUE);
        badge.setFont(badge.getFont().deriveFont(Font.BOLD, 11f));

        JLabel title = new JLabel("Create an Account");
        title.setForeground(INK);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 30f));

        JLabel subtitle = new JLabel("Register with your @mail.utoronto.ca or @utoronto.ca email.");
        subtitle.setForeground(MUTED);
        subtitle.setFont(subtitle.getFont().deriveFont(13f));

        styleInput(firstNameField);
        styleInput(lastNameField);
        styleInput(usernameField);
        styleInput(emailField);
        styleInput(passwordField);
        styleInput(repeatPasswordField);
        styleComboBox(campusBox);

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
                BorderFactory.createMatteBorder(1, 0, 1, 0, LINE),
                BorderFactory.createEmptyBorder(18, 0, 18, 0)));
        addAll(fields,
                nameRow, 12,
                labeledField("Username", usernameField), 12,
                labeledField("UofT Email", emailField), 12,
                passwordRow, 12,
                labeledField("Campus", campusBox));

        errorLabel.setForeground(ERROR_RED);
        errorLabel.setFont(errorLabel.getFont().deriveFont(Font.BOLD, 12f));

        stylePrimaryButton(signUpButton);
        styleSecondaryButton(cancelButton);
        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        buttons.add(cancelButton);
        buttons.add(signUpButton);

        JPanel card = rounded(Color.WHITE, null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        addAll(card,
                badge, 6,
                title, 4,
                subtitle, 18,
                fields, 14,
                errorLabel, 12,
                buttons);

        JPanel column = new JPanel(new BorderLayout());
        column.setOpaque(false);
        column.setPreferredSize(new Dimension(CARD_WIDTH, card.getPreferredSize().height));
        column.add(card, BorderLayout.NORTH);

        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 16));
        wrapper.setOpaque(false);
        wrapper.add(column);

        JScrollPane scrollPane = new JScrollPane(wrapper);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        add(scrollPane, BorderLayout.CENTER);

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

    private static JPanel labeledField(String labelText, JComponent input) {
        JLabel label = new JLabel(labelText);
        label.setForeground(MUTED);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        label.setLabelFor(input);

        JPanel group = new JPanel();
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        group.setOpaque(false);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        group.add(label);
        group.add(Box.createVerticalStrut(6));
        group.add(input);
        return group;
    }

    private static void styleInput(JTextField field) {
        field.setBackground(FIELD_BACKGROUND);
        field.setForeground(INK);
        field.setFont(field.getFont().deriveFont(14f));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        field.setPreferredSize(new Dimension(180, 38));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
    }

    private static void styleComboBox(JComboBox<String> box) {
        box.setBackground(FIELD_BACKGROUND);
        box.setForeground(INK);
        box.setFont(box.getFont().deriveFont(14f));
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        box.setPreferredSize(new Dimension(180, 38));
    }

    private static void stylePrimaryButton(JButton button) {
        button.setBackground(NAVY);
        button.setForeground(Color.WHITE);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 13f));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(140, 38));
    }

    private static void styleSecondaryButton(JButton button) {
        button.setBackground(Color.WHITE);
        button.setForeground(INK);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 13f));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createLineBorder(LINE, 1));
        button.setPreferredSize(new Dimension(140, 38));
    }

    private static JPanel rounded(Color background, LayoutManager layout) {
        JPanel panel = new JPanel(layout) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(background);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RADIUS, RADIUS);
                g.setColor(LINE);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RADIUS, RADIUS);
                g.dispose();
            }
        };
        panel.setOpaque(false);
        return panel;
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