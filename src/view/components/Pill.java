package view.components;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JLabel;

/**
 * A small rounded label, like the green "Active" status tag.
 *
 * @author Tony Lin
 */
public class Pill extends JLabel {
    private static final long serialVersionUID = 1L;

    private Color fill;

    /**
     * Creates a pill.
     *
     * @param text the label
     * @param fill the background
     * @param textColor the text colour
     */
    public Pill(String text, Color fill, Color textColor) {
        super(text);
        this.fill = fill;
        setForeground(textColor);
        setFont(Theme.sans(Font.BOLD, 12));
        setBorder(BorderFactory.createEmptyBorder(3, 9, 3, 9));
        setOpaque(false);
    }

    /**
     * Changes the colours.
     *
     * @param newFill the background
     * @param textColor the text colour
     */
    public void setColors(Color newFill, Color textColor) {
        this.fill = newFill;
        setForeground(textColor);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        g.setColor(fill);
        g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
        g.dispose();
        super.paintComponent(graphics);
    }
}
