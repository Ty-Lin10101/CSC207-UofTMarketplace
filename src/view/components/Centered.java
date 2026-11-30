package view.components;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

import javax.swing.JPanel;

/**
 * Centres one child horizontally and keeps it no wider than a maximum, with the page gutter
 * on both sides. Used for parts of a screen that sit outside a scrolling page.
 *
 * @author Tony Lin
 */
public final class Centered extends JPanel {
    private static final long serialVersionUID = 1L;

    private Centered(Component child, int maxWidth) {
        setOpaque(false);
        setLayout(new LayoutManager() {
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
                final Insets insets = parent.getInsets();
                final Dimension size = child.getPreferredSize();
                return new Dimension(Math.min(maxWidth, size.width) + Theme.PAGE_GUTTER * 2,
                        size.height + insets.top + insets.bottom);
            }

            @Override
            public Dimension minimumLayoutSize(Container parent) {
                return preferredLayoutSize(parent);
            }

            @Override
            public void layoutContainer(Container parent) {
                final Insets insets = parent.getInsets();
                final int width = Math.max(0, Math.min(maxWidth, parent.getWidth() - Theme.PAGE_GUTTER * 2));
                child.setBounds((parent.getWidth() - width) / 2, insets.top, width,
                        parent.getHeight() - insets.top - insets.bottom);
            }
        });
        add(child);
    }

    /**
     * Wraps a component.
     *
     * @param child the component
     * @param maxWidth the widest it may be
     * @return the centred wrapper
     */
    public static Centered of(Component child, int maxWidth) {
        return new Centered(child, maxWidth);
    }
}
