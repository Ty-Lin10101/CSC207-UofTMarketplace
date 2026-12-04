package view;

import interface_adapter.ViewListingDetails.ViewListingDetailsViewModel;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.MarketplaceShell.Destination.BROWSE;
import static view.MarketplaceShell.Destination.DETAIL;
import static view.MarketplaceShell.Destination.MESSAGES;
import static view.MarketplaceShell.Destination.SAVED;
import static view.MarketplaceShell.Destination.SELL;
import static view.MarketplaceShell.Destination.SIGN_IN;
import static view.MarketplaceShell.Destination.SIGN_UP;

final class MarketplaceShellTest {
    @Test
    void exposesNavigationOnEveryPageAndReplacesTheOldPage() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            List<MarketplaceShell.Destination> chosen = new ArrayList<>();
            MarketplaceShell shell = new MarketplaceShell(chosen::add);
            JPanel browse = new JPanel();
            shell.showPage(BROWSE, browse, null);
            assertTrue(button(shell, "Browse").isSelected());
            button(shell, "Saved").doClick(0);
            button(shell, "Messages").doClick(0);
            button(shell, "Sign in").doClick(0);
            button(shell, "Sign up").doClick(0);
            JButton brand = button(shell, "UofT Marketplace");
            assertFalse(brand.isRolloverEnabled());
            brand.doClick(0);
            assertEquals(List.of(SAVED, MESSAGES, SIGN_IN, SIGN_UP, BROWSE), chosen);

            JPanel saved = new JPanel();
            Container body = browse.getParent();
            shell.showPage(SAVED, saved, "seller");
            assertNull(browse.getParent());
            assertSame(body, saved.getParent());
            assertTrue(button(shell, "Saved").isSelected());
            assertTrue(button(shell, "My profile").isEnabled());
        });
    }

    @Test
    void onlyTheActiveFormCanLockNavigationDuringPublication() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MarketplaceShell shell = new MarketplaceShell(ignored -> { });
            JPanel form = new JPanel();
            shell.showPage(SELL, form, "seller");

            form.putClientProperty(MarketplaceShell.NAVIGATION_LOCKED, true);
            assertFalse(button(shell, "Log out").isEnabled());
            assertFalse(button(shell, "Messages").isEnabled());
            form.putClientProperty(MarketplaceShell.NAVIGATION_LOCKED, false);
            assertTrue(button(shell, "Log out").isEnabled());

            shell.showPage(BROWSE, new JPanel(), "seller");
            form.putClientProperty(MarketplaceShell.NAVIGATION_LOCKED, true);
            assertTrue(button(shell, "Log out").isEnabled());
        });
    }

    @Test
    void showsAllSignedInNavigationAtTheMinimumWindowWidth() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MarketplaceShell shell = new MarketplaceShell(ignored -> { });
            shell.showPage(BROWSE, new JPanel(), "seller");
            shell.setSize(804, 620);
            layout(shell);
            int centerY = centerY(shell, button(shell, "UofT Marketplace"));
            for (String text : List.of("Browse", "Saved", "Messages", "Sell an item", "Drafts", "My profile", "Log out")) {
                JButton control = button(shell, text);
                Container row = control.getParent();
                assertTrue(control.getWidth() > 0 && control.getX() + control.getWidth() <= row.getWidth(), text);
                assertTrue(control.getHeight() > 0 && control.getY() + control.getHeight() <= row.getHeight(), text);
                assertTrue(Math.abs(centerY(shell, control) - centerY) <= 1, text + " should be vertically centered");
            }
        });
    }

    @Test
    void backRestoresPriorPagesInOrderWithTheirState() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MarketplaceShell shell = new MarketplaceShell(ignored -> { });
            JPanel messages = new JPanel();
            JTextField draft = new JTextField("I can pick it up tomorrow");
            messages.add(draft);
            List<String> restored = new ArrayList<>();
            shell.showPage(MESSAGES, messages, "buyer", () -> restored.add("messages"));
            Container body = messages.getParent();
            ViewListingDetailsView listing = new ViewListingDetailsView(
                    new ViewListingDetailsViewModel(), null, shell::goBack,
                    () -> shell.showPage(DETAIL, new JPanel(), "buyer"));
            shell.showPage(DETAIL, listing, "buyer");

            button(shell, "View profile").doClick(0);
            assertNull(listing.getParent());
            assertTrue(shell.goBack());
            assertSame(body, listing.getParent());
            button(shell, "Back").doClick(0);
            assertSame(body, messages.getParent());
            assertEquals("I can pick it up tomorrow", draft.getText());
            assertEquals(List.of("messages"), restored);
            assertTrue(button(shell, "Messages").isSelected());
            assertFalse(shell.goBack());
        });
    }

    @Test
    void accountChangesClearHistoryAndLoginScreensAreSkipped() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MarketplaceShell shell = new MarketplaceShell(ignored -> { });
            JPanel browse = new JPanel();
            shell.showPage(BROWSE, browse, null);
            Container body = browse.getParent();
            shell.showPage(SIGN_IN, new JPanel(), null);
            shell.showPage(DETAIL, new JPanel(), null);
            assertTrue(shell.goBack());
            assertSame(body, browse.getParent());

            JPanel messages = new JPanel();
            shell.showPage(MESSAGES, messages, "buyer");
            shell.showPage(DETAIL, new JPanel(), "buyer");
            shell.showPage(BROWSE, new JPanel(), null);
            assertFalse(shell.goBack());
            assertNull(messages.getParent());
        });
    }

    private static int centerY(MarketplaceShell shell, JButton button) {
        return SwingUtilities.convertPoint(button, 0, button.getHeight() / 2, shell).y;
    }

    private static void layout(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container) {
                layout((Container) child);
            }
        }
    }

    private static JButton button(Container root, String text) {
        JButton found = findButton(root, text);
        if (found == null) {
            throw new AssertionError("Missing button: " + text);
        }
        return found;
    }

    private static JButton findButton(Container root, String text) {
        for (Component child : root.getComponents()) {
            if (child instanceof JButton && text.equals(((JButton) child).getText())) {
                return (JButton) child;
            }
            if (child instanceof Container) {
                JButton nested = findButton((Container) child, text);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }
}
