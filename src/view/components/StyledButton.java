package view.components;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.SwingConstants;

/**
 * A rounded button in one of the app's styles, with hover and pressed states.
 *
 * @author Tony Lin
 */
public class StyledButton extends JButton {
    private static final long serialVersionUID = 1L;
    private static final float DISABLED_ALPHA = 0.55f;
    private static final int ICON_GAP = 8;

    /** How the button looks. */
    public enum Variant {
        /** Navy fill, for the main action on a screen. */
        PRIMARY,
        /** White with a grey outline, for secondary actions. */
        SECONDARY,
        /** Blue text only, for links like "Create an account". */
        LINK,
        /** Subtle tint, for toggles such as Save on the item page. */
        TONAL
    }

    private final Variant variant;

    /**
     * Creates a button.
     *
     * @param text the label
     * @param variant the style
     */
    public StyledButton(String text, Variant variant) {
        this(text, null, variant);
    }

    /**
     * Creates a button with an icon before the label.
     *
     * @param text the label
     * @param icon the icon, or null
     * @param variant the style
     */
    public StyledButton(String text, Icon icon, Variant variant) {
        super(text, icon);
        this.variant = variant;
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setIconTextGap(ICON_GAP);
        setHorizontalAlignment(SwingConstants.CENTER);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (variant == Variant.LINK) {
            setFont(Theme.sans(Font.BOLD, 13.5f));
            setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));
            setForeground(Theme.BLUE);
        }
        else {
            setFont(Theme.sans(Font.BOLD, 14));
            setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
            if (variant == Variant.PRIMARY) {
                setForeground(Theme.WHITE);
            }
            else {
                setForeground(Theme.INK);
            }
        }
    }

    public Variant getVariant() {
        return variant;
    }

    @Override
    public Dimension getPreferredSize() {
        final Dimension size = super.getPreferredSize();
        if (variant != Variant.LINK) {
            size.height = Math.max(size.height, Theme.CONTROL_HEIGHT);
        }
        return size;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);
        if (!isEnabled()) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, DISABLED_ALPHA));
        }
        final boolean hover = getModel().isRollover() && isEnabled();
        final boolean pressed = getModel().isPressed();
        final RoundRectangle2D shape = new RoundRectangle2D.Float(
                0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, Theme.SMALL_RADIUS * 2, Theme.SMALL_RADIUS * 2);
        switch (variant) {
            case PRIMARY:
                g.setColor(pick(Theme.NAVY, Theme.NAVY_HOVER, Theme.mix(Theme.NAVY, Color.BLACK, 0.2), hover,
                        pressed));
                g.fill(shape);
                break;
            case SECONDARY:
                g.setColor(pick(Theme.WHITE, Theme.HOVER_FILL, Theme.TINT, hover, pressed));
                g.fill(shape);
                g.setColor(pick(Theme.FIELD_LINE, Theme.HOVER_LINE, Theme.HOVER_LINE, hover, pressed));
                g.draw(shape);
                break;
            case TONAL:
                g.setColor(pick(Theme.TINT, Theme.mix(Theme.TINT, Theme.BLUE, 0.08),
                        Theme.mix(Theme.TINT, Theme.BLUE, 0.15), hover, pressed));
                g.fill(shape);
                break;
            default:
                break;
        }
        if (variant == Variant.LINK) {
            setForeground(pick(Theme.BLUE, Theme.NAVY, Theme.NAVY, hover, pressed));
        }
        super.paintComponent(g);
        g.dispose();
    }

    private static Color pick(Color normal, Color hover, Color pressed, boolean isHover, boolean isPressed) {
        Color result = normal;
        if (isPressed) {
            result = pressed;
        }
        else if (isHover) {
            result = hover;
        }
        return result;
    }
}
