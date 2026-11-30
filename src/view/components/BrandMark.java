package view.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;

/**
 * The app's logo: a rounded square with a price-tag icon, followed by the name.
 *
 * @author Tony Lin
 */
public class BrandMark extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final int MARK = 30;
    private static final int GAP = 10;
    private static final String NAME = "UofT Marketplace";

    private final Color tile;
    private final Color glyph;
    private final Color text;

    /**
     * Creates the logo.
     *
     * @param onDark whether it sits on a dark background
     */
    public BrandMark(boolean onDark) {
        if (onDark) {
            tile = Theme.WHITE;
            glyph = Theme.NAVY;
            text = Theme.WHITE;
        }
        else {
            tile = Theme.NAVY;
            glyph = Theme.WHITE;
            text = Theme.NAVY;
        }
        setFont(Theme.sans(Font.BOLD, 18));
    }

    @Override
    public Dimension getPreferredSize() {
        final int textWidth = getFontMetrics(getFont()).stringWidth(NAME);
        return new Dimension(MARK + GAP + textWidth + 2, MARK);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        final int top = (getHeight() - MARK) / 2;
        g.setColor(tile);
        g.fill(new RoundRectangle2D.Float(0, top, MARK, MARK, 9, 9));
        Icons.paint(g, Icons.Glyph.TAG, 6, top + 6, MARK - 12, glyph);
        g.setColor(text);
        g.setFont(getFont());
        final int baseline = (getHeight() - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent();
        g.drawString(NAME, MARK + GAP, baseline);
        g.dispose();
    }
}
