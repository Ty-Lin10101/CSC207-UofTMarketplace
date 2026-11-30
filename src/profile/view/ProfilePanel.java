package profile.view;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.function.Consumer;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;

import profile.interface_adapter.ProfileController;
import profile.interface_adapter.ProfileViewModel;
import profile.use_case.ProfileResponse;
import view.components.Avatar;
import view.components.Card;
import view.components.Columns;
import view.components.Dropdown;
import view.components.Icons;
import view.components.Paragraph;
import view.components.ScrollPage;
import view.components.Stack;
import view.components.StyledButton;
import view.components.TextAreaInput;
import view.components.TextInput;
import view.components.Theme;
import view.components.Ui;

/** Shows a public profile and lets its owner edit it. Swing holds the draft; rules live in the use cases. */
public final class ProfilePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int MAX_WIDTH = 1080;
    private static final long MAX_PICTURE_BYTES = 5L * 1024 * 1024;

    private final transient ProfileViewModel model;
    private final TextInput name = new TextInput("How other students see you");
    private final JTextField picture = new JTextField();
    private final TextAreaInput bio = new TextAreaInput(5);
    private final Dropdown<String> campus = new Dropdown<>(
            new String[] {"St. George", "Scarborough", "Mississauga"}, null);
    private final Avatar avatar = new Avatar(88);
    private final JLabel heading = Ui.label(" ", Theme.serif(32), Theme.NAVY);
    private final JLabel campusLine = Ui.muted(" ");
    private final JLabel rating = Ui.muted(" ");
    private final Paragraph about = Ui.paragraph("", Theme.sans(Font.PLAIN, 15), Theme.BODY);
    private final JLabel message = Ui.label(" ", Theme.sans(Font.BOLD, 13.5f), Theme.SUCCESS);
    private final JPanel listings = new JPanel(new GridBagLayout());
    private final JLabel listingCount = Ui.muted("");
    private final StyledButton edit = new StyledButton("Edit profile",
            Icons.of(Icons.Glyph.USER, 16, Theme.INK), StyledButton.Variant.SECONDARY);
    private final StyledButton save = new StyledButton("Save", StyledButton.Variant.PRIMARY);
    private final StyledButton cancel = new StyledButton("Cancel", StyledButton.Variant.SECONDARY);
    private final StyledButton choosePicture = new StyledButton("Choose picture", StyledButton.Variant.SECONDARY);
    private final StyledButton clearPicture = new StyledButton("Remove picture", StyledButton.Variant.LINK);
    private final StyledButton myProfile = new StyledButton("My profile",
            Icons.of(Icons.Glyph.ARROW_LEFT, 16, Theme.BLUE), StyledButton.Variant.LINK);
    private Stack readingSection;
    private Stack editingSection;
    private transient Consumer<String> listingOpener;

    /**
     * Creates the panel.
     *
     * @param model the profile shown
     * @param controller runs the view and edit profile use cases
     */
    public ProfilePanel(ProfileViewModel model, ProfileController controller) {
        super(new BorderLayout());
        this.model = model;
        setBackground(Theme.PAPER);
        picture.setEditable(false);
        picture.setVisible(false);

        final Columns body = new Columns(buildAbout(), buildListings(), 0.6, 0, 24);
        final Stack page = Stack.vertical()
                .addCentered(myProfile, 0)
                .add(buildHeader(), 12)
                .add(message, 12)
                .add(body, 10);
        page.setBorder(BorderFactory.createEmptyBorder(22, 0, 48, 0));
        add(ScrollPage.of(page, MAX_WIDTH), BorderLayout.CENTER);

        myProfile.addActionListener(event -> controller.myProfile());
        edit.addActionListener(event -> controller.edit(model.getProfile().userId));
        cancel.addActionListener(event -> controller.cancel(model.getProfile().userId));
        save.addActionListener(event -> controller.save(model.getProfile().userId, name.getText(),
                picture.getText(), bio.getText(), campus.getSelectedText()));
        choosePicture.addActionListener(event -> choosePicture());
        clearPicture.addActionListener(event -> {
            picture.setText("");
            avatar.setPerson(name.getText(), "");
        });
        model.addListener(event -> Ui.onEdt(() -> {
            if ("profile".equals(event.getPropertyName())) {
                render();
                message.setForeground(Theme.SUCCESS);
            }
            else {
                message.setForeground(Theme.ERROR);
            }
            if (model.getMessage().isEmpty()) {
                message.setText(" ");
            }
            else {
                message.setText(model.getMessage());
            }
        }));
        setEditing(false);
        edit.setEnabled(false);
        myProfile.setVisible(false);
    }

    /**
     * Lets the active listings open their item pages.
     *
     * @param opener called with a listing's ID
     */
    public void setListingOpener(Consumer<String> opener) {
        this.listingOpener = opener;
    }

    private JComponent buildHeader() {
        campusLine.setIcon(Icons.of(Icons.Glyph.PIN, 15, Theme.MUTED));
        campusLine.setIconTextGap(6);
        rating.setIcon(Icons.of(Icons.Glyph.STAR, 15, Theme.STAR));
        rating.setIconTextGap(6);
        final Stack identity = Stack.vertical()
                .add(heading, 0)
                .add(Stack.horizontal().addCentered(campusLine, 0).addCentered(rating, 18).addSpring(), 6);
        final JPanel actions = new JPanel(new GridBagLayout());
        actions.setOpaque(false);
        actions.add(edit);

        final JPanel row = new JPanel(new BorderLayout(22, 0));
        row.setOpaque(false);
        row.add(avatar, BorderLayout.WEST);
        final JPanel identityHolder = new JPanel(new BorderLayout());
        identityHolder.setOpaque(false);
        identityHolder.add(identity, BorderLayout.CENTER);
        identityHolder.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        row.add(identityHolder, BorderLayout.CENTER);
        row.add(actions, BorderLayout.EAST);
        final Card card = new Card(new BorderLayout(), 26);
        card.add(row, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildAbout() {
        readingSection = Stack.vertical()
                .add(Ui.heading("About", 17), 0)
                .add(about, 10);

        final JPanel pictureButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pictureButtons.setOpaque(false);
        pictureButtons.add(choosePicture);
        pictureButtons.add(Box.gap(12));
        pictureButtons.add(clearPicture);
        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(save);
        editingSection = Stack.vertical()
                .add(Ui.heading("Edit profile", 17), 0)
                .add(Ui.field("Display name", name), 16)
                .add(Ui.field("Campus", campus), 14)
                .add(Ui.field("Bio", bio), 14)
                .add(Ui.fieldLabel("Profile picture", choosePicture), 14)
                .add(pictureButtons, 6)
                .add(picture, 0)
                .add(actions, 22);

        // Only one section shows at a time; a hidden section takes no space.
        final Card card = new Card(new BorderLayout(), 24);
        card.add(Stack.vertical().add(readingSection, 0).add(editingSection, 0), BorderLayout.NORTH);
        return card;
    }

    private JComponent buildListings() {
        listings.setOpaque(false);
        final JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Ui.heading("Active listings", 17), BorderLayout.WEST);
        head.add(listingCount, BorderLayout.EAST);
        final Card card = new Card(new BorderLayout(), 24);
        card.add(Stack.vertical().add(head, 0).add(listings, 12), BorderLayout.NORTH);
        return card;
    }

    private void render() {
        final ProfileResponse profile = model.getProfile();
        name.setText(profile.displayName);
        picture.setText(profile.picture);
        bio.setText(profile.bio);
        campus.setSelectedItem(profile.campus);
        heading.setText(profile.displayName);
        campusLine.setText("@" + profile.userId + "  \u00b7  " + profile.campus);
        if (profile.rating == 0) {
            rating.setText("No ratings yet");
        }
        else {
            rating.setText(String.format(Locale.CANADA, "%.1f out of 5", profile.rating));
        }
        if (profile.bio.isEmpty()) {
            about.setText("No bio yet.");
        }
        else {
            about.setText(profile.bio);
        }
        avatar.setPerson(profile.displayName, profile.picture);
        renderListings(profile);
        setEditing(model.isEditing());
        edit.setEnabled(profile.editable && !model.isEditing());
        edit.setVisible(profile.editable && !model.isEditing());
        myProfile.setVisible(!profile.editable);
        revalidate();
        repaint();
    }

    private void renderListings(ProfileResponse profile) {
        listings.removeAll();
        final Stack rows = Stack.vertical();
        for (ProfileResponse.ListingData item : profile.listings) {
            rows.add(listingRow(item), 0);
        }
        if (profile.listings.isEmpty()) {
            rows.add(Ui.muted("No active listings."), 0);
        }
        final java.awt.GridBagConstraints fill = new java.awt.GridBagConstraints();
        fill.fill = java.awt.GridBagConstraints.HORIZONTAL;
        fill.weightx = 1;
        listings.add(rows, fill);
        if (profile.listings.size() == 1) {
            listingCount.setText("1 item");
        }
        else {
            listingCount.setText(profile.listings.size() + " items");
        }
        listings.revalidate();
    }

    private JComponent listingRow(ProfileResponse.ListingData item) {
        final JLabel title = Ui.label(item.title, Theme.sans(Font.BOLD, 14), Theme.INK);
        title.setIcon(Icons.of(Icons.Glyph.TAG, 16, Theme.BLUE));
        title.setIconTextGap(10);
        final String priceText;
        if (item.price == 0) {
            priceText = "Free";
        }
        else if (item.price == Math.rint(item.price)) {
            priceText = String.format(Locale.CANADA, "$%,.0f", item.price);
        }
        else {
            priceText = String.format(Locale.CANADA, "$%,.2f", item.price);
        }
        final JLabel price = Ui.label(priceText, Theme.sans(Font.BOLD, 14), Theme.NAVY);
        final JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(true);
        row.setBackground(Theme.WHITE);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(12, 6, 12, 6)));
        row.add(title, BorderLayout.CENTER);
        row.add(price, BorderLayout.EAST);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                row.setBackground(Theme.HOVER_FILL);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                row.setBackground(Theme.WHITE);
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                if (listingOpener != null) {
                    listingOpener.accept(item.id);
                }
            }
        });
        return row;
    }

    private void setEditing(boolean editing) {
        name.setEditable(editing);
        bio.getTextArea().setEditable(editing);
        campus.setEnabled(editing);
        picture.setEditable(false);
        choosePicture.setEnabled(editing);
        clearPicture.setEnabled(editing);
        save.setVisible(editing);
        cancel.setVisible(editing);
        myProfile.setEnabled(!editing);
        readingSection.setVisible(!editing);
        editingSection.setVisible(editing);
    }

    private void choosePicture() {
        final JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Images (PNG, JPG, GIF)", "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        final File file = chooser.getSelectedFile();
        if (!file.isFile() || file.length() > MAX_PICTURE_BYTES) {
            showWarning("Choose an image file of at most 5 MB.");
            return;
        }
        try {
            final BufferedImage image = ImageIO.read(file);
            if (image == null) {
                throw new IOException("Unsupported image");
            }
            picture.setText(file.getAbsolutePath());
            avatar.setPicture(image);
            message.setForeground(Theme.MUTED);
            message.setText("Picture selected. Choose Save to keep it.");
        }
        catch (IOException exception) {
            showWarning("Unable to read this image. Choose another file.");
        }
    }

    private void showWarning(String text) {
        message.setForeground(Theme.ERROR);
        message.setText(text);
    }

    /** Fixed-width spacers for flow layouts. */
    private static final class Box {
        private Box() {
        }

        static JComponent gap(int width) {
            final JPanel spacer = new JPanel();
            spacer.setOpaque(false);
            spacer.setPreferredSize(new java.awt.Dimension(width, 1));
            return spacer;
        }
    }
}
