package view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.beans.PropertyChangeListener;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import static view.MarketplaceStyle.ButtonKind.GREEN;
import static view.MarketplaceStyle.ButtonKind.NAVIGATION;
import static view.MarketplaceStyle.ButtonKind.PLAIN;
import static view.MarketplaceStyle.ButtonKind.PRIMARY;
import static view.MarketplaceStyle.ButtonKind.SECONDARY;

/** Persistent navigation around the marketplace's independently supplied Swing pages. */
public final class MarketplaceShell extends JPanel {
    public enum Destination {
        BROWSE, SAVED, MESSAGES, SELL, DRAFTS, PROFILE, SIGN_IN, SIGN_UP, SIGN_OUT, DETAIL
    }

    static final String NAVIGATION_LOCKED = "marketplace.navigationLocked";
    private static final int HEADER_BUTTON_GAP = 12;
    private static final int HISTORY_LIMIT = 32;

    private final Consumer<Destination> navigate;
    private final List<JButton> navigationButtons = new ArrayList<>();
    private final PropertyChangeListener lockListener = event -> refreshNavigationLock();
    private final Deque<Page> history = new ArrayDeque<>();
    private Page currentPage;
    private String currentUsername;
    private final JPanel header = new JPanel(new GridBagLayout());
    private final JPanel body = new JPanel(new BorderLayout());

    public MarketplaceShell(Consumer<Destination> navigate) {
        super(new BorderLayout());
        this.navigate = Objects.requireNonNull(navigate);
        setPreferredSize(new Dimension(1200, 820));
        setBackground(MarketplaceStyle.PAPER);
        header.setBackground(MarketplaceStyle.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, MarketplaceStyle.LINE),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        body.setOpaque(false);
        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(footer(), BorderLayout.SOUTH);
    }

    public void showPage(Destination active, JComponent page, String username) {
        showPage(active, page, username, () -> { });
    }

    public void showPage(Destination active, JComponent page, String username, Runnable onReturn) {
        if (!Objects.equals(currentUsername, username)) {
            history.clear();
        } else if (currentPage != null && currentPage.content != page
                && currentPage.destination != Destination.SIGN_IN && currentPage.destination != Destination.SIGN_UP) {
            history.addLast(currentPage);
            if (history.size() > HISTORY_LIMIT) {
                history.removeFirst();
            }
        }
        currentUsername = username;
        display(new Page(active, page, onReturn));
    }

    public boolean goBack() {
        Page previous = history.pollLast();
        if (previous == null) {
            return false;
        }
        display(previous);
        previous.onReturn.run();
        return true;
    }

    private void display(Page nextPage) {
        Destination active = nextPage.destination;
        header.removeAll();
        navigationButtons.clear();

        GridBagConstraints position = new GridBagConstraints();
        position.gridy = 0;
        position.anchor = GridBagConstraints.LINE_START;
        position.insets = new Insets(0, 0, 0, 8);

        JButton brand = navigationButton("UofT Marketplace", PLAIN, Destination.BROWSE);
        brand.setFont(MarketplaceStyle.font(19, Font.BOLD));
        header.add(brand, position);

        JPanel navigation = MarketplaceStyle.clear(new FlowLayout(FlowLayout.LEFT, HEADER_BUTTON_GAP, 0));
        addTab(navigation, "Browse", Destination.BROWSE, active == Destination.DETAIL ? Destination.BROWSE : active);
        addTab(navigation, "Saved", Destination.SAVED, active);
        addTab(navigation, "Messages", Destination.MESSAGES, active);
        position.weightx = 1;
        header.add(navigation, position);

        JPanel account = MarketplaceStyle.clear(new FlowLayout(FlowLayout.RIGHT, HEADER_BUTTON_GAP, 0));
        JButton sell = navigationButton("Sell an item", PRIMARY, Destination.SELL);
        account.add(sell);
        if (currentUsername == null) {
            account.add(navigationButton("Sign in", SECONDARY, Destination.SIGN_IN));
            account.add(navigationButton("Sign up", GREEN, Destination.SIGN_UP));
        } else {
            addTab(account, "Drafts", Destination.DRAFTS, active);
            addTab(account, "My profile", Destination.PROFILE, active);
            account.add(navigationButton("Log out", NAVIGATION, Destination.SIGN_OUT));
        }
        position.weightx = 0;
        position.insets = new Insets(0, 0, 0, 0);
        header.add(account, position);

        if (currentPage != null) {
            currentPage.content.removePropertyChangeListener(NAVIGATION_LOCKED, lockListener);
        }
        currentPage = nextPage;
        nextPage.content.addPropertyChangeListener(NAVIGATION_LOCKED, lockListener);
        body.removeAll();
        body.add(nextPage.content, BorderLayout.CENTER);
        refreshNavigationLock();
        revalidate();
        repaint();
    }

    private void refreshNavigationLock() {
        boolean enabled = !Boolean.TRUE.equals(currentPage.content.getClientProperty(NAVIGATION_LOCKED));
        navigationButtons.forEach(button -> button.setEnabled(enabled));
    }

    private void addTab(JPanel navigation, String text, Destination destination, Destination active) {
        JButton button = navigationButton(text, NAVIGATION, destination);
        button.setSelected(destination == active);
        navigation.add(button);
    }

    private JButton navigationButton(String text, MarketplaceStyle.ButtonKind kind, Destination destination) {
        JButton button = MarketplaceStyle.button(text, kind);
        if (kind == NAVIGATION || kind == PLAIN) {
            button.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));
        }
        button.addActionListener(event -> navigate.accept(destination));
        navigationButtons.add(button);
        return button;
    }

    private static final class Page {
        private final Destination destination;
        private final JComponent content;
        private final Runnable onReturn;

        private Page(Destination destination, JComponent content, Runnable onReturn) {
            this.destination = destination;
            this.content = content;
            this.onReturn = onReturn;
        }
    }

    private static JPanel footer() {
        JPanel footer = MarketplaceStyle.clear(new BorderLayout());
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, MarketplaceStyle.LINE),
                BorderFactory.createEmptyBorder(9, 26, 10, 26)));
        JLabel name = MarketplaceStyle.label("UofT Marketplace", 12, Font.BOLD, MarketplaceStyle.MUTED);
        footer.add(name, BorderLayout.WEST);
        return footer;
    }
}
