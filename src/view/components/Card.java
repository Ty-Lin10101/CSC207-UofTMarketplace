package view.components;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.LayoutManager;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * A white panel with rounded corners, a hairline outline and a faint shadow.
 *
 * @author Tony Lin
 */
public class Card extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int SHADOW = 3;
    private static final int[] SHADOW_ALPHAS = {10, 7, 4};

    private Color fill = Theme.WHITE;
    private Color outline = Theme.LINE;
    private boolean highlighted;

    /**
     * Creates a card.
     *
     * @param layout how its children are arranged
     * @param padding inner spacing in pixels
     */
    public Card(LayoutManager layout, int padding) {
        super(layout);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(padding, padding, padding + SHADOW, padding));
    }

    /**
     * Changes the card's colours.
     *
     * @param newFill the background
     * @param newOutline the outline
     */
    public void setColors(Color newFill, Color newOutline) {
        this.fill = newFill;
        this.outline = newOutline;
        repaint();
    }

    /**
     * Shows a stronger outline and shadow, for hover.
     *
     * @param value whether the card is highlighted
     */
    public void setHighlighted(boolean value) {
        this.highlighted = value;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        final float width = getWidth() - 1f;
        final float height = getHeight() - 1f - SHADOW;
        final float arc = Theme.RADIUS * 2f;
        final int strength;
        if (highlighted) {
            strength = 2;
        }
        else {
            strength = 1;
        }
        for (int i = 0; i < SHADOW; i++) {
            g.setColor(new Color(19, 43, 73, Math.min(255, SHADOW_ALPHAS[i] * strength)));
            g.fill(new RoundRectangle2D.Float(0.5f, 0.5f + i + 1, width, height, arc, arc));
        }
        final RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, width, height, arc, arc);
        g.setColor(fill);
        g.fill(shape);
        if (highlighted) {
            g.setColor(Theme.HOVER_LINE);
        }
        else {
            g.setColor(outline);
        }
        g.draw(shape);
        g.dispose();
    }
}
