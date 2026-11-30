package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

import interface_adapter.shared.ListingCardViewModel;
import interface_adapter.view_bookmarks.ViewBookmarksViewModel;
import view.components.EmptyState;
import view.components.Icons;
import view.components.ResponsiveGrid;
import view.components.ScrollPage;
import view.components.Stack;
import view.components.StyledButton;
import view.components.Theme;
import view.components.Ui;

/**
 * Listings the user has saved (User Story 6).
 *
 * @author Tony Lin
 */
public class BookmarksView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int MAX_WIDTH = 1240;
    private static final String GRID = "grid";
    private static final String EMPTY = "empty";

    private final transient IntConsumer openListing;
    private final ResponsiveGrid grid = new ResponsiveGrid(220, 4, 18);
    private final JLabel count = Ui.muted(" ");
    private final EmptyState empty;
    private final CardLayout layout = new CardLayout();
    private final JPanel content = new JPanel(layout);

    /**
     * Creates the screen.
     *
     * @param viewModel the saved listings
     * @param openListing opens a listing by ID
     * @param browse goes to Browse
     */
    public BookmarksView(ViewBookmarksViewModel viewModel, IntConsumer openListing, Runnable browse) {
        super(new BorderLayout());
        this.openListing = openListing;
        setBackground(Theme.PAPER);

        final StyledButton browseButton = new StyledButton("Browse listings", StyledButton.Variant.PRIMARY);
        browseButton.addActionListener(event -> browse.run());
        empty = new EmptyState(Icons.Glyph.BOOKMARK, "Nothing saved yet",
                "Tap Save on any listing to keep it here.", browseButton);
        content.setOpaque(false);
        content.add(grid, GRID);
        content.add(empty, EMPTY);

        final Stack page = Stack.vertical()
                .add(Ui.pageHeading("Saved items"), 0)
                .add(count, 6)
                .add(content, 22);
        page.setBorder(BorderFactory.createEmptyBorder(30, 0, 48, 0));
        add(ScrollPage.of(page, MAX_WIDTH), BorderLayout.CENTER);

        viewModel.addPropertyChangeListener(event -> Ui.onEdt(() -> render(viewModel)));
    }

    private void render(ViewBookmarksViewModel viewModel) {
        grid.removeAll();
        for (ListingCardViewModel cardData : viewModel.getBookmarks()) {
            final ListingCard card = new ListingCard(openListing);
            card.show(cardData);
            grid.add(card);
        }
        final int saved = viewModel.getBookmarks().size();
        if (saved == 0) {
            count.setText(" ");
            empty.setText(viewModel.getMessage(), "Choose Save on any listing to keep it here.");
            layout.show(content, EMPTY);
        }
        else {
            if (saved == 1) {
                count.setText("1 listing saved");
            }
            else {
                count.setText(saved + " listings saved");
            }
            layout.show(content, GRID);
        }
        grid.revalidate();
        grid.repaint();
    }
}
