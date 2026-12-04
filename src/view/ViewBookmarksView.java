package view;

import interface_adapter.view_bookmarks.ViewBookmarksController;
import interface_adapter.view_bookmarks.ViewBookmarksViewModel;
import use_case.view_bookmarks.BookmarkedListingData;

import javax.swing.*;
import java.awt.*;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.IntConsumer;

public class ViewBookmarksView extends JPanel {
    private static final Color PAPER = new Color(0xF8F7F3);
    private static final Color NAVY = new Color(0x10264A);
    private static final Color BLUE = new Color(0x224B96);
    private static final Color LINE = new Color(0xE3E4E8);
    private static final Color MUTED = new Color(0x52617A);

    public ViewBookmarksView(ViewBookmarksController controller, ViewBookmarksViewModel model) {
        this(controller, model, null);
    }

    public ViewBookmarksView(ViewBookmarksController controller, ViewBookmarksViewModel model, IntConsumer openListing) {
        this(controller, model, openListing, null);
    }

    public ViewBookmarksView(ViewBookmarksController controller, ViewBookmarksViewModel model,
                             IntConsumer openListing, Runnable back) {
        super(new BorderLayout(0, 16));
        setBackground(PAPER);
        setBorder(BorderFactory.createEmptyBorder(20, 32, 24, 32));

        JPanel header = new JPanel(new BorderLayout(12, 16));
        header.setOpaque(false);
        if (back != null) {
            JButton browse = new JButton("Back to marketplace");
            browse.addActionListener(event -> back.run());
            JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            navigation.setOpaque(false);
            navigation.add(browse);
            header.add(navigation, BorderLayout.NORTH);
        }
        JLabel title = new JLabel("My bookmarks");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 30f));
        title.setForeground(NAVY);
        header.add(title, BorderLayout.CENTER);
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(event -> controller.execute());
        header.add(refresh, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel rows = new JPanel();
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.setBackground(PAPER);
        JScrollPane scroll = new JScrollPane(rows, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        Runnable render = () -> {
            rows.removeAll();
            for (BookmarkedListingData item : model.getBookmarks()) {
                rows.add(listingCard(item, openListing));
                rows.add(Box.createVerticalStrut(8));
            }
            if (!model.getMessage().isEmpty()) {
                JLabel message = new JLabel(model.getMessage(), SwingConstants.CENTER);
                message.setOpaque(true);
                message.setBackground(Color.WHITE);
                message.setForeground(MUTED);
                message.setBorder(BorderFactory.createLineBorder(LINE));
                message.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
                message.setAlignmentX(Component.LEFT_ALIGNMENT);
                rows.add(message);
            }
            rows.revalidate();
            rows.repaint();
        };
        model.addPropertyChangeListener(event -> render.run());
        render.run();
    }

    private static JPanel listingCard(BookmarkedListingData item, IntConsumer openListing) {
        JPanel card = new JPanel(new BorderLayout(16, 0));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(12, 20, 12, 16)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel info = new JPanel(new GridLayout(2, 1, 0, 3));
        info.setOpaque(false);
        JLabel price = new JLabel(NumberFormat.getCurrencyInstance(Locale.CANADA).format(item.getPrice()));
        price.setFont(price.getFont().deriveFont(Font.BOLD, 19f));
        price.setForeground(BLUE);
        JLabel name = new JLabel();
        name.putClientProperty("html.disable", true);
        name.setText(item.getName());
        name.setToolTipText(item.getName());
        name.setFont(name.getFont().deriveFont(Font.PLAIN, 16f));
        name.setForeground(NAVY);
        info.add(price);
        info.add(name);
        card.add(info, BorderLayout.CENTER);
        if (openListing != null) {
            JButton open = new JButton("View listing");
            open.getAccessibleContext().setAccessibleName("View listing: " + item.getName());
            open.addActionListener(event -> openListing.accept(item.getListingId()));
            JPanel action = new JPanel(new GridBagLayout());
            action.setOpaque(false);
            action.add(open);
            card.add(action, BorderLayout.EAST);
        }
        return card;
    }
}