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

public final class ListingDraftsView extends JPanel {
    private static final Color PAPER = new Color(0xF8F7F3);
    private static final Color NAVY = new Color(0x10264A);
    private static final Color BLUE = new Color(0x224B96);
    private static final Color LINE = new Color(0xE3E4E8);

    private final ListingDraftViewModel model;
    private final Consumer<ListingDraft> editDraft;
    private final Consumer<UUID> publishDraft;
    private final JPanel rows = new JPanel();
    private final List<JButton> draftButtons = new ArrayList<>();
    private final JButton back = new JButton("Back to marketplace");
    private final JLabel message = new JLabel();

    public ListingDraftsView(ListingDraftViewModel model, Consumer<ListingDraft> editDraft,
                             Consumer<UUID> publishDraft, Runnable showHome) {
        super(new BorderLayout(0, 16));
        this.model = model;
        this.editDraft = editDraft;
        this.publishDraft = publishDraft;
        setBackground(PAPER);
        setBorder(BorderFactory.createEmptyBorder(20, 32, 24, 32));

        JPanel header = new JPanel(new BorderLayout(0, 16));
        header.setOpaque(false);
        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        navigation.setOpaque(false);
        back.addActionListener(event -> showHome.run());
        navigation.add(back);
        header.add(navigation, BorderLayout.NORTH);
        JLabel heading = new JLabel("My drafts");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 30f));
        heading.setForeground(NAVY);
        header.add(heading, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        rows.setBackground(PAPER);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(rows, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        message.setForeground(NAVY);
        message.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        refresh();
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
        JPanel card = new JPanel(new BorderLayout(16, 0));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(12, 20, 12, 16)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel info = new JPanel(new GridLayout(0, 1, 0, 3));
        info.setOpaque(false);
        JLabel name = new JLabel();
        name.putClientProperty("html.disable", true);
        name.setText(draft.toString());
        name.setForeground(NAVY);
        name.setFont(name.getFont().deriveFont(Font.BOLD, 19f));
        info.add(name);
        String price = draft.getForm().getPrice();
        if (price != null && !price.isBlank()) {
            JLabel amount = new JLabel("$" + price);
            amount.setForeground(BLUE);
            info.add(amount);
        }
        card.add(info, BorderLayout.CENTER);
        JPanel actions = new JPanel(new GridBagLayout());
        actions.setOpaque(false);
        JButton edit = new JButton("Edit Draft");
        edit.addActionListener(event -> editDraft.accept(draft));
        JButton publish = new JButton("Publish Draft");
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
        back.setEnabled(enabled);
        for (JButton button : draftButtons) {
            button.setEnabled(enabled);
        }
    }

    private void publish(UUID id) {
        enableActions(false);
        message.setText("Publishing...");
        message.setVisible(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                publishDraft.accept(id);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    refresh();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    message.setText("Publishing was interrupted. Check your listings before retrying.");
                } catch (ExecutionException exception) {
                    message.setText("Couldn't confirm publication. Check your listings before retrying.");
                }
                enableActions(true);
            }
        }.execute();
    }
}
