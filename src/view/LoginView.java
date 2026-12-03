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
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

/** Login screen styled after ViewListingDetailsView. */
public final class LoginView extends JPanel implements PropertyChangeListener {
    private static final long serialVersionUID = 1L;
    private static final int RADIUS = 14;
    private static final int CARD_WIDTH = 440;

    // Colours matching ViewListingDetailsView.
    private static final Color PAPER = new Color(0xF8F7F3);
    private static final Color NAVY = new Color(0x10264A);
    private static final Color BLUE = new Color(0x224B96);
    private static final Color INK = new Color(0x152642);
    private static final Color MUTED = new Color(0x52617A);
    private static final Color LINE = new Color(0xE3E4E8);
    private static final Color FIELD_BACKGROUND = new Color(0xFBFDFF);
    private static final Color ERROR_RED = new Color(0xA6141E);

    private final LoginViewModel loginViewModel;
    private final LoginController loginController;

    private final JTextField emailField = new JTextField(24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton loginButton = new JButton("Log In");
    private final JButton cancelButton = new JButton("Clear");

    public LoginView(LoginViewModel loginViewModel, LoginController loginController) {
        super(new BorderLayout());
        this.loginViewModel = loginViewModel;
        this.loginController = loginController;
        this.loginViewModel.addPropertyChangeListener(this);

        setBackground(PAPER);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel badge = new JLabel("UOFT MARKETPLACE");
        badge.setForeground(BLUE);
        badge.setFont(badge.getFont().deriveFont(Font.BOLD, 11f));

        JLabel title = new JLabel("Log In");
        title.setForeground(INK);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 30f));

        styleInput(emailField);
        styleInput(passwordField);

        JPanel fields = new JPanel();
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.setOpaque(false);
        fields.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, LINE),
                BorderFactory.createEmptyBorder(18, 0, 18, 0)));
        addAll(fields,
                labeledField("UofT Email", emailField), 14,
                labeledField("Password", passwordField));

        errorLabel.setForeground(ERROR_RED);
        errorLabel.setFont(errorLabel.getFont().deriveFont(Font.BOLD, 12f));

        stylePrimaryButton(loginButton);
        styleSecondaryButton(cancelButton);
        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        buttons.add(cancelButton);
        buttons.add(loginButton);

        JPanel card = rounded(Color.WHITE, null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        addAll(card,
                badge, 6,
                title, 4,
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
        field.setPreferredSize(new Dimension(360, 38));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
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