package view;

import Entities.ListingImages;
import interface_adapter.create_listing.CreateListingController;
import interface_adapter.create_listing.CreateListingViewModel;
import use_case.create_listing.CreateListingOutputData;
import use_case.create_listing.CreateListingInputData;
import use_case.listing_drafts.ListingDraft;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import static view.MarketplaceStyle.ButtonKind.PRIMARY;
import static view.MarketplaceStyle.ButtonKind.SECONDARY;

public final class CreateListingView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(CreateListingView.class.getName());
    private static final int FORM_WIDTH = 690;
    private static final int MAX_PHOTOS = ListingImages.MAX_PHOTOS;

    private final CreateListingController controller;
    private final JTextField title = new JTextField(30);
    private final JTextArea description = new JTextArea(4, 30);
    private final JTextField price = new JTextField(10);
    private final JComboBox<String> category = new JComboBox<>(new String[]{
            "", "Books", "Electronics", "Furniture", "Clothing", "Bikes & gear", "Home & kitchen", "Other"});
    private final JComboBox<String> condition = new JComboBox<>(new String[]{
            "", "New", "Like new", "Good", "Fair", "Poor"});
    private final DefaultListModel<File> selectedPhotos = new DefaultListModel<>();
    private final JList<File> photos = new JList<>(selectedPhotos);
    private final JLabel photoCount = MarketplaceStyle.label("", 12, Font.PLAIN, MarketplaceStyle.MUTED);
    private final JLabel error = MarketplaceStyle.label(" ", 13, Font.PLAIN, MarketplaceStyle.ERROR);
    private final JButton addPhotos = MarketplaceStyle.button("Add Photos", SECONDARY);
    private final JButton removePhoto = MarketplaceStyle.button("Remove Selected", SECONDARY);
    private final JButton publish = MarketplaceStyle.button("Publish", PRIMARY);
    private final JButton cancel = MarketplaceStyle.button("Cancel", SECONDARY);
    private final JPanel actions = MarketplaceStyle.clear(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final JButton saveDraft = MarketplaceStyle.button("Save Draft", SECONDARY);
    private boolean submitting;

    public CreateListingView(CreateListingController controller, CreateListingViewModel viewModel,
                             Runnable goBack, Consumer<CreateListingOutputData> showListing) {
        super(new BorderLayout(0, 12));
        this.controller = controller;
        setBackground(MarketplaceStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(15, 24, 18, 24));

        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        for (JComponent field : List.of(title, description, price, category, condition)) {
            MarketplaceStyle.field(field);
        }
        JPanel form = MarketplaceStyle.panel(null, MarketplaceStyle.SURFACE, MarketplaceStyle.LINE, 19);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        addRow(form, MarketplaceStyle.label("Create a Listing", 32, Font.BOLD, MarketplaceStyle.NAVY));
        addRow(form, MarketplaceStyle.labeledField("Title", title, title));
        addRow(form, MarketplaceStyle.labeledField("Description", MarketplaceStyle.scroll(description), description));
        JPanel summary = MarketplaceStyle.clear(new GridLayout(1, 3, 10, 0));
        summary.add(MarketplaceStyle.labeledField("Price (CAD)", price, price));
        summary.add(MarketplaceStyle.labeledField("Category", category, category));
        summary.add(MarketplaceStyle.labeledField("Condition", condition, condition));
        addRow(form, summary);
        addRow(form, MarketplaceStyle.labeledField("Photos", buildPhotoPicker(), photos));

        add(MarketplaceStyle.centered(form, FORM_WIDTH), BorderLayout.CENTER);

        actions.add(cancel);
        actions.add(publish);
        JPanel bar = MarketplaceStyle.panel(new BorderLayout(8, 4),
                MarketplaceStyle.SURFACE, MarketplaceStyle.LINE, 9);
        bar.add(error, BorderLayout.NORTH);
        bar.add(actions, BorderLayout.SOUTH);
        bar.setPreferredSize(new Dimension(FORM_WIDTH, bar.getPreferredSize().height));
        JPanel footer = MarketplaceStyle.clear(new FlowLayout(FlowLayout.CENTER, 0, 0));
        footer.add(bar);
        add(footer, BorderLayout.SOUTH);

        cancel.addActionListener(event -> {
            reset();
            goBack.run();
        });
        publish.addActionListener(event -> publishListing());
        viewModel.addListener(event -> SwingUtilities.invokeLater(() -> {
            if (CreateListingViewModel.ERROR.equals(event.getPropertyName())) {
                error.setText((String) event.getNewValue());
            } else if (CreateListingViewModel.PUBLISHED_LISTING.equals(event.getPropertyName())) {
                reset();
                showListing.accept((CreateListingOutputData) event.getNewValue());
            }
        }));
    }

    public void enableDraftSaving(ListingDraft draft, Predicate<CreateListingInputData> save,
                                  Runnable onSaved, Supplier<String> saveError) {
        actions.add(saveDraft, 0);
        saveDraft.addActionListener(event -> saveDraft(save, onSaved, saveError));
        if (draft != null) {
            CreateListingInputData form = draft.getForm();
            title.setText(form.getTitle());
            description.setText(form.getDescription());
            price.setText(form.getPrice());
            category.setSelectedItem(form.getCategory());
            condition.setSelectedItem(form.getCondition());
            for (String path : form.getImagePaths()) {
                selectedPhotos.addElement(new File(path));
            }
            updatePhotoControls();
            publish.setVisible(false);
        }
    }

    private void saveDraft(Predicate<CreateListingInputData> save, Runnable onSaved, Supplier<String> saveError) {
        CreateListingInputData form = readForm();
        error.setText("Saving draft...");
        setSubmitting(true);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return save.test(form);
            }

            @Override
            protected void done() {
                boolean saved = false;
                try {
                    saved = get();
                    if (!saved) {
                        error.setText(saveError.get());
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    error.setText("Draft saving was interrupted.");
                } catch (ExecutionException exception) {
                    LOGGER.log(Level.WARNING, "Unable to finish saving a draft.", exception.getCause());
                    error.setText("Couldn’t confirm the save. Check Drafts before retrying.");
                } finally {
                    setSubmitting(false);
                }
                if (saved) {
                    onSaved.run();
                }
            }
        }.execute();
    }

    private JPanel buildPhotoPicker() {
        photos.setVisibleRowCount(3);
        photos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        photos.setCellRenderer((list, value, index, selected, focused) ->
                renderer.getListCellRendererComponent(list, value.getName(), index, selected, focused));
        photos.addListSelectionListener(event -> updatePhotoControls());
        addPhotos.addActionListener(event -> choosePhotos());
        removePhoto.addActionListener(event -> {
            int selected = photos.getSelectedIndex();
            if (selected >= 0) {
                selectedPhotos.remove(selected);
                error.setText(" ");
                updatePhotoControls();
            }
        });

        JPanel controls = MarketplaceStyle.clear(new FlowLayout(FlowLayout.LEFT, 6, 0));
        controls.add(addPhotos);
        controls.add(removePhoto);
        controls.add(photoCount);
        JPanel picker = MarketplaceStyle.clear(new BorderLayout(0, 6));
        photos.setOpaque(false);
        photos.setBorder(MarketplaceStyle.inputBorder());
        picker.add(MarketplaceStyle.scroll(photos), BorderLayout.CENTER);
        picker.add(controls, BorderLayout.SOUTH);
        updatePhotoControls();
        return picker;
    }

    private void choosePhotos() {
        JFileChooser photoChooser = new JFileChooser();
        photoChooser.setMultiSelectionEnabled(true);
        photoChooser.setAcceptAllFileFilterUsed(false);
        photoChooser.setFileFilter(new FileNameExtensionFilter("JPG and PNG photos", "jpg", "jpeg", "png"));
        if (photoChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Set<File> combined = new LinkedHashSet<>();
        for (int i = 0; i < selectedPhotos.size(); i++) {
            combined.add(selectedPhotos.get(i));
        }
        combined.addAll(Arrays.asList(photoChooser.getSelectedFiles()));
        if (combined.size() > MAX_PHOTOS) {
            error.setText("Maximum " + MAX_PHOTOS + " photos.");
            return;
        }

        selectedPhotos.clear();
        combined.forEach(selectedPhotos::addElement);
        error.setText(" ");
        updatePhotoControls();
    }

    private CreateListingInputData readForm() {
        List<String> paths = Collections.list(selectedPhotos.elements()).stream()
                .map(File::getAbsolutePath)
                .collect(Collectors.toList());
        return new CreateListingInputData(title.getText(), description.getText(), price.getText(),
                (String) category.getSelectedItem(), (String) condition.getSelectedItem(), paths);
    }

    private void publishListing() {
        if (submitting) {
            return;
        }
        CreateListingInputData form = readForm();
        error.setText("Publishing...");
        setSubmitting(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.execute(form.getTitle(), form.getDescription(), form.getPrice(), form.getCategory(),
                        form.getCondition(), form.getImagePaths());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    error.setText("Publishing was interrupted. Please try again.");
                } catch (ExecutionException exception) {
                    LOGGER.log(Level.SEVERE, "Unexpected error while publishing a listing.", exception.getCause());
                    error.setText("Couldn't finish publishing the listing. Please try again.");
                } finally {
                    setSubmitting(false);
                }
            }
        }.execute();
    }

    private void setSubmitting(boolean submitting) {
        this.submitting = submitting;
        putClientProperty(MarketplaceShell.NAVIGATION_LOCKED, submitting);
        for (JComponent control : List.of(title, description, price, category, condition,
                photos, addPhotos, saveDraft, publish, cancel)) {
            control.setEnabled(!submitting);
        }
        updatePhotoControls();
    }

    private void updatePhotoControls() {
        photoCount.setText(selectedPhotos.size() + " / " + MAX_PHOTOS + " photos");
        removePhoto.setEnabled(!submitting && photos.getSelectedIndex() >= 0);
    }

    private void reset() {
        title.setText("");
        description.setText("");
        price.setText("");
        category.setSelectedIndex(0);
        condition.setSelectedIndex(0);
        selectedPhotos.clear();
        error.setText(" ");
        updatePhotoControls();
    }

    private static void addRow(JPanel form, JComponent row) {
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(row);
        form.add(Box.createVerticalStrut(10));
    }
}
