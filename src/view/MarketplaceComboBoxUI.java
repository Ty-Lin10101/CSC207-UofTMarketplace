package view;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Paints marketplace dropdowns while keeping Swing's selection and keyboard behavior. */
final class MarketplaceComboBoxUI extends BasicComboBoxUI {
    @Override
    public void paint(Graphics graphics, JComponent component) {
        MarketplaceStyle.paintSurface(graphics, component.getWidth(), component.getHeight(),
                component.isEnabled() ? MarketplaceStyle.SURFACE : MarketplaceStyle.MEDIA, null);
        super.paint(graphics, component);
    }

    @Override
    public void paintCurrentValueBackground(Graphics graphics, Rectangle bounds, boolean hasFocus) {
        // The rounded surface already fills the current value and arrow areas.
    }

    @Override
    public void paintCurrentValue(Graphics graphics, Rectangle bounds, boolean hasFocus) {
        Rectangle inner = new Rectangle(bounds);
        inner.grow(0, -2);
        if (inner.height > 0) {
            super.paintCurrentValue(graphics, inner, false);
        }
    }

    @Override
    protected JButton createArrowButton() {
        JButton arrow = new JButton() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(isEnabled() ? MarketplaceStyle.INK : MarketplaceStyle.MUTED);
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int x = getWidth() / 2;
                int y = getHeight() / 2;
                g.drawPolyline(new int[]{x - 4, x, x + 4}, new int[]{y - 2, y + 2, y - 2}, 3);
                g.dispose();
            }
        };
        arrow.setName("ComboBox.arrowButton");
        arrow.setOpaque(false);
        arrow.setContentAreaFilled(false);
        arrow.setBorderPainted(false);
        arrow.setFocusable(false);
        return arrow;
    }

    @Override
    protected ComboPopup createPopup() {
        BasicComboPopup popup = new BasicComboPopup(comboBox);
        JList<?> choices = popup.getList();
        choices.setBackground(MarketplaceStyle.SURFACE);
        choices.setForeground(MarketplaceStyle.INK);
        choices.setSelectionBackground(MarketplaceStyle.TINT);
        choices.setSelectionForeground(MarketplaceStyle.NAVY);
        popup.setBorder(MarketplaceStyle.outline(MarketplaceStyle.LINE));
        return popup;
    }

    @Override
    protected ListCellRenderer<Object> createRenderer() {
        return new DefaultListCellRenderer.UIResource() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                           boolean selected, boolean focused) {
                JLabel row = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
                row.putClientProperty("html.disable", true);
                row.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
                return row;
            }
        };
    }
}
