package view.components;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

/**
 * A vertically scrolling page whose content is centred and never wider than a set
 * maximum, like a web page's content column.
 *
 * @author Tony Lin
 */
public final class ScrollPage {
    private static final int UNIT_INCREMENT = 18;

    private ScrollPage() {
    }

    /**
     * Wraps content in a scrolling page.
     *
     * @param content the page content
     * @param maxWidth the widest the content may be
     * @return the scroll pane to add to the window
     */
    public static JScrollPane of(Component content, int maxWidth) {
        return create(content, maxWidth, false);
    }

    /**
     * Wraps content in a scrolling page, centred vertically when it fits in the window.
     *
     * @param content the page content
     * @param maxWidth the widest the content may be
     * @return the scroll pane to add to the window
     */
    public static JScrollPane centered(Component content, int maxWidth) {
        return create(content, maxWidth, true);
    }

    private static JScrollPane create(Component content, int maxWidth, boolean centerVertically) {
        final Viewport viewport = new Viewport(content, maxWidth, centerVertically);
        final JScrollPane scroll = new JScrollPane(viewport);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.PAPER);
        scroll.setBackground(Theme.PAPER);
        scroll.getVerticalScrollBar().setUI(new ThinScrollBarUI());
        scroll.getVerticalScrollBar().setUnitIncrement(UNIT_INCREMENT);
        scroll.getVerticalScrollBar().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    /** Tracks the viewport's width so content wraps instead of scrolling sideways. */
    private static final class Viewport extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        Viewport(Component content, int maxWidth, boolean centerVertically) {
            super(new GridBagLayout());
            setBackground(Theme.PAPER);
            final JPanel column = new JPanel(new BorderLayout()) {
                private static final long serialVersionUID = 1L;

                @Override
                public Dimension getPreferredSize() {
                    final Dimension size = super.getPreferredSize();
                    size.width = Math.min(maxWidth, Math.max(0, Viewport.this.getWidth()
                            - Theme.PAGE_GUTTER * 2));
                    return size;
                }

                @Override
                public Dimension getMaximumSize() {
                    return new Dimension(maxWidth, Integer.MAX_VALUE);
                }
            };
            column.setOpaque(false);
            column.add(content, BorderLayout.CENTER);
            final GridBagConstraints constraints = new GridBagConstraints();
            if (centerVertically) {
                constraints.anchor = GridBagConstraints.CENTER;
            }
            else {
                constraints.anchor = GridBagConstraints.PAGE_START;
            }
            constraints.weightx = 1;
            constraints.weighty = 1;
            constraints.insets = new Insets(0, Theme.PAGE_GUTTER, 0, Theme.PAGE_GUTTER);
            add(column, constraints);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return UNIT_INCREMENT;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            if (orientation == SwingConstants.VERTICAL) {
                return visible.height - UNIT_INCREMENT;
            }
            return visible.width;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }
}
