package view;

import javax.imageio.ImageIO;
import javax.swing.JLabel;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

/** The campus photograph shown beside the Browse search controls. */
final class CampusBannerPhoto extends JLabel {
    private Campus campus = Campus.ST_GEORGE;

    CampusBannerPhoto() {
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
        if (photo == null) {
            return;
        }
        int width = getWidth();
        int height = getHeight();
        double scale = Math.max((double) width / photo.getWidth(), (double) height / photo.getHeight());
        int imageWidth = (int) Math.ceil(scale * photo.getWidth());
        int imageHeight = (int) Math.ceil(scale * photo.getHeight());

        Graphics2D g = (Graphics2D) graphics.create();
        // Keep the banner's rounded right corners while the left joins the navy panel.
        int corner = MarketplaceStyle.CORNER;
        g.clip(MarketplaceStyle.roundedShape(-corner, 0, width + corner, height));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int y = (int) Math.round((height - imageHeight) * campus.verticalAlignment);
        g.drawImage(photo, (width - imageWidth) / 2, y, imageWidth, imageHeight, null);
        g.dispose();
    }

    private enum Campus {
        ST_GEORGE("St. George", "st-george.jpg", 0.16),
        MISSISSAUGA("Mississauga", "mississauga.jpg", 0.5),
        SCARBOROUGH("Scarborough", "scarborough.jpg", 0.5);

        private final String name;
        private final BufferedImage photo;
        private final double verticalAlignment;

        Campus(String name, String fileName, double verticalAlignment) {
            this.name = name;
            this.verticalAlignment = verticalAlignment;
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
