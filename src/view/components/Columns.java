package view.components;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.JPanel;

/**
 * Two columns side by side. The left column takes a fixed share of the width (or a fixed
 * width), and both start at the top.
 *
 * @author Tony Lin
 */
public class Columns extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int FALLBACK_WIDTH = 1000;

    private final double leftShare;
    private final int fixedRight;
    private final int gap;
    private int lastWidth = -1;

    /**
     * Creates two columns.
     *
     * @param left the left column
     * @param right the right column
     * @param leftShare the left column's share of the width, from 0 to 1; ignored when fixedRight is set
     * @param fixedRight a fixed right column width in pixels, or 0 to use leftShare
     * @param gap space between the columns
     */
    public Columns(Component left, Component right, double leftShare, int fixedRight, int gap) {
        this.leftShare = leftShare;
        this.fixedRight = fixedRight;
        this.gap = gap;
        setOpaque(false);
        setLayout(new ColumnsLayout());
        add(left);
        add(right);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                if (getWidth() != lastWidth) {
                    lastWidth = getWidth();
                    revalidate();
                }
            }
        });
    }

    private int[] widths(int total) {
        final int usable = Math.max(0, total - gap);
        final int left;
        if (fixedRight > 0) {
            left = Math.max(0, usable - fixedRight);
        }
        else {
            left = (int) Math.round(usable * leftShare);
        }
        return new int[] {left, usable - left};
    }

    private static int heightOf(Component component, int width) {
        if (component instanceof HeightForWidth) {
            return ((HeightForWidth) component).heightForWidth(width);
        }
        return component.getPreferredSize().height;
    }

    /** Places the two columns. */
    private final class ColumnsLayout implements LayoutManager {
        @Override
        public void addLayoutComponent(String name, Component component) {
            // Nothing to track.
        }

        @Override
        public void removeLayoutComponent(Component component) {
            // Nothing to track.
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            int width = parent.getWidth();
            if (width <= 0) {
                width = FALLBACK_WIDTH;
            }
            final Insets insets = parent.getInsets();
            final int[] columnWidths = widths(width - insets.left - insets.right);
            final int height = Math.max(heightOf(parent.getComponent(0), columnWidths[0]),
                    heightOf(parent.getComponent(1), columnWidths[1]));
            return new Dimension(width, height + insets.top + insets.bottom);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return new Dimension(0, 0);
        }

        @Override
        public void layoutContainer(Container parent) {
            final Insets insets = parent.getInsets();
            final int[] columnWidths = widths(parent.getWidth() - insets.left - insets.right);
            final Component left = parent.getComponent(0);
            final Component right = parent.getComponent(1);
            left.setBounds(insets.left, insets.top, columnWidths[0], heightOf(left, columnWidths[0]));
            right.setBounds(insets.left + columnWidths[0] + gap, insets.top, columnWidths[1],
                    heightOf(right, columnWidths[1]));
        }
    }
}
