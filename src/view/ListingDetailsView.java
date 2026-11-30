package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import interface_adapter.bookmark_listing.BookmarkListingController;
import interface_adapter.bookmark_listing.BookmarkListingViewModel;
import interface_adapter.view_listing_details.ViewListingDetailsViewModel;
import view.components.Avatar;
import view.components.Card;
import view.components.Columns;
import view.components.EmptyState;
import view.components.HeightForWidth;
import view.components.Icons;
import view.components.ImageBox;
import view.components.Paragraph;
import view.components.Pill;
import view.components.ScrollPage;
import view.components.Stack;
import view.components.StyledButton;
import view.components.Theme;
import view.components.Ui;

/** The item page: photos, price, details and seller (User Story 5), with a Save button (User Story 6). */
public class ListingDetailsView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int MAX_WIDTH = 1180;
    private static final String LISTING = "listing";
    private static final String MISSING = "missing";
    private static final double PHOTO_RATIO = 1.4;
    private static final int THUMB_WIDTH = 78;
    private static final int THUMB_HEIGHT = 58;

    private final ImageBox mainPhoto = new ImageBox(Theme.RADIUS, true);
    private final JPanel thumbnails = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    private final List<ImageBox> thumbnailBoxes = new ArrayList<>();
    private final Pill status = new Pill("Active", Theme.SUCCESS_FILL, Theme.SUCCESS);
    private final JLabel posted = Ui.muted("");
    private final Paragraph title = Ui.paragraph("", Theme.serif(32), Theme.NAVY);
    private final JLabel price = Ui.label("", Theme.sans(Font.BOLD, 30), Theme.NAVY);
    private final JLabel conditionValue = factValue();
    private final JLabel categoryValue = factValue();
    private final JLabel campusValue = factValue();
    private final JLabel postedValue = factValue();
    private final Paragraph description = Ui.paragraph("", Theme.sans(Font.PLAIN, 15), Theme.BODY);
    private final StyledButton save = new StyledButton("Save", StyledButton.Variant.TONAL);
    private final StyledButton messageSeller = new StyledButton("Message seller",
            Icons.of(Icons.Glyph.CHAT, 17, Theme.WHITE), StyledButton.Variant.PRIMARY);
    private final transient Supplier<String> currentUser;
    private final JLabel saveError = Ui.errorLabel();
    private final Avatar sellerAvatar = new Avatar(46);
    private final JLabel sellerName = Ui.label("", Theme.sans(Font.BOLD, 15), Theme.INK);
    private final JLabel sellerRating = Ui.muted("");
    private final StyledButton viewSeller = new StyledButton("View profile", StyledButton.Variant.SECONDARY);
    private final EmptyState missing;
    private final CardLayout layout = new CardLayout();
    private final JPanel states = new JPanel(layout);
    private int listingId;
    private String sellerUsername;

    /**
     * Creates the item page.
     *
     * @param viewModel the listing shown
     * @param bookmarkViewModel the result of saving or unsaving
     * @param bookmarkController runs the bookmark use case
     * @param goBack returns to the previous screen
     * @param openSellerProfile opens a seller's profile by username
     * @param chat starts a chat with the seller and who is signed in, so own listings hide the button
     */
    public ListingDetailsView(ViewListingDetailsViewModel viewModel, BookmarkListingViewModel bookmarkViewModel,
                              BookmarkListingController bookmarkController, Runnable goBack,
                              Consumer<String> openSellerProfile, ChatActions chat) {
        super(new BorderLayout());
        this.currentUser = chat.currentUser;
        messageSeller.addActionListener(event -> chat.messageSeller.accept(listingId));
        setBackground(Theme.PAPER);

        final StyledButton backFromMissing = new StyledButton("Back to listings", StyledButton.Variant.SECONDARY);
        backFromMissing.addActionListener(event -> goBack.run());
        missing = new EmptyState(Icons.Glyph.BOX, "Listing unavailable", "", backFromMissing);

        final StyledButton back = new StyledButton("Back", Icons.of(Icons.Glyph.ARROW_LEFT, 16, Theme.BLUE),
                StyledButton.Variant.LINK);
        back.addActionListener(event -> goBack.run());

        final Columns body = new Columns(buildGallery(), buildInfo(), 0.55, 0, 28);

        states.setOpaque(false);
        states.add(body, LISTING);
        states.add(missing, MISSING);

        final Stack page = Stack.vertical().addCentered(back, 0).add(states, 16);
        page.setBorder(BorderFactory.createEmptyBorder(22, 0, 48, 0));
        add(ScrollPage.of(page, MAX_WIDTH), BorderLayout.CENTER);

        save.addActionListener(event -> bookmarkController.execute(listingId));
        viewSeller.addActionListener(event -> {
            if (sellerUsername != null) {
                openSellerProfile.accept(sellerUsername);
            }
        });
        viewModel.addPropertyChangeListener(event -> Ui.onEdt(() -> render(viewModel)));
        bookmarkViewModel.addPropertyChangeListener(event -> Ui.onEdt(() -> {
            if (bookmarkViewModel.getErrorMessage() == null) {
                saveError.setText(" ");
            }
            else {
                saveError.setText(bookmarkViewModel.getErrorMessage());
            }
        }));
    }

    private JComponent buildGallery() {
        final JPanel photoHolder = new PhotoHolder();
        photoHolder.add(mainPhoto, BorderLayout.CENTER);
        thumbnails.setOpaque(false);
        return Stack.vertical().add(photoHolder, 0).add(thumbnails, 12);
    }

    private JComponent buildInfo() {
        final JPanel facts = new JPanel(new GridLayout(2, 2, 16, 14));
        facts.setOpaque(false);
        facts.add(fact("Condition", conditionValue));
        facts.add(fact("Category", categoryValue));
        facts.add(fact("Campus", campusValue));
        facts.add(fact("Posted", postedValue));
        facts.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(14, 0, 14, 0)));

        save.setPreferredSize(new Dimension(150, Theme.CONTROL_HEIGHT));
        messageSeller.setPreferredSize(new Dimension(180, Theme.CONTROL_HEIGHT));
        final Stack actions = Stack.horizontal().addCentered(messageSeller, 0).addCentered(save, 10).addSpring();

        final JPanel sellerRow = new JPanel(new BorderLayout(12, 0));
        sellerRow.setOpaque(false);
        sellerRow.add(sellerAvatar, BorderLayout.WEST);
        sellerRow.add(Stack.vertical().add(sellerName, 0).add(sellerRating, 2), BorderLayout.CENTER);
        final JPanel sellerButton = new JPanel(new GridBagLayout());
        sellerButton.setOpaque(false);
        sellerButton.add(viewSeller);
        sellerRow.add(sellerButton, BorderLayout.EAST);
        final Stack seller = Stack.vertical()
                .add(Ui.label("SELLER", Theme.sans(Font.BOLD, 11.5f), Theme.MUTED), 0)
                .add(sellerRow, 10);
        seller.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(16, 0, 0, 0)));

        final Stack info = Stack.vertical()
                .add(Stack.horizontal().addCentered(status, 0).addCentered(posted, 10).addSpring(), 0)
                .add(title, 12)
                .add(price, 6)
                .add(facts, 16)
                .add(Ui.heading("Description", 16), 16)
                .add(description, 6)
                .add(actions, 20)
                .add(saveError, 6)
                .add(seller, 14);
        final Card card = new Card(new BorderLayout(), 26);
        card.add(info, BorderLayout.CENTER);
        return card;
    }

    private void render(ViewListingDetailsViewModel viewModel) {
        if (viewModel.getErrorMessage() != null) {
            missing.setText("Listing unavailable", viewModel.getErrorMessage());
            layout.show(states, MISSING);
            return;
        }
        layout.show(states, LISTING);
        listingId = viewModel.getListingId();
        sellerUsername = viewModel.getSellerUsername();
        title.setText(viewModel.getTitle());
        price.setText(viewModel.getPriceText());
        status.setText(viewModel.getStatusText());
        if ("Active".equals(viewModel.getStatusText())) {
            status.setColors(Theme.SUCCESS_FILL, Theme.SUCCESS);
        }
        else {
            status.setColors(Theme.TINT, Theme.BLUE);
        }
        posted.setText("Posted " + viewModel.getPostedText().toLowerCase(java.util.Locale.ROOT));
        conditionValue.setText(orDash(viewModel.getCondition()));
        categoryValue.setText(orDash(viewModel.getCategory()));
        campusValue.setText(orDash(viewModel.getCampus()));
        postedValue.setText(orDash(viewModel.getPostedText()));
        if (viewModel.getDescription() == null || viewModel.getDescription().isBlank()) {
            description.setText("The seller didn't add a description.");
        }
        else {
            description.setText(viewModel.getDescription());
        }
        sellerName.setText(viewModel.getSellerName());
        sellerRating.setText(viewModel.getSellerRatingText());
        sellerRating.setIcon(Icons.of(Icons.Glyph.STAR, 14, Theme.STAR));
        sellerAvatar.setPerson(viewModel.getSellerName(), null);
        viewSeller.setVisible(sellerUsername != null);
        messageSeller.setVisible(sellerUsername != null && !sellerUsername.equalsIgnoreCase(currentUser.get()));
        renderSaveButton(viewModel.isBookmarked());
        saveError.setText(" ");
        renderPhotos(viewModel.getImagePaths(), viewModel.getCategory());
        revalidate();
        repaint();
    }

    private void renderSaveButton(boolean saved) {
        if (saved) {
            save.setText("Saved");
            save.setIcon(Icons.of(Icons.Glyph.BOOKMARK_FILLED, 17, Theme.BLUE));
            save.setForeground(Theme.BLUE);
        }
        else {
            save.setText("Save");
            save.setIcon(Icons.of(Icons.Glyph.BOOKMARK, 17, Theme.INK));
            save.setForeground(Theme.INK);
        }
    }

    private void renderPhotos(List<String> paths, String category) {
        thumbnails.removeAll();
        thumbnailBoxes.clear();
        if (paths.isEmpty()) {
            mainPhoto.setImage(null, category);
        }
        else {
            mainPhoto.setImage(paths.get(0), category);
        }
        if (paths.size() > 1) {
            for (String path : paths) {
                final ImageBox thumb = new ImageBox(6, true);
                thumb.setImage(path, category);
                thumb.setPreferredSize(new Dimension(THUMB_WIDTH, THUMB_HEIGHT));
                thumb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                thumb.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent event) {
                        mainPhoto.setImage(path, category);
                        selectThumbnail(thumb);
                    }
                });
                final JPanel gap = new JPanel(new BorderLayout());
                gap.setOpaque(false);
                gap.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
                gap.add(thumb, BorderLayout.CENTER);
                thumbnails.add(gap);
                thumbnailBoxes.add(thumb);
            }
            selectThumbnail(thumbnailBoxes.get(0));
        }
        thumbnails.revalidate();
        thumbnails.repaint();
    }

    private void selectThumbnail(ImageBox selected) {
        for (ImageBox box : thumbnailBoxes) {
            box.setSelected(box == selected);
        }
    }

    private static JLabel factValue() {
        return Ui.label("", Theme.sans(Font.BOLD, 14.5f), Theme.INK);
    }

    private static JComponent fact(String name, JLabel value) {
        return Stack.vertical().add(Ui.label(name, Theme.sans(Font.PLAIN, 12.5f), Theme.MUTED), 0).add(value, 2);
    }

    private static String orDash(String value) {
        if (value == null || value.isBlank()) {
            return "\u2014";
        }
        return value;
    }

    /** Keeps the main photo at a fixed shape as the window resizes. */
    private static final class PhotoHolder extends JPanel implements HeightForWidth {
        private static final long serialVersionUID = 1L;

        PhotoHolder() {
            super(new BorderLayout());
            setOpaque(false);
        }

        @Override
        public int heightForWidth(int width) {
            return (int) (width / PHOTO_RATIO);
        }

        @Override
        public Dimension getPreferredSize() {
            int width = getWidth();
            if (width <= 0) {
                width = 600;
            }
            return new Dimension(width, heightForWidth(width));
        }
    }

    /**
     * What the Message seller button needs.
     *
     * @author Tony Lin
     */
    public static final class ChatActions {
        private final IntConsumer messageSeller;
        private final Supplier<String> currentUser;

        /**
         * Groups the chat actions.
         *
         * @param messageSeller opens the chat about a listing, by listing ID
         * @param currentUser returns the signed-in username
         */
        public ChatActions(IntConsumer messageSeller, Supplier<String> currentUser) {
            this.messageSeller = messageSeller;
            this.currentUser = currentUser;
        }
    }
}
