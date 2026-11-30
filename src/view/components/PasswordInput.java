package view.components;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;

import javax.swing.JPasswordField;

/**
 * A rounded password field with optional placeholder text.
 *
 * @author Tony Lin
 */
public class PasswordInput extends JPasswordField {
    private static final long serialVersionUID = 1L;

    private final String placeholder;

    /**
     * Creates a password field.
     *
     * @param placeholder shown in grey while the field is empty
     */
    public PasswordInput(String placeholder) {
        this.placeholder = placeholder;
        setOpaque(false);
        setFont(Theme.sans(Font.PLAIN, 14));
        setForeground(Theme.INK);
        setCaretColor(Theme.INK);
        setSelectionColor(Theme.TINT);
        setSelectedTextColor(Theme.INK);
        FieldBorder.install(this, this);
    }

    @Override
    public Dimension getPreferredSize() {
        final Dimension size = super.getPreferredSize();
        size.height = Math.max(size.height, Theme.CONTROL_HEIGHT + 4);
        return size;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        FieldBorder.paintBackground(this, graphics, Theme.WHITE);
        super.paintComponent(graphics);
        TextInput.paintPlaceholder(this, graphics, placeholder, getPassword().length == 0);
    }
}
