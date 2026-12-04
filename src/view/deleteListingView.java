package view;

import interface_adapter.deleteListing.DeleteListingController;
import interface_adapter.deleteListing.DeleteListingViewModel;

import java.awt.FlowLayout;
import java.util.function.BooleanSupplier;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public final class deleteListingView extends JPanel {
    private final JLabel message = new JLabel(" ");

    public deleteListingView(int listingId, DeleteListingController controller,
                             DeleteListingViewModel viewModel, Runnable onDeleted) {
        this(listingId, controller, viewModel, onDeleted,
                () -> JOptionPane.showConfirmDialog(null,
                        "Are you sure you want to delete this listing? This cannot be undone.",
                        "Confirm deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                        == JOptionPane.YES_OPTION);
    }

    public deleteListingView(int listingId, DeleteListingController controller,
                             DeleteListingViewModel viewModel, Runnable onDeleted,
                             BooleanSupplier confirmDeletion) {
        if (controller == null || viewModel == null || onDeleted == null || confirmDeletion == null) {
            throw new IllegalArgumentException("Delete-listing view dependencies are required.");
        }
        setLayout(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        message.setForeground(MarketplaceStyle.ERROR);
        message.setVisible(false);
        JButton deleteButton = MarketplaceStyle.button("Delete listing", MarketplaceStyle.ButtonKind.DANGER);
        deleteButton.addActionListener(event -> {
            if (confirmDeletion.getAsBoolean()) {
                message.setText(" ");
                message.setVisible(false);
                controller.execute(listingId);
            }
        });
        add(message);
        add(deleteButton);
        viewModel.addPropertyChangeListener(event -> {
            Runnable update = () -> {
                if (viewModel.isDeleted()) {
                    onDeleted.run();
                } else {
                    message.setText(viewModel.getErrorMessage());
                    message.setVisible(true);
                }
            };
            if (SwingUtilities.isEventDispatchThread()) {
                update.run();
            } else {
                SwingUtilities.invokeLater(update);
            }
        });
    }
}
