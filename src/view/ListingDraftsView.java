package view;

import interface_adapter.listing_drafts.ListingDraftViewModel;
import use_case.listing_drafts.ListingDraft;

import javax.swing.*;
import java.awt.BorderLayout;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class ListingDraftsView extends JPanel {
    private final ListingDraftViewModel model;
    private final JList<ListingDraft> list = new JList<>();
    private final JButton edit = new JButton("Edit Draft");
    private final JButton publish = new JButton("Publish Draft");
    private final JButton back = new JButton("Back to marketplace");
    private final JLabel message = new JLabel();
    private boolean publishing;

    public ListingDraftsView(ListingDraftViewModel model, Consumer<ListingDraft> editDraft,
                             Consumer<UUID> publishDraft, Runnable showHome) {
        super(new BorderLayout(8, 8));
        this.model = model;
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        add(new JLabel("My Drafts"), BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(list), BorderLayout.CENTER);
        JPanel buttons = new JPanel();
        buttons.add(back);
        buttons.add(edit);
        buttons.add(publish);
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(message, BorderLayout.NORTH);
        footer.add(buttons, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);

        list.addListSelectionListener(event -> updateButtons());
        back.addActionListener(event -> showHome.run());
        edit.addActionListener(event -> editDraft.accept(list.getSelectedValue()));
        publish.addActionListener(event -> publish(list.getSelectedValue().getId(), publishDraft));
        refresh(null);
    }

    private void refresh(UUID selectedId) {
        list.setListData(model.getDrafts().toArray(new ListingDraft[0]));
        if (!model.getDrafts().isEmpty()) {
            list.setSelectedIndex(0);
            for (ListingDraft draft : model.getDrafts()) {
                if (draft.getId().equals(selectedId)) {
                    list.setSelectedValue(draft, true);
                    break;
                }
            }
        }
        message.setText(model.getMessage());
        updateButtons();
    }

    private void updateButtons() {
        boolean canAct = !publishing && list.getSelectedValue() != null;
        edit.setEnabled(canAct);
        publish.setEnabled(canAct);
        list.setEnabled(!publishing);
        back.setEnabled(!publishing);
    }

    private void publish(UUID id, Consumer<UUID> publishDraft) {
        publishing = true;
        updateButtons();
        message.setText("Publishing...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                publishDraft.accept(id);
                return null;
            }

            @Override
            protected void done() {
                publishing = false;
                try {
                    get();
                    refresh(id);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    message.setText("Publishing was interrupted. Check your listings before retrying.");
                } catch (ExecutionException exception) {
                    message.setText("Couldn't confirm publication. Check your listings before retrying.");
                }
                updateButtons();
            }
        }.execute();
    }
}
