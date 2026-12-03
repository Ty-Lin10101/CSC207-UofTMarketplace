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
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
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
import java.awt.LayoutManager;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.net.MalformedURLException;
import java.net.URI;
import java.util.List;

/** Listing page styled after the detail screen in uoft-marketplace-prototype.html. */
public final class ViewListingDetailsView extends JPanel implements PropertyChangeListener {
    private static final long serialVersionUID = 1L;
    // The photo column gets 1.28 parts of the width for every 1 part the card gets, like the prototype.
    private static final double PHOTO_SHARE = 1.28;
    private static final double PHOTO_ASPECT = 4.0 / 3.0;
    private static final int THUMB_WIDTH = 72;
    private static final int THUMB_HEIGHT = 55;
    private static final int RADIUS = 14;

    // Colours from the prototype's :root variables.
    private static final Color PAPER = new Color(0xF8F7F3);
    private static final Color NAVY = new Color(0x10264A);
    private static final Color BLUE = new Color(0x224B96);
    private static final Color INK = new Color(0x152642);
    private static final Color MUTED = new Color(0x52617A);
    private static final Color LINE = new Color(0xE3E4E8);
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
    private final JLabel sellerRating = new JLabel();
    private final JLabel photoPreview = new JLabel("", SwingConstants.CENTER);
    private final JPanel thumbnails = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JPanel photoFrame = rounded(PHOTO_BACKGROUND, new BorderLayout());
    private ImageIcon currentPhoto;
    private final ViewListingDetailsViewModel viewModel;
    private final ViewListingDetailsController controller;
    private List<String> photos = List.of();

    public ViewListingDetailsView(ViewListingDetailsViewModel viewModel,
                                  ViewListingDetailsController controller, Runnable showHome) {
        super(new BorderLayout(0, 18));
        this.viewModel = viewModel;
        this.controller = controller;
        viewModel.addPropertyChangeListener(this);
        setBackground(PAPER);
        setBorder(BorderFactory.createEmptyBorder(16, 24, 20, 24));

        JButton back = new JButton("Back to Marketplace");
        back.setForeground(BLUE);
        back.setFont(back.getFont().deriveFont(Font.BOLD));
        back.setBorderPainted(false);
        back.setContentAreaFilled(false);
        back.addActionListener(event -> showHome.run());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        top.setOpaque(false);
        top.add(back);
        add(top, BorderLayout.NORTH);

        JPanel detail = new ScrollableWidth(new GridBagLayout());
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
        detail.add(widthByWeight(infoPanel()), cell);
        // Scroll instead of squeezing: a too-short window makes GridBagLayout drop the column ratio.
        JScrollPane scroll = new JScrollPane(detail, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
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

    /** Shows buttons from other use cases (seller profile, bookmark) under the description. */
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

    private JPanel infoPanel() {
        status.setOpaque(true);
        status.setFont(status.getFont().deriveFont(Font.BOLD, 12f));
        status.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        category.setForeground(MUTED);
        category.setFont(category.getFont().deriveFont(12f));
        JPanel statusLine = row(status, category);

        wrapping(title);
        title.setForeground(INK);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 30f));
        price.setForeground(NAVY);
        price.setFont(price.getFont().deriveFont(Font.BOLD, 30f));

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
        avatar.setFont(avatar.getFont().deriveFont(Font.BOLD, 16f));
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
        sellerName.setFont(sellerName.getFont().deriveFont(Font.BOLD));
        sellerRating.setForeground(MUTED);
        sellerRating.setFont(sellerRating.getFont().deriveFont(13f));
        // The star gets its own label: mixing it with text in one label makes macOS drop some characters.
        JLabel star = new JLabel("★");
        star.setForeground(new Color(0xA26B18));
        JPanel nameAndRating = stack(sellerName, row(star, sellerRating));
        JPanel person = row(avatarCircle, nameAndRating);

        JPanel seller = stack(subhead("Listed by"), person);
        seller.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
                BorderFactory.createEmptyBorder(15, 0, 0, 0)));

        JPanel card = rounded(Color.WHITE, null);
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
                JButton thumbnail = new JButton(scaled(load(photos.get(index)), THUMB_WIDTH, THUMB_HEIGHT));
                thumbnail.setPreferredSize(new Dimension(THUMB_WIDTH, THUMB_HEIGHT));
                thumbnail.setContentAreaFilled(false);
                thumbnail.setFocusPainted(false);
                thumbnail.addActionListener(event -> showPhoto(chosen));
                thumbnails.add(thumbnail);
            }
        }
        showPhoto(0);
    }

    private void showPhoto(int index) {
        for (int i = 0; i < thumbnails.getComponentCount(); i++) {
            ((JComponent) thumbnails.getComponent(i)).setBorder(BorderFactory.createLineBorder(
                    i == index ? BLUE : PAPER, 2));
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

    /** A panel that always matches the scroll pane's width and only scrolls vertically. */
    private static final class ScrollableWidth extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        ScrollableWidth(LayoutManager layout) {
            super(layout);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return visible.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /** Wraps a column so GridBagLayout splits the width by weight alone, ignoring content width. */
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

    /** A panel with a rounded background and a thin outline, like the prototype's .panel. */
    private static JPanel rounded(Color background, LayoutManager layout) {
        JPanel panel = new JPanel(layout) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(background);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RADIUS, RADIUS);
                g.setColor(LINE);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RADIUS, RADIUS);
                g.dispose();
            }
        };
        panel.setOpaque(false);
        return panel;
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
        name.setFont(name.getFont().deriveFont(12f));
        value.setForeground(INK);
        value.setFont(value.getFont().deriveFont(Font.BOLD));
        return stack(name, value);
    }

    private static JLabel subhead(String text) {
        JLabel heading = new JLabel(text);
        heading.setForeground(INK);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 17f));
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
