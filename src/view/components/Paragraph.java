package view.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.JTextArea;

/**
 * Wrapping, read-only text that behaves like a label. Unlike a plain JTextArea it doesn't ask
 * to be as wide as its longest line, and it grows taller as its width shrinks.
 *
 * @author Tony Lin
 */
public class Paragraph extends JTextArea implements HeightForWidth {
    private static final long serialVersionUID = 1L;
    private static final int TINY_WIDTH = 10;

    private int lastWidth = -1;

    /**
     * Creates a paragraph.
     *
     * @param text the text
     * @param font the font
     * @param color the colour
     */
    public Paragraph(String text, Font font, Color color) {
        super(text);
        setLineWrap(true);
        setWrapStyleWord(true);
        setEditable(false);
        setFocusable(false);
        setOpaque(false);
        setFont(font);
        setForeground(color);
        setBorder(null);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                if (getWidth() != lastWidth) {
                    lastWidth = getWidth();
                    revalidate();
                }
            }
        });
    }

    @Override
    public Dimension getPreferredSize() {
        final Dimension size = super.getPreferredSize();
        size.width = TINY_WIDTH;
        return size;
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public int heightForWidth(int width) {
        final Dimension saved = getSize();
        setSize(width, Short.MAX_VALUE);
        final int height = super.getPreferredSize().height;
        setSize(saved);
        return height;
    }
}
