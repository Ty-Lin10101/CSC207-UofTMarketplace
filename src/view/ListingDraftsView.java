package view;

import interface_adapter.listing_drafts.ListingDraftViewModel;
import use_case.listing_drafts.ListingDraft;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import static view.MarketplaceStyle.ButtonKind.NAVIGATION;
import static view.MarketplaceStyle.ButtonKind.PRIMARY;
import static view.MarketplaceStyle.ButtonKind.SECONDARY;

public final class ListingDraftsView extends JPanel {

    private final ListingDraftViewModel model;
    private final Consumer<ListingDraft> editDraft;
    private final Consumer<UUID> publishDraft;
    private final JPanel rows = new JPanel();
    private final List<JButton> draftButtons = new ArrayList<>();
    private final JButton back = MarketplaceStyle.button("Back", NAVIGATION);
    private final JLabel message = new JLabel();

    public ListingDraftsView(ListingDraftViewModel model, Consumer<ListingDraft> editDraft,
                             Consumer<UUID> publishDraft, Runnable goBack) {
        super(new BorderLayout(0, 16));
        this.model = model;
        this.editDraft = editDraft;
        this.publishDraft = publishDraft;
        setBackground(MarketplaceStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(20, 32, 24, 32));

        JPanel header = new JPanel(new BorderLayout(0, 16));
        header.setOpaque(false);
        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        navigation.setOpaque(false);
        back.addActionListener(event -> goBack.run());
        navigation.add(back);
        header.add(navigation, BorderLayout.NORTH);
        JLabel heading = MarketplaceStyle.label("My drafts", 34, Font.BOLD, MarketplaceStyle.NAVY);
        header.add(heading, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        rows.setBackground(MarketplaceStyle.PAPER);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        JScrollPane scroll = MarketplaceStyle.scroll(rows);
        add(scroll, BorderLayout.CENTER);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        message.setForeground(MarketplaceStyle.NAVY);
        message.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        rows.add(message);
    }

    public void load(Runnable loadDrafts) {
        runDraftTask(loadDrafts, "Loading drafts...", "Couldn’t open your drafts. Please try again.");
    }

    private void refresh() {
        rows.removeAll();
        draftButtons.clear();
        for (ListingDraft draft : model.getDrafts()) {
            rows.add(draftCard(draft));
            rows.add(Box.createVerticalStrut(8));
        }
        message.setText(model.getMessage());
        message.setVisible(!model.getMessage().isEmpty());
        rows.add(message, 0);
        rows.revalidate();
        rows.repaint();
    }

    private JPanel draftCard(ListingDraft draft) {
        JPanel card = MarketplaceStyle.panel(new BorderLayout(16, 0),
                MarketplaceStyle.SURFACE, MarketplaceStyle.LINE, 13);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel info = new JPanel(new GridLayout(0, 1, 0, 3));
        info.setOpaque(false);
        JLabel name = new JLabel();
        name.putClientProperty("html.disable", true);
        name.setText(draft.toString());
        name.setForeground(MarketplaceStyle.NAVY);
        name.setFont(MarketplaceStyle.font(19, Font.BOLD));
        info.add(name);
        String price = draft.getForm().getPrice();
        if (price != null && !price.isBlank()) {
            JLabel amount = new JLabel("$" + price);
            amount.setForeground(MarketplaceStyle.BLUE);
            info.add(amount);
        }
        card.add(info, BorderLayout.CENTER);
        JPanel actions = new JPanel(new GridBagLayout());
        actions.setOpaque(false);
        JButton edit = MarketplaceStyle.button("Edit Draft", SECONDARY);
        edit.addActionListener(event -> editDraft.accept(draft));
        JButton publish = MarketplaceStyle.button("Publish Draft", PRIMARY);
        publish.addActionListener(event -> publish(draft.getId()));
        actions.add(edit);
        actions.add(Box.createHorizontalStrut(6));
        actions.add(publish);
        draftButtons.add(edit);
        draftButtons.add(publish);
        card.add(actions, BorderLayout.EAST);
        return card;
    }

    private void enableActions(boolean enabled) {
        putClientProperty(MarketplaceShell.NAVIGATION_LOCKED, !enabled);
        back.setEnabled(enabled);
        for (JButton button : draftButtons) {
            button.setEnabled(enabled);
        }
    }

    private void publish(UUID id) {
        runDraftTask(() -> publishDraft.accept(id), "Publishing...",
                "Couldn’t confirm publication. Check your listings before retrying.");
    }

    private void runDraftTask(Runnable action, String pendingMessage, String failureMessage) {
        enableActions(false);
        message.setText(pendingMessage);
        message.setVisible(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                action.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    refresh();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    message.setText(failureMessage);
                } catch (ExecutionException exception) {
                    message.setText(failureMessage);
                } finally {
                    enableActions(true);
                }
            }
        }.execute();
    }
}
