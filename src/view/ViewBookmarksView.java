package view;

import interface_adapter.view_bookmarks.ViewBookmarksController;
import interface_adapter.view_bookmarks.ViewBookmarksViewModel;
import use_case.view_bookmarks.BookmarkedListingData;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.function.IntConsumer;

import static view.MarketplaceStyle.ButtonKind.NAVIGATION;
import static view.MarketplaceStyle.ButtonKind.SECONDARY;

public class ViewBookmarksView extends JPanel {
    public ViewBookmarksView(ViewBookmarksController controller, ViewBookmarksViewModel model) {
        this(controller, model, null);
    }

    public ViewBookmarksView(ViewBookmarksController controller, ViewBookmarksViewModel model, IntConsumer openListing) {
        this(controller, model, openListing, null);
    }

    public ViewBookmarksView(ViewBookmarksController controller, ViewBookmarksViewModel model,
                             IntConsumer openListing, Runnable back) {
        super(new BorderLayout());
        setBackground(MarketplaceStyle.PAPER);
        JPanel page = MarketplaceStyle.page(new BorderLayout(0, 16));
        page.setBorder(BorderFactory.createEmptyBorder(23, 28, 24, 28));

        JPanel header = MarketplaceStyle.clear(new BorderLayout(10, 6));
        if (back != null) {
            JButton browse = MarketplaceStyle.button("Back to marketplace", NAVIGATION);
            browse.addActionListener(event -> back.run());
            JPanel navigation = MarketplaceStyle.clear(new FlowLayout(FlowLayout.LEFT, 0, 0));
            navigation.add(browse);
            header.add(navigation, BorderLayout.NORTH);
        }

        JPanel title = MarketplaceStyle.clear(new BorderLayout(0, 4));
        title.add(MarketplaceStyle.label("Saved listings", 34, Font.BOLD, MarketplaceStyle.NAVY), BorderLayout.NORTH);
        title.add(MarketplaceStyle.label("Your bookmarked items are all here.", 14, Font.PLAIN, MarketplaceStyle.MUTED),
                BorderLayout.SOUTH);
        header.add(title, BorderLayout.CENTER);

        JButton refresh = MarketplaceStyle.button("Refresh", SECONDARY);
        refresh.addActionListener(event -> controller.execute());
        JPanel tools = MarketplaceStyle.clear(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        tools.add(refresh);
        header.add(tools, BorderLayout.EAST);
        page.add(header, BorderLayout.NORTH);

        ListingCardGrid cards = new ListingCardGrid();
        JLabel message = MarketplaceStyle.label("", 14, Font.PLAIN, MarketplaceStyle.MUTED);
        JPanel body = MarketplaceStyle.clear(new BorderLayout(0, 12));
        body.add(message, BorderLayout.NORTH);
        JPanel cardArea = MarketplaceStyle.clear(new BorderLayout());
        cardArea.add(cards, BorderLayout.NORTH);
        body.add(cardArea, BorderLayout.CENTER);
        page.add(body, BorderLayout.CENTER);
        add(MarketplaceStyle.scroll(page), BorderLayout.CENTER);

        Runnable render = () -> {
            cards.removeAll();
            for (BookmarkedListingData item : model.getBookmarks()) {
                Runnable open = openListing == null ? null : () -> openListing.accept(item.getListingId());
                cards.add(new ListingCard(item.getName(), item.getPrice(), null, item.getMainImage(), open));
            }
            message.setText(model.getMessage());
            message.setVisible(!model.getMessage().isEmpty());
            cards.revalidate();
            cards.repaint();
        };
        model.addPropertyChangeListener(event -> {
            if (SwingUtilities.isEventDispatchThread()) {
                render.run();
            } else {
                SwingUtilities.invokeLater(render);
            }
        });
        render.run();
    }
}
