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
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.text.DefaultEditorKit;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

public final class ChatView extends JPanel {
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
            .withZone(ZoneId.systemDefault());

    private final ChatController controller;
    private final ChatViewModel model;
    private final ConversationReviewPanel reviewPanel;
    private final DefaultListModel<Conversation> inboxEntries = new DefaultListModel<>();
    private final JList<Conversation> inbox = new JList<>(inboxEntries);
    private final JTextArea history = new JTextArea();
    private final JTextArea draft = new JTextArea(3, 24);
    private final JLabel heading = new JLabel("Select a conversation");
    private final JLabel status = new JLabel(" ");
    private final JButton send = new JButton("Send");
    private final JButton refresh = new JButton("Refresh");
    private final Timer updates = new Timer(3000, event -> poll());
    private Conversation active;
    private List<ChatMessage> displayed = List.of();
    private int pendingListing;
    private boolean busy;
    private boolean sending;
    private boolean updatingInbox;

    public ChatView(ChatController controller, ChatViewModel model, AddReviewController addReview) {
        super(new BorderLayout(0, 8));
        this.controller = controller;
        this.model = model;
        this.reviewPanel = new ConversationReviewPanel(addReview);
        setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        inbox.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        renderer.putClientProperty("html.disable", true);
        inbox.setCellRenderer((list, row, index, selected, focused) -> renderer.getListCellRendererComponent(
                list, row.getListingTitle() + " — " + row.getParticipant(), index, selected, focused));
        inbox.addListSelectionListener(event -> {
            if (!updatingInbox && !busy && !event.getValueIsAdjusting() && inbox.getSelectedValue() != null) {
                pendingListing = 0;
                selectConversation(inbox.getSelectedValue());
                refreshMessages();
            }
        });

        JPanel inboxPanel = new JPanel(new BorderLayout(0, 6));
        inboxPanel.setPreferredSize(new Dimension(220, 300));
        inboxPanel.add(new JLabel("Messages"), BorderLayout.NORTH);
        inboxPanel.add(new JScrollPane(inbox), BorderLayout.CENTER);
        inboxPanel.add(refresh, BorderLayout.SOUTH);

        heading.putClientProperty("html.disable", true);
        history.setEditable(false);
        history.setLineWrap(true);
        history.setWrapStyleWord(true);
        history.getAccessibleContext().setAccessibleName("Conversation history");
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
        JPanel compose = new JPanel(new BorderLayout(8, 0));
        compose.add(new JScrollPane(draft), BorderLayout.CENTER);
        compose.add(send, BorderLayout.EAST);

        JPanel threadFooter = new JPanel(new BorderLayout());
        threadFooter.add(reviewPanel, BorderLayout.NORTH);
        threadFooter.add(compose, BorderLayout.CENTER);

        JPanel thread = new JPanel(new BorderLayout(0, 6));
        thread.add(heading, BorderLayout.NORTH);
        thread.add(new JScrollPane(history), BorderLayout.CENTER);
        thread.add(threadFooter, BorderLayout.SOUTH);
        add(new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, inboxPanel, thread), BorderLayout.CENTER);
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
        runTask(() -> controller.loadMessages(id), () -> showHistory(model.getMessages()));
    }

    private void sendMessage() {
        long conversationId = active.getId();
        String text = draft.getText();
        sending = true;
        runTask(() -> controller.send(conversationId, text), () -> {
            draft.setText("");
            List<ChatMessage> updated = new ArrayList<>(displayed);
            updated.add(model.getSentMessage());
            showHistory(updated);
            reviewPanel.refresh();
        });
    }

    private void selectConversation(Conversation conversation) {
        if (active == null || active.getId() != conversation.getId()) {
            active = conversation;
            reviewPanel.selectConversation(active.getId(), active.getParticipant());
            heading.setText(active.getListingTitle() + " — " + active.getParticipant());
            draft.setText("");
            showHistory(List.of());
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
            showHistory(List.of());
        }
        inbox.setSelectedIndex(selection);
        updatingInbox = false;
        if (inboxEntries.isEmpty()) {
            status.setText("No conversations yet.");
        }
    }

    private void showHistory(List<ChatMessage> messages) {
        displayed = messages;
        StringBuilder text = new StringBuilder();
        for (ChatMessage message : messages) {
            text.append(message.isSentByMe() ? "You" : active.getParticipant()).append(" · ")
                    .append(TIMESTAMP.format(message.getSentAt())).append('\n')
                    .append(message.getBody()).append("\n\n");
        }
        if (!history.getText().contentEquals(text)) {
            history.setText(text.toString());
            history.setCaretPosition(history.getDocument().getLength());
        }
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
                if (getParent() == null) {
                    return;
                }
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
    }
}
