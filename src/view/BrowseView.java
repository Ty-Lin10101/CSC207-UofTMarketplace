package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.font.TextAttribute;
import java.util.Collections;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import interface_adapter.search_listings.SearchListingsController;
import interface_adapter.search_listings.SearchListingsViewModel;
import interface_adapter.shared.ListingCardViewModel;
import view.components.Card;
import view.components.Dropdown;
import view.components.EmptyState;
import view.components.HeroArt;
import view.components.Icons;
import view.components.ResponsiveGrid;
import view.components.ScrollPage;
import view.components.Stack;
import view.components.StyledButton;
import view.components.TextInput;
import view.components.Theme;
import view.components.Ui;

/**
 * The home screen: search bar, filters and the grid of listings (User Story 4).
 *
 * @author Tony Lin
 */
public class BrowseView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int MAX_WIDTH = 1240;
    private static final int FILTER_WIDTH = 236;
    private static final String RESULTS = "results";
    private static final String EMPTY = "empty";
    private static final String[] CATEGORIES = {"", "Books", "Electronics", "Furniture", "Clothing",
        "Bikes & gear", "Home & kitchen", "Other"};
    private static final String[] CONDITIONS = {"", "New", "Like new", "Good", "Fair", "Poor"};
    private static final String[] CAMPUSES = {"", "St. George", "Mississauga", "Scarborough"};

    private final transient SearchListingsController controller;
    private final transient IntConsumer openListing;
    private final JTextField keywords = new JTextField();
    private final Dropdown<String> category = new Dropdown<>(CATEGORIES, "Any category");
    private final Dropdown<String> condition = new Dropdown<>(CONDITIONS, "Any condition");
    private final Dropdown<String> campus = new Dropdown<>(CAMPUSES, "Any campus");
    private final TextInput minPrice = new TextInput("Min");
    private final TextInput maxPrice = new TextInput("Max");
    private final Dropdown<String> sort = new Dropdown<>(SearchListingsController.SORT_OPTIONS, null);
    private final JLabel filterError = Ui.errorLabel();
    private final JLabel heading = Ui.heading("All listings", 24);
    private final JLabel count = Ui.muted(" ");
    private final ResponsiveGrid grid = new ResponsiveGrid(210, 4, 18);
    private final CardLayout resultsLayout = new CardLayout();
    private final JPanel resultsArea = new JPanel(resultsLayout);
    private boolean resetting;

    /**
     * Creates the screen.
     *
     * @param viewModel the search results
     * @param controller runs the search use case
     * @param openListing opens a listing's item page by ID
     */
    public BrowseView(SearchListingsViewModel viewModel, SearchListingsController controller,
                      IntConsumer openListing) {
        super(new BorderLayout());
        this.controller = controller;
        this.openListing = openListing;
        setBackground(Theme.PAPER);

        final StyledButton clear = new StyledButton("Clear filters", StyledButton.Variant.SECONDARY);
        clear.addActionListener(event -> clearFilters());
        final EmptyState empty = new EmptyState(Icons.Glyph.SEARCH, "No listings match",
                "Try different words, or clear the filters to see everything.", clear);
        resultsArea.setOpaque(false);
        resultsArea.add(grid, RESULTS);
        resultsArea.add(empty, EMPTY);

        final JPanel catalog = new JPanel(new BorderLayout(28, 0));
        catalog.setOpaque(false);
        catalog.add(buildFilters(), BorderLayout.WEST);
        catalog.add(buildResults(), BorderLayout.CENTER);

        final JLabel credit = Ui.label("UofT Marketplace  \u00b7  UI design and chat by Tony Lin",
                Theme.sans(Font.PLAIN, 12), Theme.SUBTLE);
        final Stack page = Stack.vertical().add(buildHero(), 0).add(catalog, 28).add(credit, 36);
        page.setBorder(BorderFactory.createEmptyBorder(26, 0, 48, 0));
        add(ScrollPage.of(page, MAX_WIDTH), BorderLayout.CENTER);

        viewModel.addPropertyChangeListener(event -> Ui.onEdt(() -> render(viewModel)));
    }

    /** Runs the search again with the current filters, for example after a new listing is posted. */
    public void refresh() {
        search();
    }

    private JComponent buildHero() {
        keywords.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        keywords.setOpaque(false);
        keywords.setFont(Theme.sans(Font.PLAIN, 15));
        keywords.setForeground(Theme.INK);
        keywords.addActionListener(event -> search());
        final JLabel searchIcon = new JLabel(Icons.of(Icons.Glyph.SEARCH, 19, Theme.MUTED));
        final StyledButton searchButton = new StyledButton("Search", StyledButton.Variant.PRIMARY);
        searchButton.addActionListener(event -> search());

        final Card searchBar = new Card(new BorderLayout(8, 0), 6);
        searchBar.setBorder(BorderFactory.createEmptyBorder(6, 14, 9, 6));
        searchBar.add(searchIcon, BorderLayout.WEST);
        searchBar.add(keywords, BorderLayout.CENTER);
        searchBar.add(searchButton, BorderLayout.EAST);
        searchBar.setPreferredSize(new Dimension(520, 58));
        searchBar.setMaximumSize(new Dimension(560, 58));

        final JLabel kicker = Ui.label("UOFT STUDENT MARKETPLACE", Theme.sans(Font.BOLD, 11.5f), Theme.BLUE);
        kicker.setFont(kicker.getFont().deriveFont(Collections.singletonMap(TextAttribute.TRACKING, 0.1)));
        kicker.setIcon(Icons.of(Icons.Glyph.SPARK, 14, Theme.BLUE));
        kicker.setIconTextGap(7);
        final JLabel headline = Ui.label("Find it on campus.", Theme.serif(46), Theme.NAVY);
        final JLabel subtitle = Ui.label("Textbooks, furniture, bikes and more from students across all three "
                + "campuses.", Theme.sans(Font.PLAIN, 15), new java.awt.Color(0x364B6D));

        final JPanel searchRow = new JPanel(new BorderLayout());
        searchRow.setOpaque(false);
        searchRow.add(searchBar, BorderLayout.WEST);
        final Stack text = Stack.vertical().add(kicker, 0).add(headline, 10).add(subtitle, 8).add(searchRow, 22);

        final Card hero = new Card(new BorderLayout(), 0);
        hero.setColors(Theme.HERO, Theme.HERO_LINE);
        hero.setBorder(BorderFactory.createEmptyBorder(34, 40, 34, 20));
        hero.add(text, BorderLayout.CENTER);
        hero.add(new HeroArt(), BorderLayout.EAST);
        return hero;
    }

    private JComponent buildFilters() {
        final StyledButton clear = new StyledButton("Clear", StyledButton.Variant.LINK);
        clear.setFont(Theme.sans(Font.BOLD, 12.5f));
        clear.addActionListener(event -> clearFilters());
        final JLabel title = Ui.heading("Filters", 16);
        final JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(title, BorderLayout.WEST);
        head.add(clear, BorderLayout.EAST);

        final JPanel priceRow = new JPanel(new GridLayout(1, 2, 8, 0));
        priceRow.setOpaque(false);
        priceRow.add(minPrice);
        priceRow.add(maxPrice);
        final StyledButton apply = new StyledButton("Apply price", StyledButton.Variant.SECONDARY);
        apply.addActionListener(event -> search());
        minPrice.addActionListener(event -> search());
        maxPrice.addActionListener(event -> search());

        category.addActionListener(event -> searchUnlessResetting());
        condition.addActionListener(event -> searchUnlessResetting());
        campus.addActionListener(event -> searchUnlessResetting());

        final Stack filters = Stack.vertical()
                .add(head, 0)
                .add(Ui.field("Category", category), 18)
                .add(Ui.field("Condition", condition), 14)
                .add(Ui.field("Campus", campus), 14)
                .add(Ui.field("Price (CAD)", priceRow), 14)
                .add(apply, 10)
                .add(filterError, 8);
        final Card card = new Card(new BorderLayout(), 18);
        card.add(filters, BorderLayout.NORTH);
        final JPanel column = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(FILTER_WIDTH, super.getPreferredSize().height);
            }
        };
        column.setOpaque(false);
        column.add(card, BorderLayout.NORTH);
        return column;
    }

    private JComponent buildResults() {
        sort.addActionListener(event -> searchUnlessResetting());
        sort.setPreferredSize(new Dimension(200, sort.getPreferredSize().height));
        final JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Stack.vertical().add(heading, 0).add(count, 2), BorderLayout.WEST);
        head.add(Stack.horizontal().addCentered(Ui.muted("Sort by"), 0).addCentered(sort, 10),
                BorderLayout.EAST);
        // Pinned to the top, so short results don't float beside the taller filters card.
        final JPanel column = new JPanel(new BorderLayout());
        column.setOpaque(false);
        column.add(Stack.vertical().add(head, 0).add(resultsArea, 16), BorderLayout.NORTH);
        return column;
    }

    private void search() {
        controller.execute(new SearchListingsController.SearchQuery()
                .keywords(keywords.getText())
                .priceRange(minPrice.getText(), maxPrice.getText())
                .filters(category.getSelectedText(), condition.getSelectedText(), campus.getSelectedText())
                .sortOrder(sort.getSelectedText()));
    }

    private void searchUnlessResetting() {
        if (!resetting) {
            search();
        }
    }

    private void clearFilters() {
        resetting = true;
        keywords.setText("");
        category.setSelectedIndex(0);
        condition.setSelectedIndex(0);
        campus.setSelectedIndex(0);
        minPrice.setText("");
        maxPrice.setText("");
        resetting = false;
        search();
    }

    private void render(SearchListingsViewModel viewModel) {
        final boolean failed = viewModel.getErrorMessage() != null;
        minPrice.setInvalid(failed);
        maxPrice.setInvalid(failed);
        if (failed) {
            filterError.setText("<html>" + viewModel.getErrorMessage() + "</html>");
            return;
        }
        filterError.setText(" ");
        heading.setText(viewModel.getHeading());
        count.setText(viewModel.getCountText());
        grid.removeAll();
        for (ListingCardViewModel cardData : viewModel.getCards()) {
            final ListingCard card = new ListingCard(openListing);
            card.show(cardData);
            grid.add(card);
        }
        if (viewModel.getCards().isEmpty()) {
            resultsLayout.show(resultsArea, EMPTY);
        }
        else {
            resultsLayout.show(resultsArea, RESULTS);
        }
        grid.revalidate();
        grid.repaint();
    }
}
