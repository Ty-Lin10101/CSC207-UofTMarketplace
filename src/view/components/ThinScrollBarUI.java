package view.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.Rectangle;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * A slim, rounded scroll bar with no arrow buttons.
 *
 * @author Tony Lin
 */
public class ThinScrollBarUI extends BasicScrollBarUI {
    private static final int THICKNESS = 10;
    private static final int INSET = 2;

    @Override
    protected void configureScrollBarColors() {
        thumbColor = new Color(0xC6CDD9);
        trackColor = new Color(0, 0, 0, 0);
    }

    @Override
    public Dimension getPreferredSize(JComponent component) {
        if (scrollbar.getOrientation() == JScrollBar.VERTICAL) {
            return new Dimension(THICKNESS, super.getPreferredSize(component).height);
        }
        return new Dimension(super.getPreferredSize(component).width, THICKNESS);
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return zeroButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return zeroButton();
    }

    @Override
    protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
        // Transparent track: only the thumb shows.
    }

    @Override
    protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
        if (bounds.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        Color color = thumbColor;
        if (isThumbRollover() || isDragging) {
            color = new Color(0xA3AEC0);
        }
        g.setColor(color);
        final int width = bounds.width - INSET * 2;
        final int height = bounds.height - INSET * 2;
        final int arc = Math.min(width, height);
        g.fillRoundRect(bounds.x + INSET, bounds.y + INSET, width, height, arc, arc);
        g.dispose();
    }

    private static JButton zeroButton() {
        final JButton button = new JButton();
        button.setPreferredSize(new Dimension(0, 0));
        button.setMinimumSize(new Dimension(0, 0));
        button.setMaximumSize(new Dimension(0, 0));
        return button;
    }
}
