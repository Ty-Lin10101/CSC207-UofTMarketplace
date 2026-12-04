package view;

import interface_adapter.bookmark_listing.BookmarkListingController;
import interface_adapter.bookmark_listing.BookmarkListingViewModel;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;

public class BookmarkListingView extends JPanel {
    private final JButton bookmarkButton = MarketplaceStyle.button("Bookmark", MarketplaceStyle.ButtonKind.SECONDARY);
    private final JLabel errorLabel = new JLabel();

    public BookmarkListingView(int listingId,
                               BookmarkListingController controller,
                               BookmarkListingViewModel viewModel) {
        super(new BorderLayout(0, 4));
        setOpaque(false);
        add(bookmarkButton, BorderLayout.CENTER);
        add(errorLabel, BorderLayout.SOUTH);

        bookmarkButton.addActionListener(event -> controller.execute(listingId));
        viewModel.addPropertyChangeListener(event -> refresh(viewModel));
        refresh(viewModel);
    }

    private void refresh(BookmarkListingViewModel viewModel) {
        bookmarkButton.setSelected(viewModel.isBookmarked());
        if (viewModel.isBookmarked()) {
            bookmarkButton.setText("Bookmarked");
        } else {
            bookmarkButton.setText("Bookmark");
        }

        String error = viewModel.getErrorMessage();
        errorLabel.setText(error);
        errorLabel.setVisible(error != null && !error.isBlank());
    }
}
