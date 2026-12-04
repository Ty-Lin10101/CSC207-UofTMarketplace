package view;

import interface_adapter.ViewListingDetails.ViewListingDetailsController;
import interface_adapter.ViewListingDetails.ViewListingDetailsViewModel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.awt.RenderingHints;
import java.net.MalformedURLException;
import java.net.URI;
import java.util.List;

import static view.MarketplaceStyle.PAPER;
import static view.MarketplaceStyle.NAVY;
import static view.MarketplaceStyle.BLUE;
import static view.MarketplaceStyle.INK;
import static view.MarketplaceStyle.MUTED;
import static view.MarketplaceStyle.LINE;

/** Listing page styled after the detail screen in uoft-marketplace-prototype.html. */
public final class ViewListingDetailsView extends JPanel implements PropertyChangeListener {
    private static final long serialVersionUID = 1L;
    // The photo column gets 1.28 parts of the width for every 1 part the card gets, like the prototype.
    private static final double PHOTO_SHARE = 1.28;
    private static final double PHOTO_ASPECT = 4.0 / 3.0;
    private static final int THUMB_WIDTH = 72;
    private static final int THUMB_HEIGHT = 55;

    // Colours from the prototype's :root variables.
    private static final Color PHOTO_BACKGROUND = new Color(0xE9EDF4);
    private static final Color DESCRIPTION = new Color(0x3D4B64);

    private final JLabel status = new JLabel();
    private final JLabel category = new JLabel();
    private final JTextArea title = new JTextArea();
    private final JLabel price = new JLabel();
    private final JLabel condition = new JLabel();
    private final JLabel campus = new JLabel();
    private final JTextArea description = new JTextArea();
    private final JPanel actions = new JPanel(new BorderLayout());
    private final JLabel avatar = new JLabel("", SwingConstants.CENTER);
    private final JLabel sellerName = new JLabel();
    private final JLabel sellerRating = MarketplaceStyle.ratingLabel("", MUTED);
    private final JLabel photoPreview = new JLabel("", SwingConstants.CENTER);
    private final JPanel thumbnails = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JPanel photoFrame = MarketplaceStyle.panel(new BorderLayout(), PHOTO_BACKGROUND, LINE, 0);
    private ImageIcon currentPhoto;
    private final ViewListingDetailsViewModel viewModel;
    private final ViewListingDetailsController controller;
    private List<String> photos = List.of();

    public ViewListingDetailsView(ViewListingDetailsViewModel viewModel,
                                  ViewListingDetailsController controller, Runnable showHome,
                                  Runnable showSellerProfile) {
        super(new BorderLayout(0, 18));
        this.viewModel = viewModel;
        this.controller = controller;
        viewModel.addPropertyChangeListener(this);
        setBackground(PAPER);
        setBorder(BorderFactory.createEmptyBorder(16, 24, 20, 24));

        JButton back = MarketplaceStyle.button("Back to Marketplace", MarketplaceStyle.ButtonKind.NAVIGATION);
        back.addActionListener(event -> showHome.run());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        top.setOpaque(false);
        top.add(back);
        add(top, BorderLayout.NORTH);

        JPanel detail = MarketplaceStyle.page(new GridBagLayout());
        detail.setOpaque(false);
        GridBagConstraints cell = new GridBagConstraints();
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.anchor = GridBagConstraints.NORTH;
        cell.weighty = 1;
        cell.weightx = PHOTO_SHARE;
        cell.insets = new Insets(0, 0, 0, 25);
        detail.add(widthByWeight(galleryPanel()), cell);
        cell.weightx = 1;
        cell.insets = new Insets(0, 0, 0, 0);
        detail.add(widthByWeight(infoPanel(showSellerProfile)), cell);
        // Scroll instead of squeezing: a too-short window makes GridBagLayout drop the column ratio.
        add(MarketplaceStyle.scroll(detail), BorderLayout.CENTER);
    }

    /** Asks the controller for the listing; the page updates when the view model changes. */
    public void load(int listingId) {
        controller.execute(listingId);
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        if (viewModel.getErrorMessage() == null) {
            showListing(viewModel);
        }
    }

    private void showListing(ViewListingDetailsViewModel listing) {
        setStatus(listing.getStatusText());
        category.setText(String.join(", ", listing.getCategories()));
        title.setText(listing.getTitle());
        price.setText(listing.getPriceText());
        condition.setText(listing.getCondition());
        campus.setText(listing.getCampus());
        description.setText(listing.getDescription());
        description.setCaretPosition(0);

        String name = listing.getSellerName();
        avatar.setText(name == null || name.isBlank() ? "?" : name.substring(0, 1).toUpperCase());
        sellerName.setText(name);
        sellerRating.setText(listing.getSellerRatingText());

        setPhotos(listing.getImageGallery());
    }

    /** Shows listing actions, such as bookmarking and messaging, under the description. */
    public void setActions(JComponent buttons) {
        buttons.setOpaque(false);
        for (Component part : buttons.getComponents()) {
            if (part instanceof JPanel) {
                ((JPanel) part).setOpaque(false);
            }
        }
        // One full-width button per row, so long labels aren't cut off in a narrow window.
        buttons.setLayout(new GridLayout(0, 1, 0, 8));
        actions.removeAll();
        actions.add(buttons);
    }

    private JPanel galleryPanel() {
        JPanel frame = photoFrame;
        frame.setPreferredSize(new Dimension(0, 300));
        photoPreview.setForeground(new Color(0x70819C));
        frame.add(photoPreview, BorderLayout.CENTER);
        // The frame's width follows the window, so set its height from the width and refit the photo.
        frame.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                int height = (int) (frame.getWidth() / PHOTO_ASPECT);
                if (Math.abs(frame.getPreferredSize().height - height) > 1) {
                    frame.setPreferredSize(new Dimension(0, height));
                    frame.revalidate();
                }
                fitPhoto();
            }
        });

        thumbnails.setOpaque(false);
        JPanel gallery = new JPanel(new BorderLayout(0, 12));
        gallery.setOpaque(false);
        gallery.add(frame, BorderLayout.NORTH);
        gallery.add(thumbnails, BorderLayout.CENTER);
        return gallery;
    }

    private JPanel infoPanel(Runnable showSellerProfile) {
        status.setOpaque(true);
        status.setFont(MarketplaceStyle.font(12, Font.BOLD));
        status.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        category.setForeground(MUTED);
        category.setFont(MarketplaceStyle.font(12, Font.PLAIN));
        JPanel statusLine = row(status, category);

        wrapping(title);
        title.setForeground(INK);
        title.setFont(MarketplaceStyle.font(30, Font.BOLD));
        price.setForeground(NAVY);
        price.setFont(MarketplaceStyle.font(30, Font.BOLD));

        JPanel facts = new JPanel(new GridLayout(1, 2, 12, 0));
        facts.setOpaque(false);
        facts.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, LINE),
                BorderFactory.createEmptyBorder(12, 0, 12, 0)));
        facts.add(fact("Condition", condition));
        facts.add(fact("Campus", campus));

        wrapping(description);
        description.setForeground(DESCRIPTION);
        actions.setOpaque(false);

        avatar.setOpaque(false);
        avatar.setForeground(BLUE);
        avatar.setFont(MarketplaceStyle.font(16, Font.BOLD));
        JPanel avatarCircle = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(0xE7EDF9));
                g.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g.dispose();
            }
        };
        avatarCircle.setOpaque(false);
        avatarCircle.setPreferredSize(new Dimension(45, 45));
        avatarCircle.add(avatar, BorderLayout.CENTER);
        sellerName.setForeground(BLUE);
        sellerName.setFont(MarketplaceStyle.font(13, Font.BOLD));
        JPanel nameAndRating = stack(sellerName, sellerRating);
        JPanel person = row(avatarCircle, nameAndRating);

        JButton sellerProfile = MarketplaceStyle.button("View profile", MarketplaceStyle.ButtonKind.SECONDARY);
        sellerProfile.addActionListener(event -> showSellerProfile.run());
        JPanel seller = MarketplaceStyle.clear(new BorderLayout(0, 8));
        seller.add(stack(subhead("Listed by"), person), BorderLayout.NORTH);
        seller.add(sellerProfile, BorderLayout.SOUTH);
        seller.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
                BorderFactory.createEmptyBorder(15, 0, 0, 0)));

        JPanel card = MarketplaceStyle.panel(null, Color.WHITE, LINE, 0);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        addAll(card, statusLine, 11, title, 7, price, 16, facts, 16, subhead("Description"), 7,
                description, 16, actions, 20, seller);

        JPanel column = new JPanel(new BorderLayout());
        column.setOpaque(false);
        column.add(card, BorderLayout.NORTH);
        return column;
    }

    private void setStatus(String text) {
        status.setText(text);
        if ("Active".equals(text)) {
            status.setBackground(new Color(0xE9F5EB));
            status.setForeground(new Color(0x266440));
        }
        else if ("Pending".equals(text)) {
            status.setBackground(new Color(0xFDF3E1));
            status.setForeground(new Color(0x8A5A00));
        }
        else {
            status.setBackground(new Color(0xEEF0F3));
            status.setForeground(MUTED);
        }
    }

    private void setPhotos(List<String> gallery) {
        photos = gallery;
        thumbnails.removeAll();
        if (photos.size() > 1) {
            for (int index = 0; index < photos.size(); index++) {
                int chosen = index;
                JButton thumbnail = MarketplaceStyle.button("", MarketplaceStyle.ButtonKind.SECONDARY);
                thumbnail.setIcon(scaled(load(photos.get(index)), THUMB_WIDTH - 8, THUMB_HEIGHT - 8));
                thumbnail.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
                thumbnail.setPreferredSize(new Dimension(THUMB_WIDTH, THUMB_HEIGHT));
                thumbnail.getAccessibleContext().setAccessibleName("Photo " + (index + 1));
                thumbnail.addActionListener(event -> showPhoto(chosen));
                thumbnails.add(thumbnail);
            }
        }
        showPhoto(0);
    }

    private void showPhoto(int index) {
        for (int i = 0; i < thumbnails.getComponentCount(); i++) {
            ((JButton) thumbnails.getComponent(i)).setSelected(i == index);
        }
        currentPhoto = photos.isEmpty() ? null : load(photos.get(index));
        photoPreview.setText(photos.isEmpty() ? "No photos" : currentPhoto == null ? "Photo unavailable" : "");
        fitPhoto();
    }

    /** Scales the current photo to fill the frame without cropping. */
    private void fitPhoto() {
        int width = photoFrame.getWidth() - 2;
        int height = photoFrame.getHeight() - 2;
        photoPreview.setIcon(currentPhoto == null || width <= 0 || height <= 0
                ? null : scaled(currentPhoto, width, height));
    }

    /** Returns the photo, or null when it can't be read. */
    private static ImageIcon load(String photo) {
        ImageIcon image;
        try {
            // Supabase rows hold web URLs; demo listings hold local file paths.
            image = photo.startsWith("http") ? new ImageIcon(URI.create(photo).toURL()) : new ImageIcon(photo);
        }
        catch (IllegalArgumentException | MalformedURLException exception) {
            return null;
        }
        return image.getIconWidth() > 0 && image.getIconHeight() > 0 ? image : null;
    }

    private static ImageIcon scaled(ImageIcon image, int maxWidth, int maxHeight) {
        if (image == null) {
            return null;
        }
        double scale = Math.min((double) maxWidth / image.getIconWidth(),
                (double) maxHeight / image.getIconHeight());
        int width = Math.max(1, (int) (scale * image.getIconWidth()));
        int height = Math.max(1, (int) (scale * image.getIconHeight()));
        return new ImageIcon(image.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH));
    }

    private static JPanel widthByWeight(JComponent content) {
        JPanel column = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(0, super.getPreferredSize().height);
            }
        };
        column.setOpaque(false);
        column.add(content, BorderLayout.NORTH);
        return column;
    }

    private static void wrapping(JTextArea text) {
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setOpaque(false);
        text.setBorder(null);
        // A wrapped text area only learns its height after its width is set, so lay out again then.
        text.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                text.revalidate();
            }
        });
    }

    private static JPanel fact(String label, JLabel value) {
        JLabel name = new JLabel(label);
        name.setForeground(MUTED);
        name.setFont(MarketplaceStyle.font(12, Font.PLAIN));
        value.setForeground(INK);
        value.setFont(MarketplaceStyle.font(13, Font.BOLD));
        return stack(name, value);
    }

    private static JLabel subhead(String text) {
        JLabel heading = new JLabel(text);
        heading.setForeground(INK);
        heading.setFont(MarketplaceStyle.font(17, Font.BOLD));
        return heading;
    }

    private static JPanel row(JComponent... parts) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        for (JComponent part : parts) {
            if (row.getComponentCount() > 0) {
                row.add(Box.createHorizontalStrut(8));
            }
            row.add(part);
        }
        return row;
    }

    private static JPanel stack(JComponent... parts) {
        JPanel stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setOpaque(false);
        for (JComponent part : parts) {
            part.setAlignmentX(Component.LEFT_ALIGNMENT);
            stack.add(part);
        }
        return stack;
    }

    /** Adds components top to bottom; each number is the gap in pixels before the next component. */
    private static void addAll(JPanel panel, Object... partsAndGaps) {
        for (Object item : partsAndGaps) {
            if (item instanceof Integer) {
                panel.add(Box.createVerticalStrut((Integer) item));
            }
            else {
                JComponent part = (JComponent) item;
                part.setAlignmentX(Component.LEFT_ALIGNMENT);
                panel.add(part);
            }
        }
    }
}
