package view;

import use_case.create_listing.CreateListingOutputData;
import interface_adapter.ViewListingDetails.ViewListingDetailsViewModel;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

public final class PublishedListingView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int PREVIEW_WIDTH = 420;
    private static final int PREVIEW_HEIGHT = 200;

    private final JTextArea title = readOnlyText(1);
    private final JTextArea details = readOnlyText(6);
    private final JComboBox<String> photoChoice = new JComboBox<>();
    private final JLabel photoPreview = new JLabel("", SwingConstants.CENTER);
    private List<String> photos = List.of();
    private SwingWorker<ImageIcon, Void> photoLoader;

    public PublishedListingView(Runnable showHome) {
        super(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        add(title, BorderLayout.NORTH);

        photoPreview.setPreferredSize(new Dimension(PREVIEW_WIDTH, PREVIEW_HEIGHT));
        photoChoice.addActionListener(event -> showPhoto());
        JPanel gallery = new JPanel(new BorderLayout(0, 8));
        gallery.add(photoPreview, BorderLayout.CENTER);
        gallery.add(photoChoice, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.add(new JScrollPane(details), BorderLayout.CENTER);
        content.add(gallery, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);

        JButton back = new JButton("Back to Marketplace");
        back.addActionListener(event -> showHome.run());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.add(back);
        add(actions, BorderLayout.SOUTH);
    }

    public void setListing(CreateListingOutputData listing) {
        title.setText(listing.getTitle());
        String price = NumberFormat.getCurrencyInstance(Locale.CANADA).format(listing.getPrice());
        details.setText("Listing #" + listing.getListingId() + "  |  " + listing.getStatus() + "  |  " + price
                + "\n" + listing.getCategory() + "  |  " + listing.getCondition() + "  |  " + listing.getCampus()
                + "\nSeller: " + listing.getSellerName() + "\n\n" + listing.getDescription());
        details.setCaretPosition(0);

        setPhotos(listing.getPhotos());
    }

    public void setListing(ViewListingDetailsViewModel listing) {
        title.setText(listing.getTitle());
        details.setText("Listing #" + listing.getId() + "  |  " + listing.getStatusText() + "  |  "
                + listing.getPriceText() + "\n" + String.join(", ", listing.getCategories()) + "  |  "
                + listing.getCondition() + "  |  " + listing.getCampus() + "\nSeller: " + listing.getSellerName()
                + "  |  Rating: " + listing.getSellerRatingText() + "\n\n" + listing.getDescription());
        details.setCaretPosition(0);
        setPhotos(listing.getImageGallery());
    }

    private void setPhotos(List<String> gallery) {
        photoChoice.removeAllItems();
        photos = gallery;
        for (int index = 0; index < photos.size(); index++) {
            photoChoice.addItem("Photo " + (index + 1));
        }
        photoChoice.setVisible(photos.size() > 1);
        showPhoto();
    }

    private void showPhoto() {
        if (photoLoader != null) {
            photoLoader.cancel(true);
            photoLoader = null;
        }
        photoPreview.setIcon(null);
        int index = photoChoice.getSelectedIndex();
        if (index < 0) {
            photoPreview.setText("No photos");
            return;
        }

        String location = photos.get(index);
        photoPreview.setText("Loading photo...");
        photoLoader = new SwingWorker<ImageIcon, Void>() {
            @Override
            protected ImageIcon doInBackground() throws IOException {
                return loadPhoto(location);
            }

            @Override
            protected void done() {
                if (photoLoader != this) {
                    return;
                }
                try {
                    ImageIcon icon = get();
                    photoPreview.setText(icon == null ? "Photo unavailable" : "");
                    photoPreview.setIcon(icon);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    photoPreview.setText("Photo unavailable");
                } catch (ExecutionException exception) {
                    photoPreview.setText("Photo unavailable");
                }
            }
        };
        photoLoader.execute();
    }

    private static ImageIcon loadPhoto(String location) throws IOException {
        final BufferedImage image;
        if (location.startsWith("https://") || location.startsWith("http://")) {
            URLConnection connection = URI.create(location).toURL().openConnection();
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(10_000);
            try (InputStream input = connection.getInputStream()) {
                image = ImageIO.read(input);
            }
        } else {
            image = ImageIO.read(new File(location));
        }
        if (image == null) {
            return null;
        }
        double scale = Math.min(1.0, Math.min((double) PREVIEW_WIDTH / image.getWidth(),
                (double) PREVIEW_HEIGHT / image.getHeight()));
        int width = Math.max(1, (int) (scale * image.getWidth()));
        int height = Math.max(1, (int) (scale * image.getHeight()));
        return new ImageIcon(image.getScaledInstance(width, height, Image.SCALE_SMOOTH));
    }

    private static JTextArea readOnlyText(int rows) {
        JTextArea text = new JTextArea(rows, 40);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        return text;
    }
}
