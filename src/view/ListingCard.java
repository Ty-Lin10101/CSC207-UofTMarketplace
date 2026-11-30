package view;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.JLabel;

import interface_adapter.shared.ListingCardViewModel;
import view.components.Card;
import view.components.HeightForWidth;
import view.components.Icons;
import view.components.ImageBox;
import view.components.Stack;
import view.components.Theme;
import view.components.Ui;

/**
 * One listing in a grid: photo, price, title and where it is. Click to open the item page.
 *
 * @author Tony Lin
 */
public class ListingCard extends Card implements HeightForWidth {
    private static final long serialVersionUID = 1L;
    private static final double PHOTO_RATIO = 1.45;
    private static final int BODY_HEIGHT = 92;

    private final ImageBox photo = new ImageBox(Theme.RADIUS, false);
    private final JLabel price = Ui.label("", Theme.sans(Font.BOLD, 19), Theme.NAVY);
    private final JLabel title = Ui.label("", Theme.sans(Font.BOLD, 14.5f), Theme.INK);
    private final JLabel details = Ui.label("", Theme.sans(Font.PLAIN, 12.5f), Theme.MUTED);
    private int listingId;

    /**
     * Creates a card.
     *
     * @param onOpen called with the listing ID when the card is clicked, or null for a preview
     */
    public ListingCard(IntConsumer onOpen) {
        super(new BorderLayout(), 0);
        details.setIcon(Icons.of(Icons.Glyph.PIN, 14, Theme.MUTED));
        details.setIconTextGap(5);
        final Stack body = Stack.vertical().add(price, 0).add(title, 2).add(details, 6);
        body.setBorder(BorderFactory.createEmptyBorder(11, 14, 12, 14));
        add(photo, BorderLayout.CENTER);
        add(body, BorderLayout.SOUTH);
        if (onOpen != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            final MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent event) {
                    setHighlighted(true);
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    if (!contains(event.getPoint())) {
                        setHighlighted(false);
                    }
                }

                @Override
                public void mouseClicked(MouseEvent event) {
                    onOpen.accept(listingId);
                }
            };
            addMouseListener(mouse);
        }
    }

    /**
     * Shows a listing.
     *
     * @param card the listing's display data
     */
    public void show(ListingCardViewModel card) {
        show(card.getListingId(), card.getTitle(), card.getPriceText(), card.getDetailText(),
                card.getImagePath(), card.getCategory());
    }

    /**
     * Shows listing values directly, used by the live preview on the Sell form.
     *
     * @param id the listing ID
     * @param titleText the title
     * @param priceText the formatted price
     * @param detailText campus and condition
     * @param imagePath the photo, or null
     * @param category the category
     */
    public void show(int id, String titleText, String priceText, String detailText, String imagePath,
                     String category) {
        this.listingId = id;
        title.setText(titleText);
        price.setText(priceText);
        details.setText(detailText);
        details.setVisible(!detailText.isEmpty());
        photo.setImage(imagePath, category);
    }

    @Override
    public int heightForWidth(int width) {
        return (int) (width / PHOTO_RATIO) + BODY_HEIGHT;
    }
}
