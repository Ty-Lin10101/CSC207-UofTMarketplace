package view.components;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;

/**
 * A rounded dropdown that matches {@link TextInput}. An optional placeholder is shown
 * for blank entries, such as "Any category".
 *
 * @param <T> the type of the choices
 *
 * @author Tony Lin
 */
public class Dropdown<T> extends JComboBox<T> {
    private static final long serialVersionUID = 1L;
    private static final int ARROW_SIZE = 16;
    private static final int ARROW_AREA = 34;
    private static final int ROW_PAD_Y = 7;
    private static final int ROW_PAD_X = 12;

    private final String placeholder;

    /**
     * Creates a dropdown.
     *
     * @param choices the choices, in order
     * @param placeholder text shown for a blank choice, or null
     */
    public Dropdown(T[] choices, String placeholder) {
        super(choices);
        this.placeholder = placeholder;
        setUI(new RoundedComboUI());
        setFont(Theme.sans(Font.PLAIN, 14));
        setForeground(Theme.INK);
        setOpaque(false);
        setRenderer(new ChoiceRenderer());
        FieldBorder.install(this, this);
        setMaximumRowCount(10);
    }

    /**
     * Returns the selected choice as text, or an empty string when nothing is chosen.
     *
     * @return the selection
     */
    public String getSelectedText() {
        final Object selected = getSelectedItem();
        if (selected == null) {
            return "";
        }
        return selected.toString();
    }

    @Override
    public Dimension getPreferredSize() {
        final Dimension size = super.getPreferredSize();
        size.height = Math.max(size.height, Theme.CONTROL_HEIGHT + 4);
        return size;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        FieldBorder.paintBackground(this, graphics, isEnabled() ? Theme.WHITE : Theme.PAPER);
        super.paintComponent(graphics);
    }

    /** Draws each choice with padding, and the placeholder for blank ones. */
    private final class ChoiceRenderer implements ListCellRenderer<T> {
        private final DefaultListCellRenderer delegate = new DefaultListCellRenderer();

        @Override
        public Component getListCellRendererComponent(JList<? extends T> list, T value, int index,
                                                      boolean selected, boolean focused) {
            final JLabel label = (JLabel) delegate.getListCellRendererComponent(
                    list, value, index, selected, false);
            String text = "";
            if (value != null) {
                text = value.toString();
            }
            label.setForeground(Theme.INK);
            if (text.isEmpty() && placeholder != null) {
                text = placeholder;
                label.setForeground(Theme.MUTED);
            }
            label.setText(text);
            label.setFont(Theme.sans(Font.PLAIN, 14));
            if (index < 0) {
                // The closed box: no padding (the field border has it) and no fill.
                label.setBorder(BorderFactory.createEmptyBorder());
                label.setOpaque(false);
            }
            else {
                label.setBorder(BorderFactory.createEmptyBorder(ROW_PAD_Y, ROW_PAD_X, ROW_PAD_Y, ROW_PAD_X));
                label.setOpaque(true);
                if (selected) {
                    label.setBackground(Theme.TINT);
                }
                else {
                    label.setBackground(Theme.WHITE);
                }
            }
            return label;
        }
    }

    /** Removes the default bevelled arrow and background. */
    private static final class RoundedComboUI extends BasicComboBoxUI {
        @Override
        protected JButton createArrowButton() {
            final JButton arrow = new JButton(Icons.of(Icons.Glyph.CHEVRON_DOWN, ARROW_SIZE, Theme.MUTED));
            arrow.setContentAreaFilled(false);
            arrow.setBorderPainted(false);
            arrow.setFocusPainted(false);
            arrow.setOpaque(false);
            arrow.setBorder(BorderFactory.createEmptyBorder());
            arrow.setPreferredSize(new Dimension(ARROW_AREA, ARROW_AREA));
            return arrow;
        }

        @Override
        public void paintCurrentValueBackground(Graphics graphics, Rectangle bounds, boolean hasFocus) {
            // The rounded field background is painted by the dropdown itself.
        }

        @Override
        protected ComboPopup createPopup() {
            final BasicComboPopup popup = new BasicComboPopup(comboBox) {
                private static final long serialVersionUID = 1L;

                @Override
                protected JScrollPane createScroller() {
                    final JScrollPane scroller = super.createScroller();
                    scroller.getVerticalScrollBar().setUI(new ThinScrollBarUI());
                    scroller.setBorder(BorderFactory.createEmptyBorder());
                    return scroller;
                }
            };
            popup.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.LINE),
                    BorderFactory.createEmptyBorder(4, 0, 4, 0)));
            popup.getList().setBackground(Theme.WHITE);
            return popup;
        }

        @Override
        protected Rectangle rectangleForCurrentValue() {
            final Rectangle rectangle = super.rectangleForCurrentValue();
            if (comboBox instanceof JComponent) {
                rectangle.width = Math.max(0, rectangle.width - 2);
            }
            return rectangle;
        }
    }
}
