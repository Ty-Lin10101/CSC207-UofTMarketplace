package view.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;
import javax.swing.JLabel;

/**
 * One chat message: a rounded bubble on the right (navy) for your own messages and on the
 * left (white) for the other person's, with the time underneath.
 *
 * @author Tony Lin
 */
public class MessageBubble extends JComponent implements HeightForWidth {
    private static final long serialVersionUID = 1L;
    private static final double MAX_SHARE = 0.68;
    private static final int PAD_X = 14;
    private static final int PAD_Y = 9;
    private static final int TIME_GAP = 4;
    private static final int ARC = 18;

    private final boolean mine;
    private final Paragraph text;
    private final JLabel time;
    private final int naturalWidth;

    /**
     * Creates a bubble.
     *
     * @param body the message
     * @param mine whether the viewer sent it
     * @param timeText when it was sent
     */
    public MessageBubble(String body, boolean mine, String timeText) {
        this.mine = mine;
        final Color ink;
        if (mine) {
            ink = Theme.WHITE;
        }
        else {
            ink = Theme.INK;
        }
        text = new Paragraph(body, Theme.sans(Font.PLAIN, 14.5f), ink);
        time = Ui.label(timeText, Theme.sans(Font.PLAIN, 11.5f), Theme.SUBTLE);
        add(text);
        add(time);
        final FontMetrics metrics = getFontMetrics(text.getFont());
        int widest = 0;
        for (String line : body.split("\n", -1)) {
            widest = Math.max(widest, metrics.stringWidth(line));
        }
        naturalWidth = widest + PAD_X * 2 + 2;
    }

    private int bubbleWidth(int rowWidth) {
        return Math.max(60, Math.min(naturalWidth, (int) (rowWidth * MAX_SHARE)));
    }

    private int bubbleHeight(int bubbleWidth) {
        return text.heightForWidth(bubbleWidth - PAD_X * 2) + PAD_Y * 2;
    }

    @Override
    public int heightForWidth(int width) {
        return bubbleHeight(bubbleWidth(width)) + TIME_GAP + time.getPreferredSize().height;
    }

    @Override
    public Dimension getPreferredSize() {
        int width = getWidth();
        if (width <= 0) {
            width = 600;
        }
        return new Dimension(width, heightForWidth(width));
    }

    @Override
    public void doLayout() {
        final int width = bubbleWidth(getWidth());
        final int height = bubbleHeight(width);
        int x = 0;
        if (mine) {
            x = getWidth() - width;
        }
        text.setBounds(x + PAD_X, PAD_Y, width - PAD_X * 2, height - PAD_Y * 2);
        final Dimension timeSize = time.getPreferredSize();
        int timeX = x + 4;
        if (mine) {
            timeX = getWidth() - timeSize.width - 4;
        }
        time.setBounds(timeX, height + TIME_GAP, timeSize.width, timeSize.height);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        final int width = bubbleWidth(getWidth());
        final int height = bubbleHeight(width);
        int x = 0;
        if (mine) {
            x = getWidth() - width;
        }
        final RoundRectangle2D shape = new RoundRectangle2D.Float(x + 0.5f, 0.5f, width - 1f, height - 1f, ARC, ARC);
        if (mine) {
            g.setColor(Theme.NAVY);
            g.fill(shape);
        }
        else {
            g.setColor(Theme.WHITE);
            g.fill(shape);
            g.setColor(Theme.LINE);
            g.draw(shape);
        }
        g.dispose();
    }
}
