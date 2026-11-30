package view.components;

import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * A dashed box with an icon and a message, shown when a list has nothing in it.
 *
 * @author Tony Lin
 */
public class EmptyState extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final float[] DASH = {6f, 5f};

    private final JLabel title;
    private final JLabel message;

    /**
     * Creates an empty state.
     *
     * @param glyph the icon
     * @param titleText the headline
     * @param messageText the explanation
     * @param action a button to offer, or null
     */
    public EmptyState(Icons.Glyph glyph, String titleText, String messageText, JComponent action) {
        super(new GridBagLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(48, 24, 48, 24));
        final JLabel icon = new JLabel(Icons.of(glyph, 34, Theme.SUBTLE));
        title = Ui.label(titleText, Theme.sans(Font.BOLD, 19), Theme.INK);
        message = Ui.muted(messageText);
        icon.setHorizontalAlignment(SwingConstants.CENTER);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        message.setHorizontalAlignment(SwingConstants.CENTER);
        final Stack content = Stack.vertical().add(icon, 0).add(title, 12).add(message, 6);
        if (action != null) {
            final JPanel holder = new JPanel();
            holder.setOpaque(false);
            holder.add(action);
            content.add(holder, 12);
        }
        add(content);
    }

    /**
     * Changes the text.
     *
     * @param titleText the headline
     * @param messageText the explanation
     */
    public void setText(String titleText, String messageText) {
        title.setText(titleText);
        message.setText(messageText);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        final RoundRectangle2D shape = new RoundRectangle2D.Float(1, 1, getWidth() - 2f, getHeight() - 2f,
                Theme.RADIUS * 2f, Theme.RADIUS * 2f);
        g.setColor(new java.awt.Color(255, 255, 255, 140));
        g.fill(shape);
        g.setColor(new java.awt.Color(0xCDD5E2));
        g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, DASH, 0f));
        g.draw(shape);
        g.dispose();
    }
}
