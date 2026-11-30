package view.components;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;

import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;

/**
 * A multi-line text box with the same rounded outline as {@link TextInput}.
 *
 * @author Tony Lin
 */
public class TextAreaInput extends JScrollPane {
    private static final long serialVersionUID = 1L;

    private final JTextArea area;

    /**
     * Creates a text box.
     *
     * @param rows how many lines tall it is
     */
    public TextAreaInput(int rows) {
        area = new JTextArea(rows, 20);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.sans(Font.PLAIN, 14));
        area.setForeground(Theme.INK);
        area.setCaretColor(Theme.INK);
        area.setOpaque(false);
        area.setBorder(BorderFactory.createEmptyBorder());
        setViewportView(area);
        setOpaque(false);
        getViewport().setOpaque(false);
        setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        getVerticalScrollBar().setUI(new ThinScrollBarUI());
        getVerticalScrollBar().setOpaque(false);
        FieldBorder.install(this, area);
    }

    public JTextArea getTextArea() {
        return area;
    }

    public String getText() {
        return area.getText();
    }

    /**
     * Replaces the text.
     *
     * @param text the new text
     */
    public void setText(String text) {
        area.setText(text);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        FieldBorder.paintBackground(this, graphics, area.isEditable() ? Theme.WHITE : Theme.PAPER);
        super.paintComponent(graphics);
    }
}
