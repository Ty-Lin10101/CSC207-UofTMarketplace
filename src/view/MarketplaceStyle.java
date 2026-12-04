package view;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** The prototype's shared Swing palette and components. */
public final class MarketplaceStyle {
    static final Color PAPER = new Color(0xF8F7F3);
    static final Color SURFACE = Color.WHITE;
    static final Color NAVY = new Color(0x10264A);
    static final Color BLUE = new Color(0x224B96);
    private static final Color GREEN = new Color(0x266440);
    private static final Color GREEN_HIGHLIGHT = new Color(0x1D5033);
    static final Color INK = new Color(0x152642);
    static final Color MUTED = new Color(0x52617A);
    static final Color LINE = new Color(0xE3E4E8);
    static final Color TINT = new Color(0xEAF0FB);
    static final Color MEDIA = new Color(0xE9EDF4);
    static final Color FIELD = new Color(0xFBFDFF);
    static final Color ERROR = new Color(0xA6141E);
    static final Color RATING_GOLD = new Color(0xA26B18);
    private static final Color ERROR_TINT = new Color(0xFFF0F1);
    private static final Color ERROR_LINE = new Color(0xE8C5CA);
    private static final Color SCROLL_THUMB = new Color(0xC5CCD8);
    private static final Color FOCUS = new Color(0x5579C7);
    static final int CORNER = 10;
    private static final String FONT_FAMILY = preferredFontFamily();
    private static final Icon RATING_STAR = new RatingStarIcon();

    public enum ButtonKind { PRIMARY, SECONDARY, GREEN, NAVIGATION, PLAIN, DANGER }

    private MarketplaceStyle() {
    }

    private static String preferredFontFamily() {
        List<String> installed = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames(Locale.ROOT));
        return installed.contains("Segoe UI Variable") ? "Segoe UI Variable" : Font.SANS_SERIF;
    }

    public static void installTypography() {
        for (String key : List.of("Button.font", "CheckBox.font", "ComboBox.font", "Label.font", "List.font",
                "Menu.font", "MenuItem.font", "OptionPane.font", "Panel.font", "PasswordField.font",
                "TextArea.font", "TextField.font", "ToolTip.font")) {
            Font existing = UIManager.getFont(key);
            if (existing != null) {
                UIManager.put(key, new FontUIResource(font(existing.getSize(), existing.getStyle())));
            }
        }
    }

    static Font font(int size, int style) {
        return new Font(FONT_FAMILY, style, size);
    }

    static JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel();
        label.putClientProperty("html.disable", true);
        label.setText(text);
        label.setFont(font(size, style));
        label.setForeground(color);
        return label;
    }

    static JLabel ratingLabel(String text, Color color) {
        JLabel rating = label(text, 13, Font.PLAIN, color);
        rating.setIcon(RATING_STAR);
        rating.setIconTextGap(6);
        return rating;
    }

    public static JButton button(String text, ButtonKind kind) {
        return new ActionButton(text, kind);
    }

    static JPanel panel(LayoutManager layout, Color fill, Color line, int padding) {
        JPanel panel = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics graphics) {
                paintSurface(graphics, getWidth(), getHeight(), getBackground(), line);
            }
        };
        panel.setOpaque(false);
        panel.setBackground(fill);
        panel.setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        return panel;
    }

    static JPanel clear(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    static JPanel page(LayoutManager layout) {
        JPanel page = new ScrollablePage(layout);
        page.setOpaque(false);
        return page;
    }

    static JScrollPane scroll(JComponent content) {
        JScrollPane scroll = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getVerticalScrollBar().setOpaque(false);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        scroll.getVerticalScrollBar().setUI(new ThinScrollBar());
        return scroll;
    }

    static JPanel labeledField(String text, JComponent wrapper, JComponent input) {
        JLabel label = label(text, 13, Font.BOLD, MUTED);
        label.setLabelFor(input);
        JPanel group = clear(new BorderLayout(0, 5));
        group.add(label, BorderLayout.NORTH);
        group.add(wrapper, BorderLayout.CENTER);
        Dimension preferred = group.getPreferredSize();
        group.setMaximumSize(new Dimension(Integer.MAX_VALUE, preferred.height));
        return group;
    }

    static JScrollPane centered(JComponent content, int width) {
        JPanel column = clear(new BorderLayout());
        column.setPreferredSize(new Dimension(width, content.getPreferredSize().height));
        column.add(content, BorderLayout.NORTH);
        JPanel wrapper = page(new FlowLayout(FlowLayout.CENTER, 0, 8));
        wrapper.add(column);
        return scroll(wrapper);
    }

    static Border outline(Color line) {
        return new AbstractBorder() {
            @Override
            public Insets getBorderInsets(Component component, Insets insets) {
                insets.set(1, 1, 1, 1);
                return insets;
            }

            @Override
            public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
                Graphics local = graphics.create(x, y, width, height);
                paintSurface(local, width, height, null, component.hasFocus() ? FOCUS : line);
                local.dispose();
            }
        };
    }

    static Border inputBorder() {
        return BorderFactory.createCompoundBorder(outline(LINE),
                BorderFactory.createEmptyBorder(5, 9, 5, 9));
    }

    static void field(JComponent field) {
        field.setFont(font(14, Font.PLAIN));
        field.setForeground(INK);
        field.setOpaque(false);
        if (field instanceof JComboBox) {
            JComboBox<?> dropdown = (JComboBox<?>) field;
            dropdown.setUI(new MarketplaceComboBoxUI());
            dropdown.setBackground(SURFACE);
            dropdown.setBorder(outline(LINE));
        } else {
            field.setBackground(FIELD);
            field.setBorder(inputBorder());
        }
        Dimension preferred = field.getPreferredSize();
        field.setPreferredSize(new Dimension(preferred.width, Math.max(36, preferred.height)));
    }

    static Shape roundedShape(int x, int y, int width, int height) {
        return new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, Math.max(0, width - 1),
                Math.max(0, height - 1), CORNER, CORNER);
    }

    static void paintSurface(Graphics graphics, int width, int height, Color fill, Color line) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Shape surface = roundedShape(0, 0, width, height);
        if (fill != null) {
            g.setColor(fill);
            g.fill(surface);
        }
        if (line != null) {
            g.setColor(line);
            g.draw(surface);
        }
        g.dispose();
    }

    /** A slim rounded scroll bar with no arrows, so it blends in with the page when it's needed. */
    private static final class ThinScrollBar extends BasicScrollBarUI {
        @Override
        protected JButton createDecreaseButton(int orientation) {
            return hiddenButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return hiddenButton();
        }

        private static JButton hiddenButton() {
            final JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            button.setMinimumSize(new Dimension(0, 0));
            button.setMaximumSize(new Dimension(0, 0));
            return button;
        }

        @Override
        protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
            // No track: only the thumb shows.
        }

        @Override
        protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
            if (bounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isDragging || isThumbRollover()) {
                g.setColor(MUTED);
            }
            else {
                g.setColor(SCROLL_THUMB);
            }
            g.fillRoundRect(bounds.x + 2, bounds.y + 2, bounds.width - 4, bounds.height - 4, 6, 6);
            g.dispose();
        }
    }

    private static final class ScrollablePage extends JPanel implements Scrollable {
        ScrollablePage(LayoutManager layout) {
            super(layout);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return visible.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static final class RatingStarIcon implements Icon {
        private static final int SIZE = 12;
        private static final Shape STAR = new Polygon(
                new int[]{6, 8, 12, 9, 10, 6, 2, 3, 0, 4},
                new int[]{0, 4, 4, 7, 12, 9, 12, 7, 4, 4}, 10);

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(RATING_GOLD);
            g.fill(STAR);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return SIZE;
        }

        @Override
        public int getIconHeight() {
            return SIZE;
        }
    }

    private static final class ActionButton extends JButton {
        private final ButtonKind kind;

        private ActionButton(String text, ButtonKind kind) {
            super(text);
            this.kind = kind;
            putClientProperty("html.disable", true);
            setFont(font(13, Font.BOLD));
            setForeground(kind == ButtonKind.PRIMARY || kind == ButtonKind.GREEN ? SURFACE
                    : kind == ButtonKind.DANGER ? MarketplaceStyle.ERROR : NAVY);
            setOpaque(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setRolloverEnabled(kind != ButtonKind.PLAIN);
            setRequestFocusEnabled(kind != ButtonKind.PLAIN);
            setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
            setMargin(new Insets(0, 0, 0, 0));
            if (kind != ButtonKind.PLAIN) {
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            boolean highlighted = isEnabled()
                    && (getModel().isRollover() || getModel().isSelected() || getModel().isPressed());
            Color fill;
            Color line = null;
            switch (kind) {
                case PRIMARY:
                    fill = isEnabled() ? (highlighted ? BLUE : NAVY) : MEDIA;
                    break;
                case GREEN:
                    fill = isEnabled() ? (highlighted ? GREEN_HIGHLIGHT : GREEN) : MEDIA;
                    break;
                case PLAIN:
                    fill = null;
                    break;
                case SECONDARY:
                    fill = highlighted ? TINT : SURFACE;
                    line = getModel().isSelected() ? BLUE : LINE;
                    break;
                case DANGER:
                    fill = highlighted ? ERROR_TINT : SURFACE;
                    line = ERROR_LINE;
                    break;
                default:
                    fill = highlighted ? TINT : SURFACE;
                    break;
            }
            paintSurface(graphics, getWidth(), getHeight(), fill, hasFocus() ? FOCUS : line);
            super.paintComponent(graphics);
        }
    }
}
