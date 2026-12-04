package view;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/** A keyboard-accessible listing card backed by an existing navigation action. */
final class ListingCard extends JButton {
    ListingCard(String title, double price, String details, String photo, Runnable open) {
        super();
        String name = title == null || title.isBlank() ? "Untitled listing" : title;
        setLayout(new BorderLayout());
        setOpaque(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(MarketplaceStyle.outline(MarketplaceStyle.LINE));
        setPreferredSize(new Dimension(190, 240));
        getAccessibleContext().setAccessibleName(open == null ? name : "View listing: " + name);

        add(new Photo(photo), BorderLayout.CENTER);
        JPanel caption = new JPanel(new GridLayout(0, 1, 0, 4));
        caption.setBackground(MarketplaceStyle.SURFACE);
        caption.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        caption.add(MarketplaceStyle.label(name, 14, Font.BOLD, MarketplaceStyle.INK));
        String amount = NumberFormat.getCurrencyInstance(Locale.CANADA).format(price);
        caption.add(MarketplaceStyle.label(amount, 20, Font.BOLD, MarketplaceStyle.NAVY));
        if (details != null && !details.isBlank()) {
            caption.add(MarketplaceStyle.label(details, 12, Font.PLAIN, MarketplaceStyle.MUTED));
        }
        add(caption, BorderLayout.SOUTH);
        if (open == null) {
            setEnabled(false);
            setCursor(Cursor.getDefaultCursor());
        } else {
            addActionListener(event -> open.run());
        }
    }

    @Override
    protected void paintChildren(Graphics graphics) {
        Graphics2D clipped = (Graphics2D) graphics.create();
        clipped.clip(MarketplaceStyle.roundedShape(1, 1, getWidth() - 2, getHeight() - 2));
        super.paintChildren(clipped);
        clipped.dispose();
    }

    @Override
    protected void paintBorder(Graphics graphics) {
        Color outline = hasFocus() ? MarketplaceStyle.BLUE
                : getModel().isRollover() ? MarketplaceStyle.MUTED : MarketplaceStyle.LINE;
        MarketplaceStyle.paintSurface(graphics, getWidth(), getHeight(), null, outline);
    }

    private static final class Photo extends JComponent {
        private BufferedImage image;

        Photo(String source) {
            if (source != null && !source.isBlank()) {
                new SwingWorker<BufferedImage, Void>() {
                    @Override
                    protected BufferedImage doInBackground() throws IOException {
                        return read(source);
                    }

                    @Override
                    protected void done() {
                        try {
                            image = get();
                            repaint();
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                        } catch (ExecutionException exception) {
                            // The card keeps its fallback when a photo cannot be loaded.
                        }
                    }
                }.execute();
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setColor(MarketplaceStyle.MEDIA);
            g.fillRect(0, 0, getWidth(), getHeight());
            if (image == null) {
                paintPlaceholder(g);
            } else {
                double scale = Math.max((double) getWidth() / image.getWidth(),
                        (double) getHeight() / image.getHeight());
                int width = (int) Math.ceil(scale * image.getWidth());
                int height = (int) Math.ceil(scale * image.getHeight());
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(image, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
            }
            g.dispose();
        }

        private void paintPlaceholder(Graphics2D g) {
            g.translate(getWidth() / 2 - 14, getHeight() / 2 - 11);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(MarketplaceStyle.MUTED);
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(0, 0, 28, 22, 5, 5);
            g.drawOval(6, 5, 4, 4);
            g.drawPolyline(new int[]{1, 9, 13, 19, 27}, new int[]{18, 11, 15, 9, 17}, 5);
        }

        private static BufferedImage read(String source) throws IOException {
            if (source.startsWith("https://") || source.startsWith("http://")) {
                URLConnection connection = URI.create(source).toURL().openConnection();
                connection.setConnectTimeout(3500);
                connection.setReadTimeout(3500);
                try (InputStream stream = connection.getInputStream()) {
                    return ImageIO.read(stream);
                }
            }
            return ImageIO.read(new File(source));
        }
    }
}
