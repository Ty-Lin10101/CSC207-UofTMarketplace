package view.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;

/**
 * One square in the Sell form's photo row: either a chosen photo with a remove button in
 * its corner, or the dashed "Add photos" tile.
 *
 * @author Tony Lin
 */
public class PhotoTile extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final int SIZE = 92;
    private static final int REMOVE = 22;
    private static final int REMOVE_MARGIN = 5;
    private static final float[] DASH = {5f, 4f};

    private final ImageBox image;
    private final boolean addTile;
    private boolean hover;

    private PhotoTile(String path, boolean addTile, Runnable onClick) {
        this.addTile = addTile;
        setLayout(null);
        if (addTile) {
            image = null;
            setToolTipText("Add JPG or PNG photos");
        }
        else {
            image = new ImageBox(Theme.SMALL_RADIUS, true);
            image.setImage(path, "");
            image.setBounds(0, 0, SIZE, SIZE);
            add(image);
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        final MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent event) {
                hover = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                if (PhotoTile.this.addTile || inRemoveButton(event.getPoint())) {
                    onClick.run();
                }
            }
        };
        addMouseListener(mouse);
    }

    /**
     * Creates a tile showing a chosen photo.
     *
     * @param path the photo file
     * @param onRemove called when its remove button is clicked
     * @return the tile
     */
    public static PhotoTile photo(String path, Runnable onRemove) {
        return new PhotoTile(path, false, onRemove);
    }

    /**
     * Creates the "Add photos" tile.
     *
     * @param onAdd called when it's clicked
     * @return the tile
     */
    public static PhotoTile addButton(Runnable onAdd) {
        return new PhotoTile(null, true, onAdd);
    }

    private boolean inRemoveButton(Point point) {
        return point.x >= SIZE - REMOVE - REMOVE_MARGIN && point.y <= REMOVE + REMOVE_MARGIN;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(SIZE, SIZE);
    }

    @Override
    protected void paintChildren(Graphics graphics) {
        super.paintChildren(graphics);
        if (addTile) {
            return;
        }
        // The remove button sits on top of the photo.
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        final int x = SIZE - REMOVE - REMOVE_MARGIN;
        g.setColor(new Color(16, 38, 74, 200));
        g.fill(new Ellipse2D.Float(x, REMOVE_MARGIN, REMOVE, REMOVE));
        Icons.paint(g, Icons.Glyph.CLOSE, x + 4, REMOVE_MARGIN + 4, REMOVE - 8, Theme.WHITE);
        g.dispose();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (!addTile) {
            return;
        }
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        final RoundRectangle2D shape = new RoundRectangle2D.Float(1, 1, SIZE - 2f, SIZE - 2f,
                Theme.SMALL_RADIUS * 2f, Theme.SMALL_RADIUS * 2f);
        if (hover) {
            g.setColor(Theme.TINT);
        }
        else {
            g.setColor(Theme.WHITE);
        }
        g.fill(shape);
        if (hover) {
            g.setColor(Theme.BLUE);
        }
        else {
            g.setColor(Theme.HOVER_LINE);
        }
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, DASH, 0f));
        g.draw(shape);
        Icons.paint(g, Icons.Glyph.PHOTO, SIZE / 2 - 12, 22, 24, Theme.BLUE);
        g.setFont(Theme.sans(Font.BOLD, 12.5f));
        g.setColor(Theme.BLUE);
        final FontMetrics metrics = g.getFontMetrics();
        final String label = "Add photos";
        g.drawString(label, (SIZE - metrics.stringWidth(label)) / 2, 66);
        g.dispose();
    }
}
