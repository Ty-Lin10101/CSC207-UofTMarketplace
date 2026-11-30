package view.components;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;
import javax.swing.JComponent;

/** A round profile picture, or the person's initials when there is no picture. */
public class Avatar extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final double TEXT_SHARE = 0.38;

    private final int diameter;
    private String initials = "";
    private BufferedImage picture;

    /**
     * Creates an avatar.
     *
     * @param diameter the size in pixels
     */
    public Avatar(int diameter) {
        this.diameter = diameter;
    }

    /**
     * Shows a person.
     *
     * @param name their name, used for initials
     * @param picturePath their picture file, or blank
     */
    public void setPerson(String name, String picturePath) {
        this.initials = initialsOf(name);
        this.picture = null;
        if (picturePath != null && !picturePath.isBlank()) {
            try {
                this.picture = ImageIO.read(new File(picturePath));
            }
            catch (IOException exception) {
                this.picture = null;
            }
        }
        repaint();
    }

    /**
     * Shows a picture that was just chosen, before it's saved.
     *
     * @param image the picture
     */
    public void setPicture(BufferedImage image) {
        this.picture = image;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(diameter, diameter);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        final Ellipse2D circle = new Ellipse2D.Float(0, 0, diameter, diameter);
        if (picture == null) {
            g.setColor(Theme.TINT);
            g.fill(circle);
            g.setColor(Theme.BLUE);
            g.setFont(Theme.sans(Font.BOLD, (float) (diameter * TEXT_SHARE)));
            final FontMetrics metrics = g.getFontMetrics();
            g.drawString(initials, (diameter - metrics.stringWidth(initials)) / 2,
                    (diameter - metrics.getHeight()) / 2 + metrics.getAscent());
        }
        else {
            g.clip(circle);
            final double scale = Math.max((double) diameter / picture.getWidth(),
                    (double) diameter / picture.getHeight());
            final int width = (int) Math.ceil(picture.getWidth() * scale);
            final int height = (int) Math.ceil(picture.getHeight() * scale);
            g.drawImage(picture, (diameter - width) / 2, (diameter - height) / 2, width, height, null);
        }
        g.dispose();
    }

    private static String initialsOf(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        final String[] words = name.trim().split("\\s+");
        final StringBuilder result = new StringBuilder();
        result.append(Character.toUpperCase(words[0].charAt(0)));
        if (words.length > 1) {
            result.append(Character.toUpperCase(words[words.length - 1].charAt(0)));
        }
        return result.toString();
    }
}
