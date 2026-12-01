package view;

import interface_adapter.edit_profile.EditProfileController;
import interface_adapter.view_profile.ProfileState;
import interface_adapter.view_profile.ProfileViewModel;
import interface_adapter.view_profile.ViewProfileController;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * The profile screen for Use Case 3 (View Profile) and Use Case 4 (Edit Profile).
 * It keeps the user's draft while editing, but has no business rules or storage.
 *
 * @author Tony Lin
 */
public class ProfileView extends JPanel {
    private static final long MAX_PICTURE_BYTES = 5L * 1024 * 1024;
    private static final int AVATAR_SIZE = 140;

    private final ProfileViewModel viewModel;
    private final JTextField name = new JTextField();
    private final JTextField picture = new JTextField();
    private final JTextArea bio = new JTextArea(5, 30);
    private final JComboBox<String> campus = new JComboBox<>(
            new String[] {"St. George", "Scarborough", "Mississauga"});
    private final JLabel avatar = new JLabel("No profile picture", SwingConstants.CENTER);
    private final JLabel rating = new JLabel(" ");
    private final JLabel message = new JLabel(" ");
    private final DefaultListModel<String> listings = new DefaultListModel<>();
    private final JButton edit = new JButton("Edit profile");
    private final JButton save = new JButton("Save");
    private final JButton cancel = new JButton("Cancel");
    private final JButton choosePicture = new JButton("Choose picture");
    private final JButton clearPicture = new JButton("Remove picture");
    private final JButton myProfile = new JButton("My profile");

    /**
     * Builds the screen.
     *
     * @param viewModel the profile view model
     * @param viewController opens profiles
     * @param editController edits the signed-in user's profile
     */
    public ProfileView(ProfileViewModel viewModel, ViewProfileController viewController,
                       EditProfileController editController) {
        super(new BorderLayout(12, 12));
        this.viewModel = viewModel;
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        final JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEFT));
        navigation.add(myProfile);
        add(navigation, BorderLayout.NORTH);

        final JPanel fields = new JPanel(new GridLayout(0, 1, 4, 4));
        fields.add(labelFor("Display name", name));
        fields.add(name);
        fields.add(labelFor("Profile picture (local file)", picture));
        fields.add(picture);
        final JPanel pictureButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pictureButtons.add(choosePicture);
        pictureButtons.add(clearPicture);
        fields.add(pictureButtons);
        fields.add(labelFor("Campus", campus));
        fields.add(campus);
        bio.setLineWrap(true);
        bio.setWrapStyleWord(true);
        final JPanel details = new JPanel(new BorderLayout(8, 8));
        details.add(fields, BorderLayout.NORTH);
        final JScrollPane bioScroll = new JScrollPane(bio);
        bioScroll.setBorder(BorderFactory.createTitledBorder("Bio"));
        details.add(bioScroll, BorderLayout.CENTER);
        details.add(rating, BorderLayout.SOUTH);

        final JPanel content = new JPanel(new BorderLayout(12, 12));
        avatar.setPreferredSize(new Dimension(AVATAR_SIZE + 10, AVATAR_SIZE + 10));
        content.add(avatar, BorderLayout.WEST);
        content.add(details, BorderLayout.CENTER);
        final JList<String> listingList = new JList<>(listings);
        listingList.setVisibleRowCount(5);
        final JScrollPane listingScroll = new JScrollPane(listingList);
        listingScroll.setBorder(BorderFactory.createTitledBorder("Active listings"));
        content.add(listingScroll, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);

        final JPanel footer = new JPanel(new BorderLayout());
        final JPanel actions = new JPanel();
        actions.add(edit);
        actions.add(save);
        actions.add(cancel);
        footer.add(actions, BorderLayout.NORTH);
        footer.add(message, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);

        myProfile.addActionListener(event -> viewController.viewOwnProfile());
        edit.addActionListener(event -> editController.startEditing(viewModel.getState().getUsername()));
        cancel.addActionListener(event -> editController.cancel(viewModel.getState().getUsername()));
        save.addActionListener(event -> editController.execute(viewModel.getState().getUsername(),
                name.getText(), picture.getText(), bio.getText(), (String) campus.getSelectedItem()));
        choosePicture.addActionListener(event -> choosePicture());
        clearPicture.addActionListener(event -> {
            picture.setText("");
            showPicture("");
        });
        viewModel.addPropertyChangeListener(event -> {
            if (ProfileViewModel.STATE.equals(event.getPropertyName())) {
                render();
            }
            showMessage(viewModel.getState().getMessage());
        });
        setEditing(false);
        edit.setEnabled(false);
    }

    private static JLabel labelFor(String text, java.awt.Component field) {
        final JLabel label = new JLabel(text);
        label.setLabelFor(field);
        return label;
    }

    private void render() {
        final ProfileState state = viewModel.getState();
        name.setText(state.getDisplayName());
        picture.setText(state.getProfileImage());
        bio.setText(state.getBio());
        campus.setSelectedItem(state.getCampus());
        rating.setText(state.getRating().isEmpty() ? " " : state.getRating());
        listings.clear();
        for (String listing : state.getListings()) {
            listings.addElement(listing);
        }
        if (listings.isEmpty()) {
            listings.addElement("No active listings.");
        }
        setEditing(state.isEditing());
        edit.setEnabled(state.isOwnProfile() && !state.isEditing());
        showPicture(state.getProfileImage());
    }

    private void showMessage(String text) {
        if (text == null || text.isEmpty()) {
            message.setText(" ");
        }
        else {
            message.setText(text);
        }
    }

    private void setEditing(boolean editing) {
        name.setEditable(editing);
        bio.setEditable(editing);
        campus.setEnabled(editing);
        picture.setEditable(false);
        choosePicture.setEnabled(editing);
        clearPicture.setEnabled(editing);
        save.setVisible(editing);
        cancel.setVisible(editing);
        myProfile.setEnabled(!editing);
    }

    private void choosePicture() {
        final JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Images (PNG, JPG, GIF)", "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        final File file = chooser.getSelectedFile();
        if (!file.isFile() || file.length() > MAX_PICTURE_BYTES) {
            showMessage("Choose an image file of at most 5 MB.");
            return;
        }
        try {
            final BufferedImage image = ImageIO.read(file);
            if (image == null) {
                throw new IOException("Unsupported image");
            }
            picture.setText(file.getAbsolutePath());
            setAvatar(image);
            showMessage("Picture selected. Choose Save to keep it.");
        }
        catch (IOException exception) {
            showMessage("Unable to read this image. Choose another file.");
        }
    }

    private void showPicture(String path) {
        avatar.setIcon(null);
        if (path.isEmpty()) {
            avatar.setText("No profile picture");
            return;
        }
        avatar.setText("Picture unavailable");
        final File file = new File(path);
        if (file.isFile() && file.length() <= MAX_PICTURE_BYTES) {
            try {
                final BufferedImage image = ImageIO.read(file);
                if (image != null) {
                    setAvatar(image);
                }
            }
            catch (IOException exception) {
                // A missing or unreadable picture doesn't stop anyone viewing the profile.
                avatar.setText("Picture unavailable");
            }
        }
    }

    private void setAvatar(BufferedImage image) {
        final double scale = Math.min((double) AVATAR_SIZE / image.getWidth(),
                (double) AVATAR_SIZE / image.getHeight());
        avatar.setText("");
        avatar.setIcon(new ImageIcon(image.getScaledInstance(Math.max(1, (int) (image.getWidth() * scale)),
                Math.max(1, (int) (image.getHeight() * scale)), Image.SCALE_SMOOTH)));
    }
}
