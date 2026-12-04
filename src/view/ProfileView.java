package view;

import interface_adapter.edit_profile.EditProfileController;
import interface_adapter.view_profile.ProfileState;
import interface_adapter.view_profile.ProfileViewModel;
import interface_adapter.view_profile.ViewProfileController;
import use_case.view_profile.ViewProfileOutputData.ReviewSummary;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * The profile screen for Use Case 3 (View Profile) and Use Case 4 (Edit Profile), styled to
 * match the login and listing details screens. It keeps the user's draft while editing, but
 * has no business rules or storage.
 *
 * @author Tony Lin
 */
public class ProfileView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final long MAX_PICTURE_BYTES = 5L * 1024 * 1024;
    private static final int RADIUS = 14;
    private static final int CARD_WIDTH = 560;
    private static final int CARD_PADDING = 22;
    private static final int AVATAR_SIZE = 64;

    // Colours matching LoginView and ViewListingDetailsView.
    private static final Color PAPER = new Color(0xF8F7F3);
    private static final Color NAVY = new Color(0x10264A);
    private static final Color BLUE = new Color(0x224B96);
    private static final Color INK = new Color(0x152642);
    private static final Color MUTED = new Color(0x52617A);
    private static final Color LINE = new Color(0xE3E4E8);
    private static final Color FIELD_BACKGROUND = new Color(0xFBFDFF);
    private static final Color DESCRIPTION = new Color(0x3D4B64);
    private static final Color AVATAR_FILL = new Color(0xE7EDF9);
    private static final Color LISTING_FILL = new Color(0xF4F6FA);
    private static final Color LISTING_HOVER = new Color(0xE7EDF9);
    private static final Color STAR = new Color(0xA26B18);
    private static final Color ERROR_RED = new Color(0xA6141E);
    private static final Color SUCCESS_GREEN = new Color(0x266440);
    private static final Color SCROLL_THUMB = new Color(0xC5CCD8);

    private final ProfileViewModel viewModel;
    private final transient IntConsumer openListing;
    private final JTextField name = new JTextField(24);
    private final JTextArea bio = new JTextArea(3, 30);
    private final JComboBox<String> campus = new JComboBox<>(
            new String[] {"St. George", "Scarborough", "Mississauga"});
    private final Avatar avatar = new Avatar();
    private final JLabel title = new JLabel(" ");
    private final JLabel handle = new JLabel(" ");
    private final JLabel rating = new JLabel(" ");
    private final JLabel aboutHeading = subhead("About");
    private final JLabel pictureStatus = new JLabel(" ");
    private final JLabel message = new JLabel(" ");
    private final JPanel editFields = stack();
    private final JPanel listingSection = stack();
    private final JPanel listingRows = stack();
    private final JPanel reviewRows = stack();
    private final JPanel buttons = new JPanel(new GridLayout(1, 0, 10, 0));
    private final JButton edit = new JButton("Edit profile");
    private final JButton save = new JButton("Save");
    private final JButton cancel = new JButton("Cancel");
    private final JButton myProfile = new JButton("My profile");
    private final JButton choosePicture = new JButton("Choose picture");
    private final JButton clearPicture = new JButton("Remove picture");
    private String picturePath = "";

    /**
     * Builds the screen.
     *
     * @param viewModel the profile view model
     * @param viewController opens profiles
     * @param editController edits the signed-in user's profile
     * @param openListing opens a listing's page when one of the active listings is clicked
     */
    public ProfileView(ProfileViewModel viewModel, ViewProfileController viewController,
                       EditProfileController editController, IntConsumer openListing) {
        super(new BorderLayout());
        this.viewModel = viewModel;
        this.openListing = openListing;
        setBackground(PAPER);
        setBorder(BorderFactory.createEmptyBorder(6, 24, 6, 24));

        add(scrolling(buildCard()), BorderLayout.CENTER);

        myProfile.addActionListener(event -> viewController.viewOwnProfile());
        edit.addActionListener(event -> editController.startEditing(viewModel.getState().getUsername()));
        cancel.addActionListener(event -> editController.cancel(viewModel.getState().getUsername()));
        save.addActionListener(event -> {
            showMessage("Saving...", MUTED);
            editController.execute(viewModel.getState().getUsername(), name.getText(), picturePath,
                    bio.getText(), (String) campus.getSelectedItem());
        });
        choosePicture.addActionListener(event -> choosePicture());
        clearPicture.addActionListener(event -> {
            picturePath = "";
            avatar.show(null, title.getText());
            pictureStatus.setText(pictureText());
            showMessage("Picture removed. Choose Save to keep this.", MUTED);
        });
        viewModel.addPropertyChangeListener(event -> {
            final String text = viewModel.getState().getMessage();
            if (ProfileViewModel.STATE.equals(event.getPropertyName())) {
                render();
                showMessage(text, SUCCESS_GREEN);
            }
            else {
                showMessage(text, ERROR_RED);
            }
        });
        setEditing(false);
        edit.setEnabled(false);
    }

    private JComponent buildCard() {
        final JLabel badge = new JLabel("UOFT MARKETPLACE · PROFILE");
        badge.setForeground(BLUE);
        badge.setFont(badge.getFont().deriveFont(Font.BOLD, 11f));

        title.setForeground(INK);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 30f));
        handle.setForeground(MUTED);
        handle.setFont(handle.getFont().deriveFont(13f));
        rating.setForeground(MUTED);
        rating.setFont(rating.getFont().deriveFont(13f));
        // The star gets its own label: mixing it with text in one label makes macOS drop some characters.
        final JLabel star = new JLabel("★");
        star.setForeground(STAR);
        final JPanel header = row(16, avatar, stack(title, Box.createVerticalStrut(2), handle,
                Box.createVerticalStrut(4), row(6, star, rating)));

        styleInput(name);
        styleCombo(campus);
        bio.setLineWrap(true);
        bio.setWrapStyleWord(true);
        bio.setFont(bio.getFont().deriveFont(14f));
        styleSecondaryButton(choosePicture);
        styleSecondaryButton(clearPicture);
        pictureStatus.setForeground(MUTED);
        pictureStatus.setFont(pictureStatus.getFont().deriveFont(12f));
        final JPanel nameAndCampus = new JPanel(new GridLayout(1, 2, 12, 0));
        nameAndCampus.setOpaque(false);
        nameAndCampus.add(labeled("Display name", name));
        nameAndCampus.add(labeled("Campus", campus));
        nameAndCampus.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        final JPanel pictureRow = row(10, choosePicture, clearPicture, pictureStatus);
        pictureRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        addAll(editFields,
                nameAndCampus, 12,
                labeled("Profile picture", pictureRow), 4);

        addAll(listingSection, subhead("Active listings"), 8, listingRows);

        final JPanel details = stack();
        details.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, LINE),
                BorderFactory.createEmptyBorder(14, 0, 14, 0)));
        addAll(details, editFields, 8, aboutHeading, 6, bio, 14, listingSection,
                14, subhead("Reviews"), 8, reviewRows);

        message.setFont(message.getFont().deriveFont(Font.BOLD, 12f));
        stylePrimaryButton(edit);
        stylePrimaryButton(save);
        styleSecondaryButton(cancel);
        styleSecondaryButton(myProfile);
        buttons.setOpaque(false);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        final JPanel card = rounded(Color.WHITE, null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(CARD_PADDING, CARD_PADDING, CARD_PADDING, CARD_PADDING));
        myProfile.setPreferredSize(new Dimension(116, 32));
        final JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(badge, BorderLayout.WEST);
        top.add(myProfile, BorderLayout.EAST);
        top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        addAll(card, top, 8, header, 14, details, 12, message, 10, buttons);
        return card;
    }

    private void render() {
        final ProfileState state = viewModel.getState();
        name.setText(state.getDisplayName());
        bio.setText(state.getBio());
        campus.setSelectedItem(state.getCampus());
        picturePath = state.getProfileImage();
        title.setText(orDash(state.getDisplayName()));
        handle.setText(subtitle(state));
        rating.setText(orDash(state.getRating()));
        avatar.show(readPicture(picturePath), state.getDisplayName());
        pictureStatus.setText(pictureText());
        renderListings(state);
        renderReviews(state);
        setEditing(state.isEditing());
        edit.setEnabled(state.isOwnProfile() && !state.isEditing());
        // Only makes sense on your own profile, so it's hidden when viewing someone else's.
        myProfile.setVisible(state.isOwnProfile());
        layoutButtons(state);
    }

    private void renderReviews(ProfileState state) {
        reviewRows.removeAll();
        if (state.getReviews().isEmpty()) {
            final JLabel empty = new JLabel("No reviews yet.");
            empty.setForeground(MUTED);
            addAll(reviewRows, empty);
        }
        for (ReviewSummary review : state.getReviews()) {
            String score = NumberFormat.getNumberInstance(Locale.CANADA)
                    .format(review.getStars()) + " / 5";
            final JLabel stars = new JLabel(score);
            stars.setForeground(STAR);
            final JPanel entry = stack(stars);
            if (!review.getDescription().isEmpty()) {
                JTextArea comment = new JTextArea(review.getDescription(), 0, 28);
                comment.setEditable(false);
                comment.setLineWrap(true);
                comment.setWrapStyleWord(true);
                comment.setOpaque(false);
                comment.setForeground(DESCRIPTION);
                addAll(entry, comment);
            }
            addAll(reviewRows, entry, 8);
        }
        reviewRows.revalidate();
        reviewRows.repaint();
    }

    private void renderListings(ProfileState state) {
        listingRows.removeAll();
        if (state.getListings().isEmpty()) {
            final JLabel none = new JLabel("No active listings.");
            none.setForeground(MUTED);
            none.setFont(none.getFont().deriveFont(13f));
            addAll(listingRows, none);
        }
        for (ProfileState.ListingRow listing : state.getListings()) {
            addAll(listingRows, new ListingRowPanel(listing, openListing), 8);
        }
        listingRows.revalidate();
        listingRows.repaint();
    }

    /** A rounded, clickable row with the title on the left and the price on the right. */
    private static final class ListingRowPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private boolean hover;

        ListingRowPanel(ProfileState.ListingRow listing, IntConsumer openListing) {
            super(new BorderLayout(12, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Open this listing");
            final JLabel title = new JLabel(listing.getTitle());
            title.setForeground(INK);
            title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
            final JLabel price = new JLabel(listing.getPrice() + "   \u203A", SwingConstants.RIGHT);
            price.setForeground(BLUE);
            price.setFont(price.getFont().deriveFont(Font.BOLD, 14f));
            add(title, BorderLayout.CENTER);
            add(price, BorderLayout.EAST);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    openListing.accept(listing.getId());
                }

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
            });
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (hover) {
                g.setColor(LISTING_HOVER);
            }
            else {
                g.setColor(LISTING_FILL);
            }
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RADIUS, RADIUS);
            if (hover) {
                g.setColor(BLUE);
            }
            else {
                g.setColor(LINE);
            }
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RADIUS, RADIUS);
            g.dispose();
        }
    }

    private void layoutButtons(ProfileState state) {
        buttons.removeAll();
        if (state.isEditing()) {
            buttons.add(cancel);
            buttons.add(save);
        }
        else {
            // Kept in place but hidden on other people's profiles, where it's disabled.
            buttons.add(edit);
        }
        buttons.setVisible(state.isEditing() || state.isOwnProfile());
        buttons.revalidate();
        buttons.repaint();
    }

    private void setEditing(boolean editing) {
        editFields.setVisible(editing);
        listingSection.setVisible(!editing);
        bio.setRows(editing ? 3 : 0);
        aboutHeading.setText(editing ? "Bio" : "About");
        name.setEditable(editing);
        campus.setEnabled(editing);
        choosePicture.setEnabled(editing);
        clearPicture.setEnabled(editing);
        myProfile.setEnabled(!editing);
        bio.setEditable(editing);
        bio.setOpaque(editing);
        if (editing) {
            bio.setBackground(FIELD_BACKGROUND);
            bio.setForeground(INK);
            bio.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(LINE, 1),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        }
        else {
            bio.setForeground(DESCRIPTION);
            bio.setBorder(BorderFactory.createEmptyBorder());
            if (bio.getText().isEmpty()) {
                bio.setText("No bio yet.");
            }
        }
        // Lets the wrapped text area work out its height at the card's width.
        bio.setSize(new Dimension(CARD_WIDTH - 2 * CARD_PADDING, Short.MAX_VALUE));
        revalidate();
        repaint();
    }

    private void showMessage(String text, Color colour) {
        final boolean blank = text == null || text.isBlank();
        message.setVisible(!blank);
        if (!blank) {
            message.setForeground(colour);
            message.setText(text);
        }
    }

    private void choosePicture() {
        final JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Images (PNG, JPG, GIF)", "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        final File file = chooser.getSelectedFile();
        final BufferedImage image = readPicture(file.getAbsolutePath());
        if (image == null) {
            showMessage("Choose a PNG, JPG or GIF image of at most 5 MB.", ERROR_RED);
            return;
        }
        picturePath = file.getAbsolutePath();
        avatar.show(image, title.getText());
        pictureStatus.setText(pictureText());
        showMessage("Picture selected. Choose Save to keep it.", MUTED);
    }

    /**
     * Reads a local picture, or returns null if it's missing, too big or not an image.
     *
     * @param path the file path
     * @return the image, or null
     */
    private static BufferedImage readPicture(String path) {
        BufferedImage image = null;
        if (path != null && !path.isEmpty()) {
            final File file = new File(path);
            if (file.isFile() && file.length() <= MAX_PICTURE_BYTES) {
                try {
                    image = ImageIO.read(file);
                }
                catch (IOException exception) {
                    // A missing or unreadable picture just shows the initials instead.
                    image = null;
                }
            }
        }
        return image;
    }

    private String pictureText() {
        if (picturePath.isEmpty()) {
            return "Showing initials";
        }
        final String fileName = new File(picturePath).getName();
        if (fileName.length() > 22) {
            return fileName.substring(0, 19) + "...";
        }
        return fileName;
    }

    private static String subtitle(ProfileState state) {
        final StringBuilder text = new StringBuilder();
        if (!state.getUsername().isEmpty()) {
            text.append('@').append(state.getUsername());
        }
        if (!state.getCampus().isEmpty()) {
            if (text.length() > 0) {
                text.append("  ·  ");
            }
            text.append(state.getCampus());
        }
        return orDash(text.toString());
    }

    private static String orDash(String text) {
        if (text == null || text.isEmpty()) {
            return " ";
        }
        return text;
    }

    /** A round profile picture, or the person's initials on a tinted circle. */
    private static final class Avatar extends JComponent {
        private static final long serialVersionUID = 1L;
        private transient BufferedImage image;
        private String initials = "";

        Avatar() {
            final Dimension size = new Dimension(AVATAR_SIZE, AVATAR_SIZE);
            setPreferredSize(size);
            setMinimumSize(size);
            setMaximumSize(size);
        }

        void show(BufferedImage picture, String displayName) {
            image = picture;
            initials = initialsOf(displayName);
            repaint();
        }

        private static String initialsOf(String displayName) {
            final StringBuilder letters = new StringBuilder();
            if (displayName != null) {
                for (String part : displayName.trim().split("\\s+")) {
                    if (!part.isEmpty() && letters.length() < 2) {
                        letters.append(Character.toUpperCase(part.charAt(0)));
                    }
                }
            }
            return letters.toString();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            final int size = Math.min(getWidth(), getHeight()) - 1;
            final Ellipse2D circle = new Ellipse2D.Float(0, 0, size, size);
            g.setColor(AVATAR_FILL);
            g.fill(circle);
            if (image != null) {
                final double scale = Math.max((double) size / image.getWidth(), (double) size / image.getHeight());
                final int width = (int) Math.round(image.getWidth() * scale);
                final int height = (int) Math.round(image.getHeight() * scale);
                g.setClip(circle);
                g.drawImage(image, (size - width) / 2, (size - height) / 2, width, height, null);
                g.setClip(null);
            }
            else if (!initials.isEmpty()) {
                g.setColor(BLUE);
                g.setFont(getFont().deriveFont(Font.BOLD, 22f));
                final int x = (size - g.getFontMetrics().stringWidth(initials)) / 2;
                final int y = (size - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent();
                g.drawString(initials, x, y);
            }
            g.setColor(LINE);
            g.setStroke(new BasicStroke(1f));
            g.draw(circle);
            g.dispose();
        }
    }

    /** A slim rounded scroll bar with no arrows, so it blends in with the page when it's needed. */
    private static final class ThinScrollBar extends BasicScrollBarUI {
        @Override
        protected JButton createDecreaseButton(int orientation) {
            return hiddenButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return hiddenButton();
        }

        private static JButton hiddenButton() {
            final JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            button.setMinimumSize(new Dimension(0, 0));
            button.setMaximumSize(new Dimension(0, 0));
            return button;
        }

        @Override
        protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
            // No track: only the thumb shows.
        }

        @Override
        protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
            if (bounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isDragging || isThumbRollover()) {
                g.setColor(MUTED);
            }
            else {
                g.setColor(SCROLL_THUMB);
            }
            g.fillRoundRect(bounds.x + 2, bounds.y + 2, bounds.width - 4, bounds.height - 4, 6, 6);
            g.dispose();
        }
    }

    // ----- Styling helpers, matching LoginView and ViewListingDetailsView -----

    private static JComponent scrolling(JComponent card) {
        final JPanel column = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getPreferredSize() {
                final Dimension size = super.getPreferredSize();
                size.width = CARD_WIDTH;
                return size;
            }
        };
        column.setOpaque(false);
        column.add(card, BorderLayout.NORTH);
        final JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 6));
        wrapper.setOpaque(false);
        wrapper.add(column);
        final JScrollPane scrollPane = new JScrollPane(wrapper);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getVerticalScrollBar().setOpaque(false);
        scrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        scrollPane.getVerticalScrollBar().setUI(new ThinScrollBar());
        return scrollPane;
    }

    private static JLabel subhead(String text) {
        final JLabel heading = new JLabel(text);
        heading.setForeground(INK);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 17f));
        return heading;
    }

    private static JPanel labeled(String labelText, JComponent input) {
        final JLabel label = new JLabel(labelText);
        label.setForeground(MUTED);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        label.setLabelFor(input);
        final JPanel group = stack();
        addAll(group, label, 6, input);
        return group;
    }

    private static void styleInput(JTextField field) {
        field.setBackground(FIELD_BACKGROUND);
        field.setForeground(INK);
        field.setFont(field.getFont().deriveFont(14f));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        field.setPreferredSize(new Dimension(200, 38));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
    }

    private static void styleCombo(JComboBox<String> box) {
        box.setBackground(FIELD_BACKGROUND);
        box.setForeground(INK);
        box.setFont(box.getFont().deriveFont(Font.PLAIN, 14f));
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        box.setPreferredSize(new Dimension(200, 38));
        box.setBorder(BorderFactory.createLineBorder(LINE, 1));
    }

    private static void stylePrimaryButton(JButton button) {
        button.setBackground(NAVY);
        button.setForeground(Color.WHITE);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 13f));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(140, 38));
    }

    private static void styleSecondaryButton(JButton button) {
        button.setBackground(Color.WHITE);
        button.setForeground(INK);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 13f));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createLineBorder(LINE, 1));
        button.setPreferredSize(new Dimension(140, 38));
    }

    private static JPanel rounded(Color background, LayoutManager layout) {
        final JPanel panel = new JPanel(layout) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                final Graphics2D g = (Graphics2D) graphics.create();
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

    private static JPanel row(int gap, JComponent... parts) {
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        for (JComponent part : parts) {
            if (row.getComponentCount() > 0) {
                row.add(Box.createHorizontalStrut(gap));
            }
            row.add(part);
        }
        return row;
    }

    private static JPanel stack(Component... parts) {
        final JPanel stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setOpaque(false);
        for (Component part : parts) {
            if (part instanceof JComponent) {
                ((JComponent) part).setAlignmentX(Component.LEFT_ALIGNMENT);
            }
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
                final JComponent part = (JComponent) item;
                part.setAlignmentX(Component.LEFT_ALIGNMENT);
                panel.add(part);
            }
        }
    }
}
