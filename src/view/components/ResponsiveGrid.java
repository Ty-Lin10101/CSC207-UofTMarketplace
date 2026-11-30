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
 * Lays out cards in equal columns. The number of columns grows with the available
 * width, so the grid looks right in a small window and a maximised one.
 *
 * @author Tony Lin
 */
public class ResponsiveGrid extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int FALLBACK_WIDTH = 900;

    private final int minColumnWidth;
    private final int maxColumns;
    private final int gap;
    private int lastWidth = -1;

    /**
     * Creates a grid.
     *
     * @param minColumnWidth the narrowest a column may be
     * @param maxColumns the most columns to use
     * @param gap space between cards
     */
    public ResponsiveGrid(int minColumnWidth, int maxColumns, int gap) {
        this.minColumnWidth = minColumnWidth;
        this.maxColumns = maxColumns;
        this.gap = gap;
        setOpaque(false);
        setLayout(new GridLayoutManager());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                if (getWidth() != lastWidth) {
                    lastWidth = getWidth();
                    // Our height depends on our width, so ask the parent to lay out again.
                    revalidate();
                }
            }
        });
    }

    private int columnsFor(int width) {
        final int columns = (width + gap) / (minColumnWidth + gap);
        return Math.max(1, Math.min(maxColumns, columns));
    }

    private int availableWidth() {
        int width = getWidth();
        if (width <= 0 && getParent() != null) {
            width = getParent().getWidth();
        }
        if (width <= 0) {
            width = FALLBACK_WIDTH;
        }
        final Insets insets = getInsets();
        return width - insets.left - insets.right;
    }

    private static int heightOf(Component component, int width) {
        if (component instanceof HeightForWidth) {
            return ((HeightForWidth) component).heightForWidth(width);
        }
        return component.getPreferredSize().height;
    }

    /** Places the children in rows. */
    private final class GridLayoutManager implements LayoutManager {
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
            final int width = availableWidth();
            final int columns = columnsFor(width);
            final int columnWidth = (width - gap * (columns - 1)) / columns;
            final Insets insets = parent.getInsets();
            int height = 0;
            final int count = parent.getComponentCount();
            for (int start = 0; start < count; start += columns) {
                int rowHeight = 0;
                for (int i = start; i < Math.min(count, start + columns); i++) {
                    rowHeight = Math.max(rowHeight, heightOf(parent.getComponent(i), columnWidth));
                }
                if (start > 0) {
                    height += gap;
                }
                height += rowHeight;
            }
            return new Dimension(width + insets.left + insets.right, height + insets.top + insets.bottom);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return new Dimension(minColumnWidth, 0);
        }

        @Override
        public void layoutContainer(Container parent) {
            final Insets insets = parent.getInsets();
            final int width = parent.getWidth() - insets.left - insets.right;
            final int columns = columnsFor(width);
            final int columnWidth = (width - gap * (columns - 1)) / columns;
            int y = insets.top;
            final int count = parent.getComponentCount();
            for (int start = 0; start < count; start += columns) {
                int rowHeight = 0;
                final int end = Math.min(count, start + columns);
                for (int i = start; i < end; i++) {
                    rowHeight = Math.max(rowHeight, heightOf(parent.getComponent(i), columnWidth));
                }
                for (int i = start; i < end; i++) {
                    final int x = insets.left + (i - start) * (columnWidth + gap);
                    parent.getComponent(i).setBounds(x, y, columnWidth, rowHeight);
                }
                y += rowHeight + gap;
            }
        }
    }
}
