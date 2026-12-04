package view;

import use_case.chat.ChatMessage;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;

/** Paints a conversation without participating in loading, sending, or reviewing messages. */
final class ChatTranscript extends JPanel {
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
            .withZone(ZoneId.systemDefault());
    private final JPanel rows = MarketplaceStyle.clear(null);
    private final JLabel empty = MarketplaceStyle.label("Select a conversation", 14, Font.PLAIN, MarketplaceStyle.MUTED);
    private final JScrollPane scroll;

    ChatTranscript() {
        super(new BorderLayout());
        JPanel page = MarketplaceStyle.page(new BorderLayout());
        page.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        page.add(rows, BorderLayout.NORTH);
        empty.setHorizontalAlignment(JLabel.CENTER);
        page.add(empty, BorderLayout.CENTER);
        scroll = MarketplaceStyle.scroll(page);
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(MarketplaceStyle.FIELD);
        scroll.getAccessibleContext().setAccessibleName("Conversation history");
        add(scroll, BorderLayout.CENTER);
    }

    void showMessages(List<ChatMessage> messages, String participant, boolean followLatest) {
        JScrollBar bar = scroll.getVerticalScrollBar();
        boolean atBottom = bar.getValue() + bar.getVisibleAmount() >= bar.getMaximum() - 24;
        rows.removeAll();
        empty.setText(participant == null ? "Select a conversation" : "No messages yet.");
        empty.setVisible(messages.isEmpty());
        for (ChatMessage message : messages) {
            rows.add(messageRow(message, participant));
            rows.add(Box.createVerticalStrut(8));
        }
        rows.revalidate();
        rows.repaint();
        if (followLatest || atBottom) {
            SwingUtilities.invokeLater(() -> bar.setValue(bar.getMaximum()));
        }
    }

    private static JPanel messageRow(ChatMessage message, String participant) {
        boolean outgoing = message.isSentByMe();
        JPanel bubble = MarketplaceStyle.panel(new BorderLayout(0, 4),
                outgoing ? MarketplaceStyle.TINT : MarketplaceStyle.SURFACE, MarketplaceStyle.LINE, 9);
        String author = outgoing ? "You" : participant;
        bubble.add(MarketplaceStyle.label(author + "  ·  " + TIMESTAMP.format(message.getSentAt()),
                11, Font.BOLD, MarketplaceStyle.MUTED), BorderLayout.NORTH);

        JTextArea body = new JTextArea(message.getBody());
        body.setFont(MarketplaceStyle.font(14, Font.PLAIN));
        body.setForeground(MarketplaceStyle.INK);
        body.setEditable(false);
        body.setOpaque(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setColumns(23);
        body.setSize(body.getPreferredSize().width, Short.MAX_VALUE);
        bubble.add(body, BorderLayout.CENTER);
        JPanel row = MarketplaceStyle.clear(new FlowLayout(outgoing ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        row.add(bubble);
        return row;
    }
}
