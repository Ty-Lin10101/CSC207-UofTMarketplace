package view.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;
import javax.swing.border.AbstractBorder;

/**
 * The rounded outline around text fields and dropdowns. It turns blue with a soft
 * ring while the field has focus, and red when the field is marked invalid.
 *
 * @author Tony Lin
 */
public class FieldBorder extends AbstractBorder {
    public static final String INVALID = "field.invalid";
    private static final long serialVersionUID = 1L;
    private static final int RING = 3;
    private static final int PAD_Y = 8;
    private static final int PAD_X = 12;
    private static final int RING_ALPHA = 60;

    private final Component focusOwner;

    /**
     * Creates a border that watches its own component for focus.
     */
    public FieldBorder() {
        this(null);
    }

    /**
     * Creates a border that shows focus for another component, such as the text area inside a scroll pane.
     *
     * @param focusOwner the component whose focus counts, or null for the bordered component
     */
    public FieldBorder(Component focusOwner) {
        this.focusOwner = focusOwner;
    }

    /**
     * Adds this border to a component and repaints it when focus changes.
     *
     * @param component the component
     * @param watched the component whose focus counts
     */
    public static void install(JComponent component, Component watched) {
        component.setBorder(new FieldBorder(watched));
        watched.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                component.repaint();
            }

            @Override
            public void focusLost(FocusEvent event) {
                component.repaint();
            }
        });
    }

    @Override
    public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        Component watched = focusOwner;
        if (watched == null) {
            watched = component;
        }
        final boolean focused = watched.isFocusOwner();
        final boolean invalid = component instanceof JComponent
                && Boolean.TRUE.equals(((JComponent) component).getClientProperty(INVALID));
        final float arc = Theme.SMALL_RADIUS * 2f;
        final RoundRectangle2D outline = new RoundRectangle2D.Float(
                x + RING - 0.5f, y + RING - 0.5f, width - RING * 2f + 1, height - RING * 2f + 1, arc, arc);
        Color line = Theme.FIELD_LINE;
        if (invalid) {
            line = Theme.ERROR;
        }
        else if (focused) {
            line = Theme.FOCUS;
        }
        if (focused || invalid) {
            g.setColor(new Color(line.getRed(), line.getGreen(), line.getBlue(), RING_ALPHA));
            g.setStroke(new BasicStroke(RING));
            g.draw(new RoundRectangle2D.Float(x + 1.5f, y + 1.5f, width - 3f, height - 3f, arc + 4, arc + 4));
        }
        g.setStroke(new BasicStroke(1f));
        g.setColor(line);
        g.draw(outline);
        g.dispose();
    }

    @Override
    public Insets getBorderInsets(Component component) {
        return new Insets(PAD_Y + RING, PAD_X + RING, PAD_Y + RING, PAD_X + RING);
    }

    @Override
    public Insets getBorderInsets(Component component, Insets insets) {
        final Insets fresh = getBorderInsets(component);
        insets.set(fresh.top, fresh.left, fresh.bottom, fresh.right);
        return insets;
    }

    /**
     * Paints the white field background inside the outline, so the corners stay transparent.
     *
     * @param component the field
     * @param graphics where to paint
     * @param fill the background colour
     */
    public static void paintBackground(JComponent component, Graphics graphics, Color fill) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        g.setColor(fill);
        final float arc = Theme.SMALL_RADIUS * 2f;
        g.fill(new RoundRectangle2D.Float(RING, RING, component.getWidth() - RING * 2f,
                component.getHeight() - RING * 2f, arc, arc));
        g.dispose();
    }
}
