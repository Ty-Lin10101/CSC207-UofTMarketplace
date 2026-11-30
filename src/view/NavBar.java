package view;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import interface_adapter.ViewNames;
import interface_adapter.session.SessionViewModel;
import view.components.Avatar;
import view.components.BrandMark;
import view.components.Icons;
import view.components.Stack;
import view.components.StyledButton;
import view.components.Theme;
import view.components.Ui;

/**
 * The white bar across the top of the signed-in app, with the main sections and Log out.
 *
 * @author Tony Lin
 */
public class NavBar extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int BAR_HEIGHT = 68;
    private static final int ICON = 17;

    private final Map<String, NavTab> tabs = new LinkedHashMap<>();
    private final Avatar avatar = new Avatar(32);
    private final JLabel name = Ui.label("", Theme.sans(Font.BOLD, 13.5f), Theme.INK);

    /**
     * Creates the bar.
     *
     * @param session who is signed in
     * @param actions what each tab and button does
     */
    public NavBar(SessionViewModel session, Actions actions) {
        super(new BorderLayout());
        setBackground(Theme.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(0, Theme.PAGE_GUTTER, 0, Theme.PAGE_GUTTER)));
        setPreferredSize(new Dimension(0, BAR_HEIGHT));

        final BrandMark brand = new BrandMark(false);
        brand.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        brand.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                actions.browse.run();
            }
        });

        addTab(ViewNames.BROWSE, "Browse", Icons.Glyph.GRID, actions.browse);
        addTab(ViewNames.CREATE_LISTING, "Sell", Icons.Glyph.PLUS, actions.sell);
        addTab(ViewNames.BOOKMARKS, "Saved", Icons.Glyph.BOOKMARK, actions.saved);
        addTab(ViewNames.MESSAGES, "Messages", Icons.Glyph.CHAT, actions.messages);
        addTab(ViewNames.PROFILE, "Profile", Icons.Glyph.USER, actions.profile);

        final JPanel tabRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabRow.setOpaque(false);
        for (NavTab tab : tabs.values()) {
            tabRow.add(tab);
        }

        final StyledButton logout = new StyledButton("Log out",
                Icons.of(Icons.Glyph.LOGOUT, 16, Theme.INK), StyledButton.Variant.SECONDARY);
        logout.setFont(Theme.sans(Font.BOLD, 13));
        logout.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 14));
        logout.addActionListener(event -> actions.logout.run());

        final Stack left = Stack.horizontal().addCentered(brand, 0).add(tabRow, 36);
        final Stack right = Stack.horizontal().addCentered(avatar, 0).addCentered(name, 10)
                .addCentered(logout, 18);
        add(left, BorderLayout.WEST);
        add(right, BorderLayout.EAST);

        session.addPropertyChangeListener(event -> Ui.onEdt(() -> {
            String displayName = session.getDisplayName();
            if (displayName == null) {
                displayName = "";
            }
            name.setText(displayName);
            avatar.setPerson(displayName, null);
        }));
    }

    /**
     * Underlines the tab for the screen being shown.
     *
     * @param viewName the screen's name
     */
    public void setActive(String viewName) {
        String tabName = viewName;
        if (ViewNames.CHAT.equals(viewName)) {
            tabName = ViewNames.MESSAGES;
        }
        for (Map.Entry<String, NavTab> entry : tabs.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(tabName));
        }
    }

    private void addTab(String viewName, String label, Icons.Glyph glyph, Runnable action) {
        final NavTab tab = new NavTab(label, glyph);
        tab.addActionListener(event -> action.run());
        tabs.put(viewName, tab);
    }

    /** What the bar's tabs and buttons do. */
    public static final class Actions {
        private final Runnable browse;
        private final Runnable sell;
        private final Runnable saved;
        private final Runnable messages;
        private final Runnable profile;
        private final Runnable logout;

        /**
         * Groups the actions.
         *
         * @param browse open Browse
         * @param sell open the Sell form
         * @param saved open saved listings
         * @param messages open the Messages inbox
         * @param profile open the user's profile
         * @param logout sign out
         */
        public Actions(Runnable browse, Runnable sell, Runnable saved, Runnable messages, Runnable profile,
                       Runnable logout) {
            this.browse = browse;
            this.sell = sell;
            this.saved = saved;
            this.messages = messages;
            this.profile = profile;
            this.logout = logout;
        }
    }

    /** A text tab that turns blue and underlined when its screen is showing. */
    private static final class NavTab extends JButton {
        private static final long serialVersionUID = 1L;
        private static final int UNDERLINE = 3;
        private static final int PAD = 14;

        private final Icons.Glyph glyph;
        private boolean active;

        NavTab(String text, Icons.Glyph glyph) {
            super(text);
            this.glyph = glyph;
            setFont(Theme.sans(Font.BOLD, 14));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setIconTextGap(7);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(0, PAD, 0, PAD));
            setPreferredSize(new Dimension(getPreferredSize().width + ICON + 7, BAR_HEIGHT - 1));
            updateColors();
            getModel().addChangeListener(event -> updateColors());
        }

        void setActive(boolean value) {
            this.active = value;
            updateColors();
            repaint();
        }

        private void updateColors() {
            if (active || getModel().isRollover()) {
                setForeground(Theme.BLUE);
                setIcon(Icons.of(glyph, ICON, Theme.BLUE));
            }
            else {
                setForeground(Theme.MUTED);
                setIcon(Icons.of(glyph, ICON, Theme.MUTED));
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (active) {
                final Graphics2D g = (Graphics2D) graphics.create();
                Theme.smooth(g);
                g.setColor(Theme.BLUE);
                g.fillRoundRect(PAD - 4, getHeight() - UNDERLINE, getWidth() - (PAD - 4) * 2, UNDERLINE + 2, 4, 4);
                g.dispose();
            }
        }
    }
}
