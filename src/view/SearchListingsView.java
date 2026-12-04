package view;

import interface_adapter.searchListings.searchListingsController;
import interface_adapter.searchListings.searchListingsViewModel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Search and filter listings, displaying the results returned by the use case. */
public final class SearchListingsView extends JPanel {
    private final JTextField keyword = new JTextField();
    private final JComboBox<String> category = new JComboBox<>(new String[]{
            "Any category", "Books", "Electronics", "Furniture", "Clothing",
            "Bikes & gear", "Home & kitchen", "Other"});
    private final JComboBox<String> condition = new JComboBox<>(new String[]{
            "Any condition", "New", "Like new", "Good", "Fair", "Poor"});
    private final JComboBox<String> campus = new JComboBox<>(new String[]{
            "Any campus", "St. George", "Mississauga", "Scarborough"});
    private final JTextField minimumPrice = new JTextField();
    private final JTextField maximumPrice = new JTextField();
    private final JPanel results = new JPanel();
    private final JLabel message = new JLabel("Enter search terms or filters.");
    private final Consumer<Integer> onSelectListing;
    private searchListingsController controller;
    private int sortOrder;


    public SearchListingsView() {
        this(null);
    }

    public SearchListingsView(Consumer<Integer> onSelectListing) {
        super(new BorderLayout(8, 8));
        this.onSelectListing = onSelectListing;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        results.setLayout(new javax.swing.BoxLayout(results, javax.swing.BoxLayout.Y_AXIS));

        JPanel fields = new JPanel(new GridLayout(0, 2, 6, 4));
        addField(fields, "Keyword", keyword);
        addField(fields, "Category", category);
        addField(fields, "Condition", condition);
        addField(fields, "Campus", campus);
        addField(fields, "Minimum price", minimumPrice);
        addField(fields, "Maximum price", maximumPrice);

        JButton search = new JButton("Search");
        JButton newest = new JButton("Newest");
        JButton lowestPrice = new JButton("Price: low to high");
        JButton highestPrice = new JButton("Price: high to low");
        JPanel actions = new JPanel();
        actions.add(search);
        actions.add(newest);
        actions.add(lowestPrice);
        actions.add(highestPrice);
        fields.add(new JLabel("Sort results"));
        fields.add(actions);
        fields.add(new JLabel("Results"));
        fields.add(message);

        search.addActionListener(event -> search());
        keyword.addActionListener(event -> search());
        category.addActionListener(event -> search());
        condition.addActionListener(event -> search());
        campus.addActionListener(event -> search());
        newest.addActionListener(event -> {
            sortOrder = 0;
            search();
        });
        lowestPrice.addActionListener(event -> {
            sortOrder = 1;
            search();
        });
        highestPrice.addActionListener(event -> {
            sortOrder = 2;
            search();
        });

        add(fields, BorderLayout.NORTH);
        add(new JScrollPane(results), BorderLayout.CENTER);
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
                if (SwingUtilities.isEventDispatchThread()) {
                    showResults(state.getListings());
                }
                else {
                    SwingUtilities.invokeLater(() -> showResults(state.getListings()));
                }
            }
        });
        search();
    }

    private void showResults(List<searchListingsViewModel.SearchResult> searchResults) {
        ArrayList<searchListingsViewModel.SearchResult> listings = new ArrayList<>(searchResults);
        Comparator<searchListingsViewModel.SearchResult> ordering = sortOrder == 1
                ? Comparator.comparingDouble(searchListingsViewModel.SearchResult::getPrice)
                : sortOrder == 2
                ? Comparator.comparingDouble(searchListingsViewModel.SearchResult::getPrice).reversed()
                : Comparator.comparing(searchListingsViewModel.SearchResult::getTimePosted,
                Comparator.nullsLast(Comparator.reverseOrder()));
        listings.sort(ordering);

        results.removeAll();
        for (searchListingsViewModel.SearchResult listing : listings) {
            JButton result = new JButton(listing.getName() + "  —  "
                    + NumberFormat.getCurrencyInstance(Locale.CANADA).format(listing.getPrice()));
            result.setHorizontalAlignment(JButton.LEFT);
            result.addActionListener(event -> showListing(listing));
            results.add(result);
        }
        message.setText(listings.isEmpty() ? "No listings found." : listings.size() + " listing(s) found.");
        results.revalidate();
        results.repaint();
    }

    private void search() {
        if (controller == null) {
            return;
        }
        try {
            Double min = parsePrice(minimumPrice.getText());
            Double max = parsePrice(maximumPrice.getText());
            String searchTerm = keyword.getText();
            String selectedCategory = selectedFilter(category, "Any category");
            String selectedCondition = selectedFilter(condition, "Any condition");
            String selectedCampus = selectedFilter(campus, "Any campus");
            message.setText("Searching...");
            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() {
                    controller.execute(searchTerm, min, max,
                            selectedCategory, selectedCondition, selectedCampus);
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                    }
                    catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        message.setText("Search was interrupted.");
                    }
                    catch (ExecutionException exception) {
                        Throwable cause = exception.getCause();
                        message.setText("Could not search listings: " + cause.getMessage());
                    }
                }
            }.execute();
        }
        catch (NumberFormatException exception) {
            message.setText("Enter a valid number for each price.");
        }
        catch (IllegalArgumentException exception) {
            message.setText(exception.getMessage());
        }
    }

    private void showListing(searchListingsViewModel.SearchResult listing) {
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
        javax.swing.JOptionPane.showMessageDialog(this, details, "Listing details",
                javax.swing.JOptionPane.INFORMATION_MESSAGE);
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

    private static void addField(JPanel panel, String label, java.awt.Component input) {
        panel.add(new JLabel(label));
        panel.add(input);
    }
}
