package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.function.IntConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;

import interface_adapter.create_listing.CreateListingController;
import interface_adapter.create_listing.CreateListingViewModel;
import interface_adapter.shared.DisplayFormat;
import view.components.Card;
import view.components.Columns;
import view.components.Dropdown;
import view.components.Icons;
import view.components.PhotoTile;
import view.components.ScrollPage;
import view.components.Stack;
import view.components.StyledButton;
import view.components.TextAreaInput;
import view.components.TextInput;
import view.components.Theme;
import view.components.Ui;

/**
 * The Sell form (User Story 3), with a live preview of how the listing will look.
 *
 * @author Tony Lin
 */
public class CreateListingView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(CreateListingView.class.getName());
    private static final int MAX_WIDTH = 1120;
    private static final int PREVIEW_WIDTH = 300;
    private static final int MAX_PHOTOS = CreateListingViewModel.MAX_PHOTOS;
    private static final int PHOTO_GAP = 10;
    private static final String[] CATEGORIES = {"", "Books", "Electronics", "Furniture", "Clothing",
        "Bikes & gear", "Home & kitchen", "Other"};
    private static final String[] CONDITIONS = {"", "New", "Like new", "Good", "Fair", "Poor"};
    private static final String[] CAMPUSES = {"", "St. George", "Mississauga", "Scarborough"};

    private final transient CreateListingController controller;
    private final TextInput title = new TextInput("e.g. CSC207 textbook, barely used");
    private final TextAreaInput description = new TextAreaInput(5);
    private final TextInput price = new TextInput("0.00");
    private final Dropdown<String> category = new Dropdown<>(CATEGORIES, "Choose a category");
    private final Dropdown<String> condition = new Dropdown<>(CONDITIONS, "Choose a condition");
    private final Dropdown<String> campus = new Dropdown<>(CAMPUSES, "Choose a campus");
    private final List<File> photos = new ArrayList<>();
    private final JPanel photoRow = new JPanel();
    private final JLabel photoCount = Ui.muted("");
    private final JLabel error = Ui.errorLabel();
    private final StyledButton publish = new StyledButton("Publish listing", StyledButton.Variant.PRIMARY);
    private final StyledButton cancel = new StyledButton("Cancel", StyledButton.Variant.SECONDARY);
    private final ListingCard preview = new ListingCard(null);
    private boolean submitting;

    /**
     * Creates the form.
     *
     * @param controller runs the create-listing use case
     * @param viewModel the result of publishing
     * @param onCancel leaves the form
     * @param onPublished opens the new listing by ID
     */
    public CreateListingView(CreateListingController controller, CreateListingViewModel viewModel,
                             Runnable onCancel, IntConsumer onPublished) {
        super(new BorderLayout());
        this.controller = controller;
        setBackground(Theme.PAPER);

        final Stack heading = Stack.vertical()
                .add(Ui.pageHeading("Sell an item"), 0)
                .add(Ui.muted("Clear photos and a fair price help your listing sell faster."), 6);
        final Columns columns = new Columns(buildForm(), buildPreview(), 0, PREVIEW_WIDTH, 28);
        final Stack page = Stack.vertical().add(heading, 0).add(columns, 22);
        page.setBorder(BorderFactory.createEmptyBorder(30, 0, 48, 0));
        add(ScrollPage.of(page, MAX_WIDTH), BorderLayout.CENTER);

        cancel.addActionListener(event -> {
            reset();
            onCancel.run();
        });
        publish.addActionListener(event -> publishListing());
        viewModel.addListener(event -> Ui.onEdt(() -> {
            if (CreateListingViewModel.ERROR.equals(event.getPropertyName())) {
                error.setText("<html>" + event.getNewValue() + "</html>");
            }
            else if (CreateListingViewModel.PUBLISHED_LISTING.equals(event.getPropertyName())) {
                reset();
                onPublished.accept((Integer) event.getNewValue());
            }
        }));
        renderPhotos();
        updatePreview();
    }

    private JComponent buildForm() {
        final JPanel priceAndCategory = new JPanel(new GridLayout(1, 2, 14, 0));
        priceAndCategory.setOpaque(false);
        priceAndCategory.add(Ui.field("Price (CAD)", price));
        priceAndCategory.add(Ui.field("Category", category));
        final JPanel conditionAndCampus = new JPanel(new GridLayout(1, 2, 14, 0));
        conditionAndCampus.setOpaque(false);
        conditionAndCampus.add(Ui.field("Condition", condition));
        conditionAndCampus.add(Ui.field("Campus", campus));

        photoRow.setOpaque(false);
        photoRow.setLayout(new BoxLayout(photoRow, BoxLayout.X_AXIS));
        final JPanel photoHead = new JPanel(new BorderLayout());
        photoHead.setOpaque(false);
        photoHead.add(Ui.fieldLabel("Photos", photoRow), BorderLayout.WEST);
        photoHead.add(photoCount, BorderLayout.EAST);

        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(publish);

        final Stack form = Stack.vertical()
                .add(Ui.field("Title", title), 0)
                .add(Ui.field("Description", description), 16)
                .add(priceAndCategory, 16)
                .add(conditionAndCampus, 16)
                .add(photoHead, 20)
                .add(Ui.muted("JPG or PNG. The first photo is the cover."), 2)
                .add(photoRow, 10)
                .add(error, 18)
                .add(actions, 8);
        final Card card = new Card(new BorderLayout(), 28);
        card.add(form, BorderLayout.CENTER);

        final DocumentListener changes = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                updatePreview();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updatePreview();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updatePreview();
            }
        };
        title.getDocument().addDocumentListener(changes);
        price.getDocument().addDocumentListener(changes);
        category.addActionListener(event -> updatePreview());
        condition.addActionListener(event -> updatePreview());
        campus.addActionListener(event -> updatePreview());
        return card;
    }

    private JComponent buildPreview() {
        final JLabel label = Ui.label("PREVIEW", Theme.sans(Font.BOLD, 11.5f), Theme.MUTED);
        final JPanel previewHolder = new JPanel(new BorderLayout());
        previewHolder.setOpaque(false);
        previewHolder.add(preview, BorderLayout.CENTER);
        previewHolder.setPreferredSize(new java.awt.Dimension(PREVIEW_WIDTH,
                preview.heightForWidth(PREVIEW_WIDTH)));

        final Stack tips = Stack.vertical()
                .add(Ui.heading("Tips for a quick sale", 14.5f), 0)
                .add(tip("Use natural light and show any wear."), 10)
                .add(tip("Mention course codes for textbooks."), 8)
                .add(tip("Meet in a public spot on campus."), 8);
        final Card tipsCard = new Card(new BorderLayout(), 18);
        tipsCard.setColors(Theme.HERO, Theme.HERO_LINE);
        tipsCard.add(tips, BorderLayout.CENTER);
        return Stack.vertical().add(label, 0).add(previewHolder, 10).add(tipsCard, 20);
    }

    private static JComponent tip(String text) {
        final JLabel label = Ui.label(text, Theme.sans(Font.PLAIN, 13), Theme.BODY);
        label.setIcon(Icons.of(Icons.Glyph.CHECK, 15, Theme.SUCCESS));
        label.setIconTextGap(8);
        return label;
    }

    private void updatePreview() {
        String shownTitle = title.getText().trim();
        if (shownTitle.isEmpty()) {
            shownTitle = "Your item's title";
        }
        String shownPrice = "$0";
        try {
            final String typed = price.getText().trim().replace("$", "");
            if (!typed.isEmpty()) {
                shownPrice = DisplayFormat.price(Double.parseDouble(typed));
            }
        }
        catch (NumberFormatException exception) {
            shownPrice = "$\u2014";
        }
        String cover = null;
        if (!photos.isEmpty()) {
            cover = photos.get(0).getAbsolutePath();
        }
        preview.show(0, shownTitle, shownPrice,
                DisplayFormat.joinDetails(campus.getSelectedText(), condition.getSelectedText()),
                cover, category.getSelectedText());
    }

    private void renderPhotos() {
        photoRow.removeAll();
        for (File photo : photos) {
            if (photoRow.getComponentCount() > 0) {
                photoRow.add(Box.createHorizontalStrut(PHOTO_GAP));
            }
            photoRow.add(PhotoTile.photo(photo.getAbsolutePath(), () -> {
                if (!submitting) {
                    photos.remove(photo);
                    error.setText(" ");
                    renderPhotos();
                }
            }));
        }
        if (photos.size() < MAX_PHOTOS) {
            if (photoRow.getComponentCount() > 0) {
                photoRow.add(Box.createHorizontalStrut(PHOTO_GAP));
            }
            photoRow.add(PhotoTile.addButton(this::choosePhotos));
        }
        photoCount.setText(photos.size() + " / " + MAX_PHOTOS);
        photoRow.revalidate();
        photoRow.repaint();
        updatePreview();
    }

    private void choosePhotos() {
        if (submitting) {
            return;
        }
        final JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("JPG and PNG photos", "jpg", "jpeg", "png"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        final Set<File> combined = new LinkedHashSet<>(photos);
        for (File file : chooser.getSelectedFiles()) {
            combined.add(file);
        }
        if (combined.size() > MAX_PHOTOS) {
            error.setText("You can add up to " + MAX_PHOTOS + " photos.");
            return;
        }
        photos.clear();
        photos.addAll(combined);
        error.setText(" ");
        renderPhotos();
    }

    private void publishListing() {
        if (submitting) {
            return;
        }
        final List<String> paths = new ArrayList<>();
        for (File photo : photos) {
            paths.add(photo.getAbsolutePath());
        }
        final String[] values = {title.getText(), description.getText(), price.getText(),
            category.getSelectedText(), condition.getSelectedText(), campus.getSelectedText()};
        error.setText(" ");
        setSubmitting(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.execute(values[0], values[1], values[2], values[3], values[4], values[5], paths);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                }
                catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    error.setText("Publishing was interrupted. Please try again.");
                }
                catch (ExecutionException exception) {
                    LOGGER.log(Level.SEVERE, "Unexpected error while publishing a listing.", exception.getCause());
                    error.setText("Couldn't publish the listing. Please try again.");
                }
                finally {
                    setSubmitting(false);
                }
            }
        }.execute();
    }

    private void setSubmitting(boolean value) {
        this.submitting = value;
        for (JComponent control : new JComponent[] {title, description.getTextArea(), price, category, condition,
            campus, publish, cancel}) {
            control.setEnabled(!value);
        }
        if (value) {
            publish.setText("Publishing\u2026");
        }
        else {
            publish.setText("Publish listing");
        }
    }

    /** Clears the form. */
    public void reset() {
        title.setText("");
        description.setText("");
        price.setText("");
        category.setSelectedIndex(0);
        condition.setSelectedIndex(0);
        campus.setSelectedIndex(0);
        photos.clear();
        error.setText(" ");
        renderPhotos();
    }
}
