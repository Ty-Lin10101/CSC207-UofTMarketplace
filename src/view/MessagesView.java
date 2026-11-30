package view;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.LongConsumer;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import interface_adapter.conversations.ConversationsViewModel;
import view.components.Card;
import view.components.EmptyState;
import view.components.Icons;
import view.components.ImageBox;
import view.components.ScrollPage;
import view.components.Stack;
import view.components.StyledButton;
import view.components.Theme;
import view.components.Ui;

/**
 * The Messages inbox: every chat the user is in, most recent first.
 *
 * @author Tony Lin
 */
public class MessagesView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int MAX_WIDTH = 860;
    private static final int THUMB = 56;

    private final transient LongConsumer openChat;
    private final Stack rows = Stack.vertical();
    private final JLabel count = Ui.muted(" ");
    private final EmptyState empty;
    private final Card listCard = new Card(new BorderLayout(), 6);

    /**
     * Creates the inbox.
     *
     * @param viewModel the chats
     * @param openChat opens a chat by ID
     * @param browse goes to Browse
     */
    public MessagesView(ConversationsViewModel viewModel, LongConsumer openChat, Runnable browse) {
        super(new BorderLayout());
        this.openChat = openChat;
        setBackground(Theme.PAPER);

        final StyledButton browseButton = new StyledButton("Browse listings", StyledButton.Variant.PRIMARY);
        browseButton.addActionListener(event -> browse.run());
        empty = new EmptyState(Icons.Glyph.CHAT, "No messages yet",
                "Open a listing and choose Message seller to start a chat.", browseButton);

        listCard.add(rows, BorderLayout.NORTH);
        // Only one of these shows at a time; a hidden one takes no space.
        final Stack content = Stack.vertical().add(listCard, 0).add(empty, 0);
        empty.setVisible(false);

        final Stack page = Stack.vertical()
                .add(Ui.pageHeading("Messages"), 0)
                .add(count, 6)
                .add(content, 22)
                .add(Ui.label("Messaging designed and built by Tony Lin", Theme.sans(Font.PLAIN, 12), Theme.SUBTLE),
                        18);
        page.setBorder(BorderFactory.createEmptyBorder(30, 0, 48, 0));
        add(ScrollPage.of(page, MAX_WIDTH), BorderLayout.CENTER);

        viewModel.addPropertyChangeListener(event -> Ui.onEdt(() -> render(viewModel)));
    }

    private void render(ConversationsViewModel viewModel) {
        rows.removeAll();
        boolean first = true;
        for (ConversationsViewModel.Row row : viewModel.getRows()) {
            rows.add(row(row, first), 0);
            first = false;
        }
        final int chats = viewModel.getRows().size();
        if (viewModel.getErrorMessage() != null) {
            count.setText(" ");
            empty.setText("Couldn't load messages", viewModel.getErrorMessage());
        }
        else if (chats == 0) {
            count.setText(" ");
            empty.setText("No messages yet", "Open a listing and choose Message seller to start a chat.");
        }
        else {
            if (chats == 1) {
                count.setText("1 conversation");
            }
            else {
                count.setText(chats + " conversations");
            }
        }
        listCard.setVisible(chats > 0);
        empty.setVisible(chats == 0);
        rows.revalidate();
        rows.repaint();
    }

    private JComponent row(ConversationsViewModel.Row data, boolean first) {
        final ImageBox photo = new ImageBox(8, true);
        photo.setImage(data.getListingImage(), data.getListingCategory());
        photo.setPreferredSize(new Dimension(THUMB, THUMB));

        final JLabel name = Ui.label(data.getOtherName(), Theme.sans(Font.BOLD, 15), Theme.INK);
        final JLabel time = Ui.label(data.getTimeText(), Theme.sans(Font.PLAIN, 12), Theme.SUBTLE);
        final JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        top.add(name, BorderLayout.CENTER);
        top.add(time, BorderLayout.EAST);
        final JLabel listing = Ui.label(data.getListingTitle(), Theme.sans(Font.BOLD, 12.5f), Theme.BLUE);
        final JLabel preview = Ui.muted(data.getPreview());
        final Stack text = Stack.vertical().add(top, 0).add(listing, 2).add(preview, 3);

        final JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setBackground(Theme.WHITE);
        int topLine = 1;
        if (first) {
            topLine = 0;
        }
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(topLine, 0, 0, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        row.add(photo, BorderLayout.WEST);
        row.add(text, BorderLayout.CENTER);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                row.setBackground(Theme.HOVER_FILL);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                row.setBackground(Theme.WHITE);
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                openChat.accept(data.getConversationId());
            }
        });
        return row;
    }
}
