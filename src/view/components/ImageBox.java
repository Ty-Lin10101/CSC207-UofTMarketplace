package view.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.swing.JComponent;

/**
 * Shows a listing photo cropped to fill its box, or a soft coloured placeholder with a
 * category picture when there is no photo. Loaded photos are cached.
 */
public class ImageBox extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final int CACHE_SIZE = 64;
    private static final Map<String, BufferedImage> CACHE = Collections.synchronizedMap(
            new LinkedHashMap<String, BufferedImage>(CACHE_SIZE, 0.75f, true) {
                private static final long serialVersionUID = 1L;

                @Override
                protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) {
                    return size() > CACHE_SIZE;
                }
            });
    private static final Color[][] PALETTES = {
        {new Color(0xE6EDFA), new Color(0x5B7BC0)},
        {new Color(0xEAF4EC), new Color(0x4C8A62)},
        {new Color(0xFBF0E4), new Color(0xB57A3C)},
        {new Color(0xF3ECF8), new Color(0x8462A8)},
        {new Color(0xE7F3F5), new Color(0x3E8792)},
        {new Color(0xFBEDEE), new Color(0xB2566A)},
    };
    private static final double ICON_SHARE = 0.34;
    private static final int MAX_ICON = 72;

    private final int cornerRadius;
    private final boolean roundBottom;
    private String imagePath;
    private String category = "";
    private boolean selected;

    /**
     * Creates an image box.
     *
     * @param cornerRadius corner rounding in pixels
     * @param roundBottom whether the bottom corners are rounded too (false for the top of a card)
     */
    public ImageBox(int cornerRadius, boolean roundBottom) {
        this.cornerRadius = cornerRadius;
        this.roundBottom = roundBottom;
    }

    /**
     * Changes what is shown.
     *
     * @param path the photo file, or null for a placeholder
     * @param newCategory the listing's category, which picks the placeholder
     */
    public void setImage(String path, String newCategory) {
        this.imagePath = path;
        if (newCategory == null) {
            this.category = "";
        }
        else {
            this.category = newCategory;
        }
        repaint();
    }

    /**
     * Draws a blue outline, for the chosen thumbnail in a gallery.
     *
     * @param value whether this box is selected
     */
    public void setSelected(boolean value) {
        this.selected = value;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return new Dimension(240, 150);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        final int width = getWidth();
        final int height = getHeight();
        final Shape clip = outline(width, height);
        g.clip(clip);
        final BufferedImage image = load(imagePath);
        if (image == null) {
            paintPlaceholder(g, width, height);
        }
        else {
            final double scale = Math.max((double) width / image.getWidth(), (double) height / image.getHeight());
            final int drawWidth = (int) Math.ceil(image.getWidth() * scale);
            final int drawHeight = (int) Math.ceil(image.getHeight() * scale);
            g.drawImage(image, (width - drawWidth) / 2, (height - drawHeight) / 2, drawWidth, drawHeight, null);
        }
        g.dispose();
        if (selected) {
            final Graphics2D ring = (Graphics2D) graphics.create();
            Theme.smooth(ring);
            ring.setColor(Theme.BLUE);
            ring.setStroke(new java.awt.BasicStroke(2.5f));
            ring.draw(new RoundRectangle2D.Float(1.25f, 1.25f, width - 2.5f, height - 2.5f,
                    cornerRadius * 2f, cornerRadius * 2f));
            ring.dispose();
        }
    }

    private Shape outline(int width, int height) {
        final float arc = cornerRadius * 2f;
        if (roundBottom) {
            return new RoundRectangle2D.Float(0, 0, width, height, arc, arc);
        }
        // Rounded top corners only: extend the rounded shape below the box so its bottom corners are cut off.
        return new RoundRectangle2D.Float(0, 0, width, height + arc, arc, arc);
    }

    private void paintPlaceholder(Graphics2D g, int width, int height) {
        final Color[] palette = PALETTES[Math.floorMod(category.hashCode(), PALETTES.length)];
        g.setColor(palette[0]);
        g.fillRect(0, 0, width, height);
        // A large faint circle behind the icon gives the placeholder some depth.
        final int circle = (int) (Math.min(width, height) * 0.62);
        g.setColor(Theme.mix(palette[0], Theme.WHITE, 0.45));
        g.fillOval((width - circle) / 2, (height - circle) / 2, circle, circle);
        final int icon = Math.min(MAX_ICON, (int) (Math.min(width, height) * ICON_SHARE));
        Icons.paint(g, Icons.forCategory(category), (width - icon) / 2, (height - icon) / 2, icon, palette[1]);
    }

    private static BufferedImage load(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        BufferedImage image = CACHE.get(path);
        if (image == null && !CACHE.containsKey(path)) {
            try {
                image = ImageIO.read(new File(path));
            }
            catch (IOException exception) {
                image = null;
            }
            CACHE.put(path, image);
        }
        return image;
    }
}
