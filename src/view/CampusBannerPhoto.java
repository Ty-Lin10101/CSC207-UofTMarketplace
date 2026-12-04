package view;

import javax.imageio.ImageIO;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

/** The campus photograph shown beside the Browse search controls. */
final class CampusBannerPhoto extends JLabel {
    private final Color fadeColor;
    private final Color transparentFadeColor;
    private Campus campus = Campus.ST_GEORGE;

    CampusBannerPhoto(Color fadeColor) {
        this.fadeColor = fadeColor;
        this.transparentFadeColor = new Color(fadeColor.getRed(), fadeColor.getGreen(), fadeColor.getBlue(), 0);
        setPreferredSize(new Dimension(310, 224));
        setMinimumSize(new Dimension(155, 224));
    }

    void showCampus(String selectedCampus) {
        if ("Mississauga".equals(selectedCampus)) {
            campus = Campus.MISSISSAUGA;
        } else if ("Scarborough".equals(selectedCampus)) {
            campus = Campus.SCARBOROUGH;
        } else {
            campus = Campus.ST_GEORGE;
        }
        getAccessibleContext().setAccessibleName(campus.name + " campus photo");
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        BufferedImage photo = campus.photo;
        int width = getWidth();
        int height = getHeight();
        if (photo == null || width <= 0 || height <= 0) {
            return;
        }

        double scale = Math.max((double) width / photo.getWidth(), (double) height / photo.getHeight());
        int imageWidth = (int) Math.ceil(scale * photo.getWidth());
        int imageHeight = (int) Math.ceil(scale * photo.getHeight());

        Graphics2D g = (Graphics2D) graphics.create();
        // Keep the banner's rounded right corners while the left joins the banner background.
        int corner = MarketplaceStyle.CORNER;
        g.clip(MarketplaceStyle.roundedShape(-corner, 0, width + corner, height));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(photo, (width - imageWidth) / 2, (height - imageHeight) / 2,
                imageWidth, imageHeight, null);

        float fadeWidth = Math.min(width * 0.35f, 145f);
        g.setPaint(new GradientPaint(0, 0, fadeColor, fadeWidth, 0, transparentFadeColor));
        g.fillRect(0, 0, (int) Math.ceil(fadeWidth), height);
        g.dispose();
    }

    private enum Campus {
        ST_GEORGE("St. George", "st-george.jpg"),
        MISSISSAUGA("Mississauga", "mississauga.jpg"),
        SCARBOROUGH("Scarborough", "scarborough.jpg");

        private final String name;
        private final BufferedImage photo;

        Campus(String name, String fileName) {
            this.name = name;
            this.photo = loadPhoto(fileName);
        }

        private static BufferedImage loadPhoto(String fileName) {
            URL resource = CampusBannerPhoto.class.getResource("/campus/" + fileName);
            if (resource == null) {
                return null;
            }
            try {
                return ImageIO.read(resource);
            } catch (IOException exception) {
                return null;
            }
        }
    }
}
