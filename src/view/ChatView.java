package view;

import interface_adapter.chat.ChatController;
import interface_adapter.chat.ChatViewModel;
import interface_adapter.add_review.AddReviewController;
import use_case.chat.ChatMessage;
import use_case.chat.Conversation;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.text.DefaultEditorKit;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.IntConsumer;

import static view.MarketplaceStyle.ButtonKind.PRIMARY;
import static view.MarketplaceStyle.ButtonKind.SECONDARY;

public final class ChatView extends JPanel {
    private final ChatController controller;
    private final ChatViewModel model;
    private final ConversationReviewPanel reviewPanel;
    private final DefaultListModel<Conversation> inboxEntries = new DefaultListModel<>();
    private final JList<Conversation> inbox = new JList<>(inboxEntries);
    private final ChatTranscript history = new ChatTranscript();
    private final JTextArea draft = new JTextArea(3, 24);
    private final JLabel heading = MarketplaceStyle.label("Select a conversation", 19, Font.BOLD, MarketplaceStyle.INK);
    private final JLabel status = MarketplaceStyle.label(" ", 13, Font.PLAIN, MarketplaceStyle.MUTED);
    private final JButton send = MarketplaceStyle.button("Send", PRIMARY);
    private final JButton refresh = MarketplaceStyle.button("Refresh", SECONDARY);
    private final JButton viewListing = MarketplaceStyle.button("View listing", SECONDARY);
    private final Timer updates = new Timer(3000, event -> poll());
    private Conversation active;
    private List<ChatMessage> displayed = List.of();
    private int pendingListing;
    private boolean busy;
    private boolean sending;
    private boolean updatingInbox;

    public ChatView(ChatController controller, ChatViewModel model, AddReviewController addReview,
                    IntConsumer openListing) {
        super(new BorderLayout(0, 8));
        this.controller = controller;
        this.model = model;
        this.reviewPanel = new ConversationReviewPanel(addReview);
        setBackground(MarketplaceStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        add(MarketplaceStyle.label("Messages", 34, Font.BOLD, MarketplaceStyle.NAVY), BorderLayout.NORTH);

        inbox.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        renderer.putClientProperty("html.disable", true);
        inbox.setBackground(MarketplaceStyle.SURFACE);
        inbox.setSelectionBackground(MarketplaceStyle.TINT);
        inbox.setSelectionForeground(MarketplaceStyle.INK);
        inbox.setFixedCellHeight(44);
        inbox.getAccessibleContext().setAccessibleName("Conversations");
        inbox.setCellRenderer((list, row, index, selected, focused) -> {
            JLabel cell = (JLabel) renderer.getListCellRendererComponent(list,
                    row.getParticipant() + "  ·  " + row.getListingTitle(), index, selected, focused);
            cell.setFont(MarketplaceStyle.font(13, selected ? Font.BOLD : Font.PLAIN));
            cell.setHorizontalAlignment(SwingConstants.LEFT);
            cell.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            return cell;
        });
        inbox.addListSelectionListener(event -> {
            if (!updatingInbox && !busy && !event.getValueIsAdjusting() && inbox.getSelectedValue() != null) {
                pendingListing = 0;
                selectConversation(inbox.getSelectedValue());
                refreshMessages();
            }
        });

        JPanel inboxPanel = MarketplaceStyle.panel(new BorderLayout(0, 10),
                MarketplaceStyle.SURFACE, MarketplaceStyle.LINE, 12);
        inboxPanel.setPreferredSize(new Dimension(252, 300));
        inboxPanel.add(MarketplaceStyle.label("Inbox", 17, Font.BOLD, MarketplaceStyle.INK), BorderLayout.NORTH);
        inboxPanel.add(MarketplaceStyle.scroll(inbox), BorderLayout.CENTER);
        inboxPanel.add(refresh, BorderLayout.SOUTH);

        JPanel threadHeader = MarketplaceStyle.clear(new BorderLayout(12, 0));
        threadHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, MarketplaceStyle.LINE),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        threadHeader.add(heading, BorderLayout.CENTER);
        threadHeader.add(viewListing, BorderLayout.EAST);
        viewListing.addActionListener(event -> openListing.accept(active.getListingId()));

        MarketplaceStyle.field(draft);
        draft.setLineWrap(true);
        draft.setWrapStyleWord(true);
        draft.getAccessibleContext().setAccessibleName("Message text");
        draft.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "sendMessage");
        draft.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK),
                DefaultEditorKit.insertBreakAction);
        draft.getActionMap().put("sendMessage", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                send.doClick(0);
            }
        });
        send.setToolTipText("Enter to send, Shift+Enter for a new line");
        JPanel compose = MarketplaceStyle.clear(new BorderLayout(8, 0));
        compose.setBorder(BorderFactory.createEmptyBorder(9, 12, 10, 12));
        compose.add(MarketplaceStyle.scroll(draft), BorderLayout.CENTER);
        compose.add(send, BorderLayout.EAST);

        JPanel threadFooter = MarketplaceStyle.clear(new BorderLayout());
        threadFooter.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, MarketplaceStyle.LINE));
        threadFooter.add(reviewPanel, BorderLayout.NORTH);
        threadFooter.add(compose, BorderLayout.CENTER);

        JPanel thread = MarketplaceStyle.panel(new BorderLayout(), MarketplaceStyle.SURFACE, MarketplaceStyle.LINE, 1);
        thread.add(threadHeader, BorderLayout.NORTH);
        thread.add(history, BorderLayout.CENTER);
        thread.add(threadFooter, BorderLayout.SOUTH);
        JPanel columns = MarketplaceStyle.clear(new BorderLayout(14, 0));
        columns.add(inboxPanel, BorderLayout.WEST);
        columns.add(thread, BorderLayout.CENTER);
        add(columns, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        refresh.addActionListener(event -> refreshInbox());
        send.addActionListener(event -> sendMessage());
        updateControls();
    }

    public void open(int listingId) {
        pendingListing = listingId;
        refreshInbox();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        updates.start();
    }

    @Override
    public void removeNotify() {
        updates.stop();
        super.removeNotify();
    }

    private void poll() {
        if (active != null) {
            refreshMessages();
            reviewPanel.refresh();
        } else if (pendingListing == 0) {
            refreshInbox();
        }
    }

    private void refreshInbox() {
        if (pendingListing > 0) {
            int listingId = pendingListing;
            runTask(() -> controller.openListing(listingId), () -> {
                pendingListing = 0;
                selectConversation(model.getConversation());
                refreshInbox();
            });
            return;
        }
        runTask(controller::loadInbox, () -> {
            renderInbox();
            if (active != null) {
                refreshMessages();
            }
        });
    }

    private void refreshMessages() {
        long id = active.getId();
        runTask(() -> controller.loadMessages(id), () -> showHistory(model.getMessages(), false));
    }

    private void sendMessage() {
        long conversationId = active.getId();
        String text = draft.getText();
        sending = true;
        runTask(() -> controller.send(conversationId, text), () -> {
            draft.setText("");
            List<ChatMessage> updated = new ArrayList<>(displayed);
            updated.add(model.getSentMessage());
            showHistory(updated, true);
            reviewPanel.refresh();
        });
    }

    private void selectConversation(Conversation conversation) {
        if (active == null || active.getId() != conversation.getId()) {
            active = conversation;
            reviewPanel.selectConversation(active.getId(), active.getParticipant());
            heading.setText(active.getListingTitle() + " — " + active.getParticipant());
            draft.setText("");
            showHistory(List.of(), true);
        }
    }

    private void renderInbox() {
        updatingInbox = true;
        inboxEntries.clear();
        int selection = -1;
        for (Conversation conversation : model.getInbox()) {
            if (active != null && conversation.getId() == active.getId()) {
                selection = inboxEntries.size();
            }
            inboxEntries.addElement(conversation);
        }
        if (active != null && selection < 0) {
            active = null;
            reviewPanel.selectConversation(0, "");
            draft.setText("");
            heading.setText("Select a conversation");
            showHistory(List.of(), true);
        }
        inbox.setSelectedIndex(selection);
        updatingInbox = false;
        if (inboxEntries.isEmpty()) {
            status.setText("No conversations yet.");
        }
    }

    private void showHistory(List<ChatMessage> messages, boolean followLatest) {
        if (followLatest || !sameMessages(messages)) {
            history.showMessages(messages, active == null ? null : active.getParticipant(), followLatest);
        }
        displayed = messages;
    }

    private boolean sameMessages(List<ChatMessage> messages) {
        if (messages.size() != displayed.size()) {
            return false;
        }
        for (int index = 0; index < messages.size(); index++) {
            ChatMessage next = messages.get(index);
            ChatMessage previous = displayed.get(index);
            if (next.isSentByMe() != previous.isSentByMe()
                    || !Objects.equals(next.getSentAt(), previous.getSentAt())
                    || !Objects.equals(next.getBody(), previous.getBody())) {
                return false;
            }
        }
        return true;
    }

    private void runTask(Runnable operation, Runnable onSuccess) {
        if (busy) {
            return;
        }
        busy = true;
        model.clearError();
        updateControls();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                operation.run();
                return null;
            }

            @Override
            protected void done() {
                busy = false;
                sending = false;
                // Finish updating the chat even when it is waiting in navigation history.
                try {
                    get();
                    if (model.getError() == null) {
                        status.setText(" ");
                        onSuccess.run();
                    } else {
                        status.setText(model.getError());
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("The chat request was interrupted.");
                } catch (ExecutionException exception) {
                    status.setText("Couldn't finish the chat request.");
                }
                updateControls();
            }
        }.execute();
    }

    private void updateControls() {
        inbox.setEnabled(!busy);
        refresh.setEnabled(!busy);
        send.setEnabled(active != null && !busy);
        draft.setEditable(active != null && !sending);
        boolean hasListing = active != null && active.getListingId() > 0;
        viewListing.setVisible(hasListing);
        viewListing.setEnabled(hasListing && !sending);
    }
}
