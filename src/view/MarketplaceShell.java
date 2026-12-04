package view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static view.MarketplaceStyle.ButtonKind.NAVIGATION;
import static view.MarketplaceStyle.ButtonKind.PRIMARY;
import static view.MarketplaceStyle.ButtonKind.SECONDARY;

/** Persistent navigation around the marketplace's independently supplied Swing pages. */
public final class MarketplaceShell extends JPanel {
    public enum Destination {
        BROWSE, SAVED, MESSAGES, SELL, DRAFTS, PROFILE, SIGN_IN, SIGN_UP, SIGN_OUT, DETAIL, QUICK_CHAT
    }

    static final String NAVIGATION_LOCKED = "marketplace.navigationLocked";

    private final Consumer<Destination> navigate;
    private final List<JButton> navigationButtons = new ArrayList<>();
    private final PropertyChangeListener lockListener = event -> refreshNavigationLock();
    private JComponent currentPage;
    private JDialog quickChat;
    private final JPanel header = new JPanel(new BorderLayout(8, 0));
    private final JPanel body = new JPanel(new BorderLayout());
    private final JButton quickChatButton;

    public MarketplaceShell(Consumer<Destination> navigate) {
        super(new BorderLayout());
        this.navigate = Objects.requireNonNull(navigate);
        setPreferredSize(new Dimension(1200, 820));
        setBackground(MarketplaceStyle.PAPER);
        header.setBackground(MarketplaceStyle.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, MarketplaceStyle.LINE),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        quickChatButton = navigationButton("Quick chat", PRIMARY, Destination.QUICK_CHAT);
        body.setOpaque(false);
        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(footer(), BorderLayout.SOUTH);
    }

    public void showPage(Destination active, JComponent page, String username) {
        header.removeAll();
        navigationButtons.clear();
        navigationButtons.add(quickChatButton);
        quickChatButton.setVisible(active != Destination.MESSAGES);

        JButton brand = navigationButton("UofT Marketplace", NAVIGATION, Destination.BROWSE);
        brand.setFont(MarketplaceStyle.font(19, Font.BOLD));
        header.add(brand, BorderLayout.WEST);

        JPanel navigation = MarketplaceStyle.clear(new FlowLayout(FlowLayout.LEFT, 2, 0));
        addTab(navigation, "Browse", Destination.BROWSE, active == Destination.DETAIL ? Destination.BROWSE : active);
        addTab(navigation, "Saved", Destination.SAVED, active);
        addTab(navigation, "Messages", Destination.MESSAGES, active);
        header.add(navigation, BorderLayout.CENTER);

        JPanel account = MarketplaceStyle.clear(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        JButton sell = navigationButton("Sell an item", PRIMARY, Destination.SELL);
        account.add(sell);
        if (username == null) {
            account.add(navigationButton("Sign in", SECONDARY, Destination.SIGN_IN));
            account.add(navigationButton("Sign up", NAVIGATION, Destination.SIGN_UP));
        } else {
            addTab(account, "Drafts", Destination.DRAFTS, active);
            addTab(account, "My profile", Destination.PROFILE, active);
            account.add(navigationButton("Log out", NAVIGATION, Destination.SIGN_OUT));
        }
        header.add(account, BorderLayout.EAST);

        if (currentPage != null) {
            currentPage.removePropertyChangeListener(NAVIGATION_LOCKED, lockListener);
        }
        currentPage = page;
        page.addPropertyChangeListener(NAVIGATION_LOCKED, lockListener);
        body.removeAll();
        body.add(page, BorderLayout.CENTER);
        refreshNavigationLock();
        revalidate();
        repaint();
    }

    public void showQuickChat(Supplier<JComponent> createContent) {
        if (quickChat != null && quickChat.isDisplayable()) {
            quickChat.toFront();
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        quickChat = new JDialog(owner, "Marketplace messages", Dialog.ModalityType.MODELESS);
        quickChat.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        quickChat.setContentPane(createContent.get());
        quickChat.setMinimumSize(new Dimension(640, 400));
        quickChat.setSize(720, 486);
        if (owner == null) {
            quickChat.setLocationRelativeTo(this);
        } else {
            quickChat.setLocation(owner.getX() + Math.max(0, owner.getWidth() - quickChat.getWidth() - 22),
                    owner.getY() + Math.max(0, owner.getHeight() - quickChat.getHeight() - 42));
        }
        quickChat.setVisible(true);
    }

    public void closeQuickChat() {
        if (quickChat != null) {
            quickChat.dispose();
            quickChat = null;
        }
    }

    private void refreshNavigationLock() {
        boolean enabled = !Boolean.TRUE.equals(currentPage.getClientProperty(NAVIGATION_LOCKED));
        navigationButtons.forEach(button -> button.setEnabled(enabled));
    }

    private void addTab(JPanel navigation, String text, Destination destination, Destination active) {
        JButton button = navigationButton(text, NAVIGATION, destination);
        button.setSelected(destination == active);
        navigation.add(button);
    }

    private JButton navigationButton(String text, MarketplaceStyle.ButtonKind kind, Destination destination) {
        JButton button = MarketplaceStyle.button(text, kind);
        if (kind == NAVIGATION) {
            button.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));
        }
        button.addActionListener(event -> navigate.accept(destination));
        navigationButtons.add(button);
        return button;
    }

    private JPanel footer() {
        JPanel footer = MarketplaceStyle.clear(new BorderLayout());
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, MarketplaceStyle.LINE),
                BorderFactory.createEmptyBorder(9, 26, 10, 26)));
        JLabel name = MarketplaceStyle.label("UofT Marketplace", 12, Font.BOLD, MarketplaceStyle.MUTED);
        footer.add(name, BorderLayout.WEST);
        footer.add(quickChatButton, BorderLayout.EAST);
        return footer;
    }
}
