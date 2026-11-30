package view.components;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;

/**
 * Shortcuts for the text styles used across the app.
 *
 * @author Tony Lin
 */
public final class Ui {
    private Ui() {
    }

    /**
     * Creates a label.
     *
     * @param text the text
     * @param font the font
     * @param color the colour
     * @return the label
     */
    public static JLabel label(String text, Font font, Color color) {
        final JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    /**
     * Creates a large serif page heading.
     *
     * @param text the heading
     * @return the label
     */
    public static JLabel pageHeading(String text) {
        return label(text, Theme.serif(34), Theme.NAVY);
    }

    /**
     * Creates a bold heading.
     *
     * @param text the heading
     * @param size the size in points
     * @return the label
     */
    public static JLabel heading(String text, float size) {
        return label(text, Theme.sans(Font.BOLD, size), Theme.INK);
    }

    /**
     * Creates grey secondary text.
     *
     * @param text the text
     * @return the label
     */
    public static JLabel muted(String text) {
        return label(text, Theme.sans(Font.PLAIN, 13.5f), Theme.MUTED);
    }

    /**
     * Creates the label above a form field.
     *
     * @param text the field name
     * @param field the field it names, for screen readers
     * @return the label
     */
    public static JLabel fieldLabel(String text, Component field) {
        final JLabel label = label(text, Theme.sans(Font.BOLD, 13.5f), Theme.INK);
        label.setLabelFor(field);
        return label;
    }

    /**
     * Creates an error message line, blank until it has text.
     *
     * @return the label
     */
    public static JLabel errorLabel() {
        return label(" ", Theme.sans(Font.BOLD, 13), Theme.ERROR);
    }

    /**
     * Creates a block of wrapping text that looks like a label.
     *
     * @param text the text
     * @param font the font
     * @param color the colour
     * @return the text block
     */
    public static Paragraph paragraph(String text, Font font, Color color) {
        return new Paragraph(text, font, color);
    }

    /**
     * Stacks a field label above a field.
     *
     * @param name the field name
     * @param field the field
     * @return the labelled field
     */
    public static Stack field(String name, Component field) {
        return Stack.vertical().add(fieldLabel(name, field), 0).add(field, 6);
    }

    /**
     * Runs code on the Swing thread. View-model events can arrive from background work,
     * but Swing components may only be changed on this thread.
     *
     * @param action what to run
     */
    public static void onEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        }
        else {
            SwingUtilities.invokeLater(action);
        }
    }
}
