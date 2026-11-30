package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import interface_adapter.chat.ChatController;
import interface_adapter.chat.ChatViewModel;
import view.components.Avatar;
import view.components.Card;
import view.components.Centered;
import view.components.EmptyState;
import view.components.Icons;
import view.components.ImageBox;
import view.components.MessageBubble;
import view.components.ResponsiveGrid;
import view.components.ScrollPage;
import view.components.Stack;
import view.components.StyledButton;
import view.components.TextInput;
import view.components.Theme;
import view.components.Ui;

/**
 * A chat between a buyer and a seller about one listing. New messages from the other
 * person appear within a few seconds while the chat is open.
 *
 * @author Tony Lin
 */
public class ChatView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int MAX_WIDTH = 860;
    private static final int REFRESH_MILLIS = 4000;
    private static final String CHAT = "chat";
    private static final String MISSING = "missing";
    private static final int THUMB = 48;

    private final transient ChatController controller;
    private final transient ChatViewModel viewModel;
    private final ImageBox listingPhoto = new ImageBox(8, true);
    private final JLabel listingTitle = Ui.label(" ", Theme.sans(Font.BOLD, 16), Theme.INK);
    private final Avatar avatar = new Avatar(22);
    private final JLabel withLine = Ui.muted(" ");
    private final ResponsiveGrid messageList = new ResponsiveGrid(1, 1, 10);
    private final JScrollPane scroll;
    private final EmptyState noMessages = new EmptyState(Icons.Glyph.CHAT, "Say hello",
            "Ask about the item, or suggest a time and place on campus to meet.", null);
    private final TextInput draft = new TextInput("Write a message\u2026");
    private final StyledButton send = new StyledButton("Send", StyledButton.Variant.PRIMARY);
    private final JLabel sendError = Ui.errorLabel();
    private final EmptyState missing;
    private final CardLayout layout = new CardLayout();
    private final JPanel states = new JPanel(layout);
    private int shownMessages = -1;
    private boolean sending;

    /**
     * Creates the chat screen.
     *
     * @param viewModel the chat shown
     * @param controller opens, refreshes and sends
     * @param goBack returns to the previous screen
     * @param openListing opens the listing by ID
     */
    public ChatView(ChatViewModel viewModel, ChatController controller, Runnable goBack, IntConsumer openListing) {
        super(new BorderLayout());
        this.viewModel = viewModel;
        this.controller = controller;
        setBackground(Theme.PAPER);

        final StyledButton backFromMissing = new StyledButton("Back", StyledButton.Variant.SECONDARY);
        backFromMissing.addActionListener(event -> goBack.run());
        missing = new EmptyState(Icons.Glyph.CHAT, "Chat unavailable", "", backFromMissing);

        final StyledButton back = new StyledButton("Back", Icons.of(Icons.Glyph.ARROW_LEFT, 16, Theme.BLUE),
                StyledButton.Variant.LINK);
        back.addActionListener(event -> goBack.run());
        final StyledButton viewListing = new StyledButton("View listing", StyledButton.Variant.SECONDARY);
        viewListing.addActionListener(event -> openListing.accept(viewModel.getListingId()));

        listingPhoto.setPreferredSize(new Dimension(THUMB, THUMB));
        withLine.setIconTextGap(8);
        final JPanel who = new JPanel(new BorderLayout(8, 0));
        who.setOpaque(false);
        who.add(avatar, BorderLayout.WEST);
        who.add(withLine, BorderLayout.CENTER);
        final JPanel titleBlock = new JPanel(new GridBagLayout());
        titleBlock.setOpaque(false);
        titleBlock.add(Stack.vertical().add(listingTitle, 0).add(who, 4));
        final JPanel headerRow = new JPanel(new BorderLayout(14, 0));
        headerRow.setOpaque(false);
        headerRow.add(listingPhoto, BorderLayout.WEST);
        final JPanel titleHolder = new JPanel(new BorderLayout());
        titleHolder.setOpaque(false);
        titleHolder.add(titleBlock, BorderLayout.WEST);
        headerRow.add(titleHolder, BorderLayout.CENTER);
        final JPanel listingButton = new JPanel(new GridBagLayout());
        listingButton.setOpaque(false);
        listingButton.add(viewListing);
        headerRow.add(listingButton, BorderLayout.EAST);
        final Card headerCard = new Card(new BorderLayout(), 16);
        headerCard.add(headerRow, BorderLayout.CENTER);
        final Stack header = Stack.vertical().addCentered(back, 0).add(headerCard, 12);
        header.setBorder(BorderFactory.createEmptyBorder(18, 0, 10, 0));

        messageList.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));
        final JPanel thread = new JPanel(new BorderLayout());
        thread.setOpaque(false);
        thread.add(noMessages, BorderLayout.NORTH);
        thread.add(messageList, BorderLayout.CENTER);
        scroll = ScrollPage.of(thread, MAX_WIDTH);

        final JPanel composer = new JPanel(new BorderLayout(10, 0));
        composer.setOpaque(false);
        composer.add(draft, BorderLayout.CENTER);
        composer.add(send, BorderLayout.EAST);
        final Stack footer = Stack.vertical().add(composer, 0).add(sendError, 4)
                .add(Ui.label("Chat by Tony Lin", Theme.sans(Font.PLAIN, 11), Theme.SUBTLE), 2);
        footer.setBorder(BorderFactory.createEmptyBorder(10, 0, 14, 0));
        final JPanel footerBar = new JPanel(new BorderLayout());
        footerBar.setBackground(Theme.WHITE);
        footerBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE));
        footerBar.add(Centered.of(footer, MAX_WIDTH), BorderLayout.CENTER);

        final JPanel chat = new JPanel(new BorderLayout());
        chat.setOpaque(false);
        chat.add(Centered.of(header, MAX_WIDTH), BorderLayout.NORTH);
        chat.add(scroll, BorderLayout.CENTER);
        chat.add(footerBar, BorderLayout.SOUTH);

        states.setOpaque(false);
        states.add(chat, CHAT);
        states.add(ScrollPage.of(Stack.vertical().add(missing, 40), MAX_WIDTH), MISSING);
        add(states, BorderLayout.CENTER);

        send.addActionListener(event -> sendDraft());
        draft.addActionListener(event -> sendDraft());
        viewModel.addPropertyChangeListener(event -> Ui.onEdt(() -> {
            if (ChatViewModel.SENT.equals(event.getPropertyName())) {
                draft.setText("");
                setSending(false);
            }
            else if (ChatViewModel.SEND_FAILED.equals(event.getPropertyName())) {
                sendError.setText(viewModel.getSendError());
                setSending(false);
            }
            else {
                render();
            }
        }));

        // Check for new messages while this chat is on screen.
        final Timer refresher = new Timer(REFRESH_MILLIS, event -> {
            if (isShowing() && viewModel.getConversationId() > 0 && viewModel.getErrorMessage() == null) {
                controller.refresh(viewModel.getConversationId());
            }
        });
        refresher.start();
    }

    private void sendDraft() {
        if (sending || viewModel.getConversationId() <= 0) {
            return;
        }
        if (draft.getText().trim().isEmpty()) {
            sendError.setText("Type a message first.");
            return;
        }
        sendError.setText(" ");
        setSending(true);
        controller.send(viewModel.getConversationId(), draft.getText());
    }

    private void setSending(boolean value) {
        sending = value;
        send.setEnabled(!value);
        if (value) {
            send.setText("Sending\u2026");
        }
        else {
            send.setText("Send");
            draft.requestFocusInWindow();
        }
    }

    private void render() {
        if (viewModel.getErrorMessage() != null) {
            missing.setText("Chat unavailable", viewModel.getErrorMessage());
            layout.show(states, MISSING);
            shownMessages = -1;
            return;
        }
        layout.show(states, CHAT);
        final boolean newChat = !listingTitle.getText().equals(viewModel.getListingTitle())
                || !withLine.getText().contains(viewModel.getOtherName());
        listingTitle.setText(viewModel.getListingTitle());
        listingPhoto.setImage(viewModel.getListingImage(), viewModel.getListingCategory());
        withLine.setText(viewModel.getRoleText() + "  \u00b7  with " + viewModel.getOtherName());
        avatar.setPerson(viewModel.getOtherName(), null);
        if (newChat) {
            draft.setText("");
            sendError.setText(" ");
            shownMessages = -1;
        }
        final int count = viewModel.getMessages().size();
        if (count == shownMessages) {
            return;
        }
        messageList.removeAll();
        for (ChatViewModel.Bubble bubble : viewModel.getMessages()) {
            messageList.add(new MessageBubble(bubble.getText(), bubble.isMine(), bubble.getTimeText()));
        }
        noMessages.setVisible(count == 0);
        shownMessages = count;
        messageList.revalidate();
        messageList.repaint();
        scrollToBottom();
    }

    private void scrollToBottom() {
        // Wait for the layout to settle, then jump to the newest message.
        SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() -> {
            final JScrollBar bar = scroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        }));
    }

    /**
     * Returns the message box, so the window can focus it when a chat opens.
     *
     * @return the message box
     */
    public JComponent getDraftField() {
        return draft;
    }
}
