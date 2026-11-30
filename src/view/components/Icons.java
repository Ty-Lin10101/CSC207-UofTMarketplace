package view.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Locale;

import javax.swing.Icon;

/**
 * Small line icons drawn with Java2D, so they stay sharp at any size and need no image files.
 * Each icon is drawn on a 24 by 24 grid and scaled to the requested size.
 *
 * @author Tony Lin
 */
public final class Icons {
    private static final float GRID = 24f;
    private static final float STROKE = 1.8f;

    /** The shapes this class can draw. */
    public enum Glyph {
        SEARCH, BOOKMARK, BOOKMARK_FILLED, PLUS, USER, LOGOUT, PIN, ARROW_LEFT, PHOTO, STAR, TAG,
        GRID, CHEVRON_DOWN, CLOSE, CHECK, BOOK, LAPTOP, SOFA, SHIRT, BIKE, MUG, BOX, CHAT, SPARK
    }

    private Icons() {
    }

    /**
     * Creates an icon.
     *
     * @param glyph which shape
     * @param size width and height in pixels
     * @param color line colour
     * @return the icon
     */
    public static Icon of(Glyph glyph, int size, Color color) {
        return new GlyphIcon(glyph, size, color);
    }

    /**
     * Picks a picture for a listing category, used when a listing has no photo.
     *
     * @param category the category name
     * @return a matching glyph
     */
    public static Glyph forCategory(String category) {
        final String name;
        if (category == null) {
            name = "";
        }
        else {
            name = category.toLowerCase(Locale.ROOT);
        }
        Glyph glyph = Glyph.BOX;
        if (name.contains("book")) {
            glyph = Glyph.BOOK;
        }
        else if (name.contains("electr")) {
            glyph = Glyph.LAPTOP;
        }
        else if (name.contains("furn")) {
            glyph = Glyph.SOFA;
        }
        else if (name.contains("cloth")) {
            glyph = Glyph.SHIRT;
        }
        else if (name.contains("bike")) {
            glyph = Glyph.BIKE;
        }
        else if (name.contains("kitchen") || name.contains("home")) {
            glyph = Glyph.MUG;
        }
        return glyph;
    }

    /**
     * Draws a glyph directly.
     *
     * @param graphics where to draw
     * @param glyph which shape
     * @param x left edge
     * @param y top edge
     * @param size width and height
     * @param color line colour
     */
    public static void paint(Graphics2D graphics, Glyph glyph, int x, int y, int size, Color color) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        g.translate(x, y);
        g.scale(size / GRID, size / GRID);
        g.setColor(color);
        g.setStroke(new BasicStroke(STROKE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        draw(g, glyph);
        g.dispose();
    }

    private static void draw(Graphics2D g, Glyph glyph) {
        final Path2D p = new Path2D.Float();
        switch (glyph) {
            case SEARCH:
                g.draw(new Ellipse2D.Float(4, 4, 13, 13));
                g.draw(new Line2D.Float(15.5f, 15.5f, 20, 20));
                break;
            case BOOKMARK:
            case BOOKMARK_FILLED:
                p.moveTo(6.5, 4);
                p.lineTo(17.5, 4);
                p.lineTo(17.5, 20);
                p.lineTo(12, 16);
                p.lineTo(6.5, 20);
                p.closePath();
                if (glyph == Glyph.BOOKMARK_FILLED) {
                    g.fill(p);
                }
                g.draw(p);
                break;
            case PLUS:
                g.draw(new Line2D.Float(12, 5, 12, 19));
                g.draw(new Line2D.Float(5, 12, 19, 12));
                break;
            case USER:
                g.draw(new Ellipse2D.Float(8, 4, 8, 8));
                g.draw(new Arc2D.Float(4.5f, 13.5f, 15, 13, 0, 180, Arc2D.OPEN));
                break;
            case LOGOUT:
                p.moveTo(10, 4);
                p.lineTo(5, 4);
                p.lineTo(5, 20);
                p.lineTo(10, 20);
                g.draw(p);
                g.draw(new Line2D.Float(10, 12, 20, 12));
                p.reset();
                p.moveTo(16, 8);
                p.lineTo(20, 12);
                p.lineTo(16, 16);
                g.draw(p);
                break;
            case PIN:
                p.moveTo(12, 21);
                p.curveTo(12, 21, 5, 14.5, 5, 9.5);
                p.curveTo(5, 5.5, 8.2, 3, 12, 3);
                p.curveTo(15.8, 3, 19, 5.5, 19, 9.5);
                p.curveTo(19, 14.5, 12, 21, 12, 21);
                p.closePath();
                g.draw(p);
                g.draw(new Ellipse2D.Float(9.5f, 7, 5, 5));
                break;
            case ARROW_LEFT:
                g.draw(new Line2D.Float(19, 12, 5, 12));
                p.moveTo(11, 6);
                p.lineTo(5, 12);
                p.lineTo(11, 18);
                g.draw(p);
                break;
            case PHOTO:
                g.draw(new RoundRectangle2D.Float(3.5f, 5, 17, 14, 3, 3));
                g.draw(new Ellipse2D.Float(7, 8, 3.5f, 3.5f));
                p.moveTo(4, 17);
                p.lineTo(9.5f, 12.5f);
                p.lineTo(13, 15.5f);
                p.lineTo(16, 13);
                p.lineTo(20, 16.5f);
                g.draw(p);
                break;
            case STAR:
                star(p);
                g.fill(p);
                break;
            case TAG:
                p.moveTo(3.5, 12.5);
                p.lineTo(12.5, 3.5);
                p.lineTo(20.5, 3.5);
                p.lineTo(20.5, 11.5);
                p.lineTo(11.5, 20.5);
                p.closePath();
                g.draw(p);
                g.fill(new Ellipse2D.Float(15, 7, 2.6f, 2.6f));
                break;
            case GRID:
                g.draw(new RoundRectangle2D.Float(4, 4, 7, 7, 2, 2));
                g.draw(new RoundRectangle2D.Float(13, 4, 7, 7, 2, 2));
                g.draw(new RoundRectangle2D.Float(4, 13, 7, 7, 2, 2));
                g.draw(new RoundRectangle2D.Float(13, 13, 7, 7, 2, 2));
                break;
            case CHEVRON_DOWN:
                p.moveTo(7, 10);
                p.lineTo(12, 15);
                p.lineTo(17, 10);
                g.draw(p);
                break;
            case CLOSE:
                g.draw(new Line2D.Float(6, 6, 18, 18));
                g.draw(new Line2D.Float(18, 6, 6, 18));
                break;
            case CHECK:
                p.moveTo(5, 12.5);
                p.lineTo(10, 17.5);
                p.lineTo(19, 7);
                g.draw(p);
                break;
            case BOOK:
                p.moveTo(12, 6.5);
                p.curveTo(9.5, 4.8, 6.5, 4.5, 3.5, 5);
                p.lineTo(3.5, 18.5);
                p.curveTo(6.5, 18, 9.5, 18.3, 12, 20);
                p.curveTo(14.5, 18.3, 17.5, 18, 20.5, 18.5);
                p.lineTo(20.5, 5);
                p.curveTo(17.5, 4.5, 14.5, 4.8, 12, 6.5);
                p.closePath();
                g.draw(p);
                g.draw(new Line2D.Float(12, 6.5f, 12, 20));
                break;
            case LAPTOP:
                g.draw(new RoundRectangle2D.Float(5, 5, 14, 10, 2, 2));
                p.moveTo(2.5, 18.5);
                p.lineTo(21.5, 18.5);
                g.draw(p);
                break;
            case SOFA:
                p.moveTo(5, 11);
                p.lineTo(5, 8);
                p.curveTo(5, 6.5, 6, 6, 7, 6);
                p.lineTo(17, 6);
                p.curveTo(18, 6, 19, 6.5, 19, 8);
                p.lineTo(19, 11);
                g.draw(p);
                g.draw(new RoundRectangle2D.Float(3, 11, 18, 6, 3, 3));
                g.draw(new Line2D.Float(5.5f, 17, 5.5f, 19.5f));
                g.draw(new Line2D.Float(18.5f, 17, 18.5f, 19.5f));
                break;
            case SHIRT:
                p.moveTo(8.5, 4);
                p.lineTo(3.5, 7.5);
                p.lineTo(5.5, 11);
                p.lineTo(7.5, 10);
                p.lineTo(7.5, 20);
                p.lineTo(16.5, 20);
                p.lineTo(16.5, 10);
                p.lineTo(18.5, 11);
                p.lineTo(20.5, 7.5);
                p.lineTo(15.5, 4);
                p.curveTo(14.5, 6, 9.5, 6, 8.5, 4);
                p.closePath();
                g.draw(p);
                break;
            case BIKE:
                g.draw(new Ellipse2D.Float(2.5f, 12, 7, 7));
                g.draw(new Ellipse2D.Float(14.5f, 12, 7, 7));
                p.moveTo(6, 15.5);
                p.lineTo(10, 9);
                p.lineTo(16, 9);
                p.lineTo(18, 15.5);
                p.moveTo(10, 9);
                p.lineTo(12.5, 15.5);
                p.lineTo(16, 9);
                p.moveTo(8.5, 6.5);
                p.lineTo(11, 6.5);
                g.draw(p);
                break;
            case MUG:
                p.moveTo(5, 7);
                p.lineTo(16, 7);
                p.lineTo(16, 16);
                p.curveTo(16, 18.5, 14.5, 20, 12, 20);
                p.lineTo(9, 20);
                p.curveTo(6.5, 20, 5, 18.5, 5, 16);
                p.closePath();
                g.draw(p);
                g.draw(new Arc2D.Float(13, 9, 7, 6, -90, 180, Arc2D.OPEN));
                g.draw(new Line2D.Float(9, 3.5f, 9, 4.5f));
                g.draw(new Line2D.Float(12, 3.5f, 12, 4.5f));
                break;
            case CHAT:
                p.moveTo(4, 6);
                p.curveTo(4, 4.9, 4.9, 4, 6, 4);
                p.lineTo(18, 4);
                p.curveTo(19.1, 4, 20, 4.9, 20, 6);
                p.lineTo(20, 14);
                p.curveTo(20, 15.1, 19.1, 16, 18, 16);
                p.lineTo(10, 16);
                p.lineTo(6, 20);
                p.lineTo(6, 16);
                p.curveTo(4.9, 16, 4, 15.1, 4, 14);
                p.closePath();
                g.draw(p);
                break;
            case SPARK:
                p.moveTo(12, 3);
                p.curveTo(12.8, 8.5, 15.5, 11.2, 21, 12);
                p.curveTo(15.5, 12.8, 12.8, 15.5, 12, 21);
                p.curveTo(11.2, 15.5, 8.5, 12.8, 3, 12);
                p.curveTo(8.5, 11.2, 11.2, 8.5, 12, 3);
                p.closePath();
                g.fill(p);
                break;
            default:
                p.moveTo(3.5, 8);
                p.lineTo(12, 3.5);
                p.lineTo(20.5, 8);
                p.lineTo(20.5, 16.5);
                p.lineTo(12, 21);
                p.lineTo(3.5, 16.5);
                p.closePath();
                p.moveTo(3.5, 8);
                p.lineTo(12, 12.5);
                p.lineTo(20.5, 8);
                p.moveTo(12, 12.5);
                p.lineTo(12, 21);
                g.draw(p);
                break;
        }
    }

    private static void star(Path2D path) {
        final int points = 10;
        final double outer = 9.5;
        final double inner = 4.2;
        for (int i = 0; i < points; i++) {
            final double radius;
            if (i % 2 == 0) {
                radius = outer;
            }
            else {
                radius = inner;
            }
            final double angle = Math.PI * i / (points / 2.0) - Math.PI / 2;
            final double x = 12 + radius * Math.cos(angle);
            final double y = 12.5 + radius * Math.sin(angle);
            if (i == 0) {
                path.moveTo(x, y);
            }
            else {
                path.lineTo(x, y);
            }
        }
        path.closePath();
    }

    /** An {@link Icon} that draws one glyph. */
    private static final class GlyphIcon implements Icon {
        private final Glyph glyph;
        private final int size;
        private final Color color;

        GlyphIcon(Glyph glyph, int size, Color color) {
            this.glyph = glyph;
            this.size = size;
            this.color = color;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Color paint = color;
            if (component != null && !component.isEnabled()) {
                paint = Theme.mix(color, Theme.WHITE, 0.5);
            }
            Icons.paint((Graphics2D) graphics, glyph, x, y, size, paint);
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }
}
