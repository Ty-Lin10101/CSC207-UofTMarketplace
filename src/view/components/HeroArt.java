package view.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;

/**
 * A drawn illustration for the Browse banner: three tilted listing cards.
 *
 * @author Tony Lin
 */
public class HeroArt extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final int TILE_WIDTH = 128;
    private static final int TILE_HEIGHT = 150;

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(420, 220);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        final int centerX = getWidth() / 2;
        final int centerY = getHeight() / 2;
        tile(g, centerX - 122, centerY + 4, -0.13, Icons.Glyph.BOOK, new Color(0xE6EDFA), new Color(0x5B7BC0),
                "$35");
        tile(g, centerX + 122, centerY + 10, 0.12, Icons.Glyph.BIKE, new Color(0xEAF4EC), new Color(0x4C8A62),
                "$120");
        tile(g, centerX, centerY - 6, 0, Icons.Glyph.LAPTOP, new Color(0xFBF0E4), new Color(0xB57A3C), "$480");
        g.dispose();
    }

    private static void tile(Graphics2D graphics, int centerX, int centerY, double angle, Icons.Glyph glyph,
                             Color fill, Color ink, String price) {
        final Graphics2D g = (Graphics2D) graphics.create();
        g.transform(AffineTransform.getRotateInstance(angle, centerX, centerY));
        final int x = centerX - TILE_WIDTH / 2;
        final int y = centerY - TILE_HEIGHT / 2;
        g.setColor(new Color(19, 43, 73, 22));
        g.fill(new RoundRectangle2D.Float(x, y + 4, TILE_WIDTH, TILE_HEIGHT, 18, 18));
        g.setColor(Theme.WHITE);
        g.fill(new RoundRectangle2D.Float(x, y, TILE_WIDTH, TILE_HEIGHT, 18, 18));
        g.setColor(fill);
        g.fill(new RoundRectangle2D.Float(x + 8, y + 8, TILE_WIDTH - 16, 88, 12, 12));
        Icons.paint(g, glyph, centerX - 20, y + 32, 40, ink);
        g.setColor(Theme.NAVY);
        g.setFont(Theme.sans(Font.BOLD, 17));
        g.drawString(price, x + 12, y + 122);
        g.setColor(Theme.LINE);
        g.fillRoundRect(x + 12, y + 132, 70, 7, 7, 7);
        g.dispose();
    }
}
