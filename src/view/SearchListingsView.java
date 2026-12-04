package view;

import interface_adapter.searchListings.searchListingsController;
import interface_adapter.searchListings.searchListingsViewModel;
import interface_adapter.searchListings.searchListingsViewModel.SearchResult;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import static view.MarketplaceStyle.ButtonKind.NAVIGATION;
import static view.MarketplaceStyle.ButtonKind.SECONDARY;

/** Browse and filter the listings returned by the existing search use case. */
public final class SearchListingsView extends JPanel {
    private static final String ANY_CATEGORY = "Any category";
    private static final String ANY_CONDITION = "Any condition";
    private static final String ANY_CAMPUS = "Any campus";

    private final JTextField keyword = new JTextField(26);
    private final JComboBox<String> category = new JComboBox<>(new String[]{
            ANY_CATEGORY, "Books", "Electronics", "Furniture", "Clothing",
            "Bikes & gear", "Home & kitchen", "Other"});
    private final JComboBox<String> condition = new JComboBox<>(new String[]{
            ANY_CONDITION, "New", "Like new", "Good", "Fair", "Poor"});
    private final JComboBox<String> campus = new JComboBox<>(new String[]{
            ANY_CAMPUS, "St. George", "Mississauga", "Scarborough"});
    private final JTextField minimumPrice = new JTextField(4);
    private final JTextField maximumPrice = new JTextField(4);
    private final JComboBox<String> sort = new JComboBox<>(new String[]{
            "Newest", "Price: low to high", "Price: high to low"});
    private final ListingCardGrid results = new ListingCardGrid();
    private final JLabel resultsTitle = MarketplaceStyle.label("Browse listings", 25, Font.BOLD, MarketplaceStyle.INK);
    private final JLabel message = MarketplaceStyle.label(" ", 13, Font.PLAIN, MarketplaceStyle.MUTED);
    private final Consumer<Integer> onSelectListing;
    private searchListingsController controller;
    private List<SearchResult> displayedListings = List.of();
    private boolean resetting;
    private boolean searching;
    private int requestedRevision;
    private int activeRevision;
    private Runnable pendingSearch;

    public SearchListingsView() {
        this(null);
    }

    public SearchListingsView(Consumer<Integer> onSelectListing) {
        this(onSelectListing, null);
    }

    public SearchListingsView(Consumer<Integer> onSelectListing, String defaultCampus) {
        super(new BorderLayout());
        this.onSelectListing = onSelectListing;
        selectDefaultCampus(defaultCampus);
        setBackground(MarketplaceStyle.PAPER);

        JPanel page = MarketplaceStyle.page(new BorderLayout(0, 24));
        page.setBorder(BorderFactory.createEmptyBorder(22, 28, 26, 28));
        page.add(hero(), BorderLayout.NORTH);

        JPanel catalog = MarketplaceStyle.clear(new BorderLayout(23, 0));
        JPanel sidebar = MarketplaceStyle.clear(new BorderLayout());
        sidebar.add(filters(), BorderLayout.NORTH);
        catalog.add(sidebar, BorderLayout.WEST);
        catalog.add(listingResults(), BorderLayout.CENTER);
        page.add(catalog, BorderLayout.CENTER);
        add(MarketplaceStyle.scroll(page), BorderLayout.CENTER);
    }

    private void selectDefaultCampus(String defaultCampus) {
        if (defaultCampus == null) {
            return;
        }
        String name = defaultCampus.strip();
        for (int index = 1; index < campus.getItemCount(); index++) {
            if (name.equalsIgnoreCase(campus.getItemAt(index))) {
                campus.setSelectedIndex(index);
                return;
            }
        }
    }

    private JPanel hero() {
        JPanel banner = new JPanel(new GridBagLayout()) {
            @Override
            public void paint(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    // Apply one rounded outline to the background and the photo.
                    g.clip(MarketplaceStyle.roundedShape(0, 0, getWidth(), getHeight()));
                    g.setColor(getBackground());
                    g.fillRect(0, 0, getWidth(), getHeight());
                    super.paint(g);
                } finally {
                    g.dispose();
                }
            }

            @Override
            protected boolean isPaintingOrigin() {
                return true;
            }
        };
        banner.setOpaque(false);
        banner.setBackground(MarketplaceStyle.NAVY);
        JPanel content = MarketplaceStyle.clear(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(26, 26, 26, 26));
        JPanel copy = MarketplaceStyle.clear(new BorderLayout(0, 8));
        JLabel title = MarketplaceStyle.label("Find it on campus.", 56, Font.BOLD, MarketplaceStyle.SURFACE);
        Font headline = new Font("Garamond", Font.BOLD, title.getFont().getSize());
        if (!"Garamond".equals(headline.getFamily(Locale.ROOT))) {
            headline = new Font(Font.SERIF, Font.BOLD, headline.getSize());
        }
        title.setFont(headline);
        copy.add(title, BorderLayout.CENTER);
        copy.add(MarketplaceStyle.label("Buy and sell secondhand with U of T students.",
                15, Font.PLAIN, MarketplaceStyle.TINT), BorderLayout.SOUTH);
        content.add(copy, BorderLayout.NORTH);

        MarketplaceStyle.field(keyword);
        keyword.getAccessibleContext().setAccessibleName("Search listings");
        JButton searchButton = MarketplaceStyle.button("Search", SECONDARY);
        searchButton.addActionListener(event -> search());
        keyword.addActionListener(event -> search());
        JPanel searchBar = MarketplaceStyle.clear(new BorderLayout(6, 0));
        searchBar.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        JPanel searchField = MarketplaceStyle.panel(new BorderLayout(), MarketplaceStyle.SURFACE, null, 0);
        searchField.add(keyword, BorderLayout.CENTER);
        searchBar.add(searchField, BorderLayout.CENTER);
        searchBar.add(searchButton, BorderLayout.EAST);
        JPanel searchRow = MarketplaceStyle.clear(new FlowLayout(FlowLayout.LEFT, 0, 0));
        searchRow.add(searchBar);
        content.add(searchRow, BorderLayout.SOUTH);

        CampusBannerPhoto photo = new CampusBannerPhoto();
        photo.showCampus((String) campus.getSelectedItem());
        campus.addActionListener(event -> photo.showCampus((String) campus.getSelectedItem()));

        GridBagConstraints column = new GridBagConstraints();
        column.gridy = 0;
        column.weighty = 1;
        column.fill = GridBagConstraints.HORIZONTAL;
        banner.add(content, column);
        column.gridx = 1;
        column.weightx = 1;
        column.fill = GridBagConstraints.BOTH;
        banner.add(photo, column);
        return banner;
    }

    private JPanel filters() {
        JPanel filter = MarketplaceStyle.panel(null, MarketplaceStyle.SURFACE, MarketplaceStyle.LINE, 14);
        filter.setLayout(new BoxLayout(filter, BoxLayout.Y_AXIS));

        JPanel header = MarketplaceStyle.clear(new BorderLayout(4, 0));
        header.add(MarketplaceStyle.label("Filters", 18, Font.BOLD, MarketplaceStyle.INK), BorderLayout.WEST);
        JButton clear = MarketplaceStyle.button("Clear all", NAVIGATION);
        clear.addActionListener(event -> clearFilters());
        header.add(clear, BorderLayout.EAST);
        addBlock(filter, header);
        addBlock(filter, field("Category", category));
        addBlock(filter, field("Condition", condition));
        addBlock(filter, field("Campus", campus));

        JPanel prices = MarketplaceStyle.clear(new GridLayout(1, 2, 8, 0));
        prices.add(field("Minimum price", minimumPrice));
        prices.add(field("Maximum price", maximumPrice));
        addBlock(filter, prices);

        for (JComboBox<String> selection : List.of(category, condition, campus)) {
            selection.addActionListener(event -> search());
        }
        minimumPrice.addActionListener(event -> search());
        maximumPrice.addActionListener(event -> search());
        return filter;
    }

    private JPanel listingResults() {
        JPanel contents = MarketplaceStyle.clear(new BorderLayout(0, 14));
        JPanel header = MarketplaceStyle.clear(new BorderLayout(10, 0));
        JPanel heading = MarketplaceStyle.clear(new BorderLayout(0, 3));
        heading.add(resultsTitle, BorderLayout.NORTH);
        heading.add(message, BorderLayout.SOUTH);
        header.add(heading, BorderLayout.CENTER);

        JPanel controls = MarketplaceStyle.clear(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        MarketplaceStyle.field(sort);
        sort.getAccessibleContext().setAccessibleName("Sort by");
        sort.addActionListener(event -> {
            if (!resetting && !searching) {
                renderCards();
            }
        });
        controls.add(sort);
        header.add(controls, BorderLayout.EAST);
        contents.add(header, BorderLayout.NORTH);

        JPanel cards = MarketplaceStyle.clear(new BorderLayout());
        cards.add(results, BorderLayout.NORTH);
        contents.add(cards, BorderLayout.CENTER);
        return contents;
    }

    public void connect(searchListingsController controller, searchListingsViewModel viewModel) {
        if (controller == null || viewModel == null) {
            throw new IllegalArgumentException("A search controller and view model are required.");
        }
        this.controller = controller;
        viewModel.addListener(event -> {
            if (searchListingsViewModel.RESULTS.equals(event.getPropertyName())) {
                searchListingsViewModel.SearchResults state =
                        (searchListingsViewModel.SearchResults) event.getNewValue();
                int revision = activeRevision;
                SwingUtilities.invokeLater(() -> {
                    if (revision == requestedRevision) {
                        displayedListings = state.getListings();
                        renderCards();
                        int count = displayedListings.size();
                        message.setText(count == 0 ? "No listings found." : count + (count == 1 ? " listing" : " listings"));
                    }
                });
            }
        });
        search();
    }

    private void renderCards() {
        List<SearchResult> listings = new ArrayList<>(displayedListings);
        Comparator<SearchResult> ordering;
        switch (sort.getSelectedIndex()) {
            case 1:
                ordering = Comparator.comparingDouble(SearchResult::getPrice);
                break;
            case 2:
                ordering = Comparator.comparingDouble(SearchResult::getPrice).reversed();
                break;
            default:
                ordering = Comparator.comparing(SearchResult::getTimePosted,
                        Comparator.nullsLast(Comparator.reverseOrder()));
                break;
        }
        listings.sort(ordering);
        results.removeAll();
        for (SearchResult listing : listings) {
            List<String> metadata = new ArrayList<>();
            for (String value : new String[]{listing.getCondition(), listing.getCampus()}) {
                if (value != null && !value.isBlank()) {
                    metadata.add(value);
                }
            }
            results.add(new ListingCard(listing.getName(), listing.getPrice(), String.join("  ·  ", metadata),
                    listing.getMainImage(), () -> showListing(listing)));
        }
        results.revalidate();
        results.repaint();
    }

    private void clearFilters() {
        resetting = true;
        for (JComboBox<String> control : List.of(category, condition, sort)) {
            control.setSelectedIndex(0);
        }
        for (JTextField field : List.of(keyword, minimumPrice, maximumPrice)) {
            field.setText("");
        }
        resetting = false;
        search();
    }

    private void search() {
        if (controller == null || resetting) {
            return;
        }
        ++requestedRevision;
        pendingSearch = null;
        try {
            Double min = parsePrice(minimumPrice.getText());
            Double max = parsePrice(maximumPrice.getText());
            String selectedCategory = selectedFilter(category, ANY_CATEGORY);
            String selectedCondition = selectedFilter(condition, ANY_CONDITION);
            String selectedCampus = selectedFilter(campus, ANY_CAMPUS);
            String searchTerm = keyword.getText().trim();
            resultsTitle.setText(searchTerm.isEmpty() ? "Browse listings" : "Search results");
            message.setText("Searching…");
            pendingSearch = () -> controller.execute(searchTerm, min, max,
                    selectedCategory, selectedCondition, selectedCampus);
            runPendingSearch();
        } catch (NumberFormatException exception) {
            message.setText("Enter a valid number for each price.");
        }
    }

    private void runPendingSearch() {
        if (searching || pendingSearch == null) {
            return;
        }
        searching = true;
        Runnable request = pendingSearch;
        pendingSearch = null;
        int revision = requestedRevision;
        activeRevision = revision;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                request.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    if (revision == requestedRevision) {
                        message.setText("Search was interrupted.");
                    }
                } catch (ExecutionException exception) {
                    if (revision == requestedRevision) {
                        Throwable cause = exception.getCause();
                        message.setText(cause instanceof IllegalArgumentException ? cause.getMessage()
                                : "Could not search listings: " + cause.getMessage());
                    }
                } finally {
                    searching = false;
                    runPendingSearch();
                }
            }
        }.execute();
    }

    private void showListing(SearchResult listing) {
        if (onSelectListing != null) {
            onSelectListing.accept(listing.getId());
            return;
        }
        String details = listing.getName()
                + "\n\n" + listing.getDescription()
                + "\n\nPrice: " + NumberFormat.getCurrencyInstance(Locale.CANADA).format(listing.getPrice())
                + "\nCategory: " + String.join(", ", listing.getCategories())
                + "\nCondition: " + valueOrNotProvided(listing.getCondition())
                + "\nCampus: " + valueOrNotProvided(listing.getCampus());
        JOptionPane.showMessageDialog(this, details, "Listing details", JOptionPane.INFORMATION_MESSAGE);
    }

    private static Double parsePrice(String value) {
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : Double.valueOf(trimmed);
    }

    private static String valueOrNotProvided(String value) {
        return value == null || value.isBlank() ? "Not provided" : value;
    }

    private static String selectedFilter(JComboBox<String> selection, String noFilter) {
        String value = (String) selection.getSelectedItem();
        return value == null || noFilter.equals(value) ? null : value;
    }

    private static JPanel field(String name, JComponent input) {
        MarketplaceStyle.field(input);
        JLabel label = MarketplaceStyle.label(name, 12, Font.BOLD, MarketplaceStyle.INK);
        label.setLabelFor(input);
        JPanel row = MarketplaceStyle.clear(new BorderLayout(0, 4));
        row.add(label, BorderLayout.NORTH);
        row.add(input, BorderLayout.CENTER);
        return row;
    }

    private static void addBlock(JPanel parent, JComponent child) {
        child.setAlignmentX(Component.LEFT_ALIGNMENT);
        Dimension preferred = child.getPreferredSize();
        child.setMaximumSize(new Dimension(Integer.MAX_VALUE, preferred.height));
        parent.add(child);
        parent.add(Box.createVerticalStrut(10));
    }
}
