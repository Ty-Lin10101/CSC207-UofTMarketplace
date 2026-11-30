package view.components;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JPanel;

/**
 * Stacks components top to bottom or left to right with set gaps. Vertical stacks stretch
 * each child to the full width, which is what forms need.
 *
 * @author Tony Lin
 */
public class Stack extends JPanel {
    private static final long serialVersionUID = 1L;

    private final boolean vertical;
    private int position;

    private Stack(boolean vertical) {
        super(new GridBagLayout());
        this.vertical = vertical;
        setOpaque(false);
    }

    /**
     * Creates a top-to-bottom stack.
     *
     * @return the stack
     */
    public static Stack vertical() {
        return new Stack(true);
    }

    /**
     * Creates a left-to-right stack.
     *
     * @return the stack
     */
    public static Stack horizontal() {
        return new Stack(false);
    }

    /**
     * Adds a child that keeps its natural size along the stack's direction.
     *
     * @param component the child
     * @param gapBefore space before it, in pixels
     * @return this stack
     */
    public Stack add(Component component, int gapBefore) {
        return add(component, gapBefore, 0);
    }

    /**
     * Adds a child that takes a share of any spare room along the stack's direction.
     *
     * @param component the child
     * @param gapBefore space before it, in pixels
     * @param grow how much spare room it takes, relative to other growing children
     * @return this stack
     */
    public Stack add(Component component, int gapBefore, double grow) {
        final GridBagConstraints constraints = new GridBagConstraints();
        if (vertical) {
            constraints.gridx = 0;
            constraints.gridy = position;
            constraints.weightx = 1;
            constraints.weighty = grow;
            constraints.fill = GridBagConstraints.BOTH;
            constraints.insets = new Insets(gapBefore(gapBefore), 0, 0, 0);
        }
        else {
            constraints.gridx = position;
            constraints.gridy = 0;
            constraints.weightx = grow;
            constraints.weighty = 1;
            constraints.fill = GridBagConstraints.BOTH;
            constraints.insets = new Insets(0, gapBefore(gapBefore), 0, 0);
        }
        super.add(component, constraints);
        position++;
        return this;
    }

    /**
     * Adds a child centred across the stack instead of stretched (for example a button in a row).
     *
     * @param component the child
     * @param gapBefore space before it, in pixels
     * @return this stack
     */
    public Stack addCentered(Component component, int gapBefore) {
        final GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = position;
        constraints.gridy = 0;
        if (vertical) {
            constraints.gridx = 0;
            constraints.gridy = position;
            constraints.anchor = GridBagConstraints.LINE_START;
            constraints.insets = new Insets(gapBefore(gapBefore), 0, 0, 0);
        }
        else {
            constraints.anchor = GridBagConstraints.CENTER;
            constraints.insets = new Insets(0, gapBefore(gapBefore), 0, 0);
        }
        constraints.weightx = 0;
        super.add(component, constraints);
        position++;
        return this;
    }

    /**
     * Adds empty space that takes up any spare room, pushing later children to the end.
     *
     * @return this stack
     */
    public Stack addSpring() {
        final JPanel spring = new JPanel();
        spring.setOpaque(false);
        return add(spring, 0, 1);
    }

    private int gapBefore(int gap) {
        if (position == 0) {
            return 0;
        }
        return gap;
    }
}
