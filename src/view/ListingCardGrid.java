package view;

import javax.swing.JPanel;
import java.awt.GridLayout;

/** Keeps card columns readable as the window is resized. */
final class ListingCardGrid extends JPanel {
    private final GridLayout grid = new GridLayout(0, 3, 14, 14);

    ListingCardGrid() {
        setLayout(grid);
        setOpaque(false);
    }

    @Override
    public void doLayout() {
        int columns = getWidth() < 360 ? 1 : getWidth() < 640 ? 2 : 3;
        if (columns != grid.getColumns()) {
            grid.setColumns(columns);
            revalidate();
        }
        super.doLayout();
    }
}
