package view.components;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.Insets;

import javax.swing.JTextField;

/**
 * A rounded text field with optional grey placeholder text.
 *
 * @author Tony Lin
 */
public class TextInput extends JTextField {
    private static final long serialVersionUID = 1L;

    private String placeholder;

    /** Creates an empty field. */
    public TextInput() {
        this("");
    }

    /**
     * Creates a field with placeholder text.
     *
     * @param placeholder shown in grey while the field is empty
     */
    public TextInput(String placeholder) {
        this.placeholder = placeholder;
        setOpaque(false);
        setFont(Theme.sans(Font.PLAIN, 14));
        setForeground(Theme.INK);
        setCaretColor(Theme.INK);
        setSelectionColor(Theme.TINT);
        setSelectedTextColor(Theme.INK);
        FieldBorder.install(this, this);
    }

    /**
     * Changes the placeholder.
     *
     * @param text the new placeholder
     */
    public void setPlaceholder(String text) {
        this.placeholder = text;
        repaint();
    }

    /**
     * Marks the field as invalid (red outline) or valid.
     *
     * @param invalid whether the value is invalid
     */
    public void setInvalid(boolean invalid) {
        putClientProperty(FieldBorder.INVALID, invalid);
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        final Dimension size = super.getPreferredSize();
        size.height = Math.max(size.height, Theme.CONTROL_HEIGHT + 4);
        return size;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        FieldBorder.paintBackground(this, graphics, isEnabled() ? Theme.WHITE : Theme.PAPER);
        super.paintComponent(graphics);
        paintPlaceholder(this, graphics, placeholder, getText().isEmpty());
    }

    static void paintPlaceholder(JTextField field, Graphics graphics, String text, boolean empty) {
        if (!empty || text == null || text.isEmpty()) {
            return;
        }
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        g.setColor(Theme.SUBTLE);
        g.setFont(field.getFont());
        final Insets insets = field.getInsets();
        final FontMetrics metrics = g.getFontMetrics();
        final int baseline = (field.getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
        g.drawString(text, insets.left, baseline);
        g.dispose();
    }
}
