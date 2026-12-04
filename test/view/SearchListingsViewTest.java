package view;

import Entities.Listing;
import interface_adapter.searchListings.searchListingsController;
import interface_adapter.searchListings.searchListingsPresenter;
import interface_adapter.searchListings.searchListingsViewModel;
import org.junit.jupiter.api.Test;
import use_case.searchListings.SearchListingFilters;
import use_case.searchListings.searchListingOutputData;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.event.ContainerAdapter;
import java.awt.event.ContainerEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SearchListingsViewTest {
    @Test
    void keepsASlowEarlierSearchFromReplacingTheLatestResults() throws Exception {
        CountDownLatch initialStarted = new CountDownLatch(1);
        CountDownLatch releaseInitial = new CountDownLatch(1);
        CountDownLatch latestStarted = new CountDownLatch(1);
        CountDownLatch releaseLatest = new CountDownLatch(1);
        CountDownLatch cardAdded = new CountDownLatch(1);
        AtomicInteger opened = new AtomicInteger();
        SearchListingsView[] view = new SearchListingsView[1];

        searchListingsViewModel model = new searchListingsViewModel();
        searchListingsPresenter presenter = new searchListingsPresenter(model);
        searchListingsController controller = new searchListingsController(input -> {
            boolean initial = input.getUserInput().isEmpty();
            (initial ? initialStarted : latestStarted).countDown();
            await(initial ? releaseInitial : releaseLatest);
            Listing listing = new Listing();
            listing.setId(initial ? 1 : 2);
            listing.setName(initial ? "Earlier result" : "Desk lamp");
            searchListingOutputData result = new searchListingOutputData(input.getUserInput(), List.of(listing));
            presenter.prepareSuccessView(result);
            return result;
        });

        try {
            SwingUtilities.invokeAndWait(() -> {
                view[0] = new SearchListingsView(opened::set);
                component(view[0], ListingCardGrid.class, null).addContainerListener(new ContainerAdapter() {
                    @Override
                    public void componentAdded(ContainerEvent event) {
                        cardAdded.countDown();
                    }
                });
                view[0].connect(controller, model);
            });
            await(initialStarted);
            SwingUtilities.invokeAndWait(() -> {
                JTextField search = component(view[0], JTextField.class, "Search listings");
                search.setText("lamp");
                search.postActionEvent();
            });

            releaseInitial.countDown();
            await(latestStarted);
            SwingUtilities.invokeAndWait(() ->
                    assertEquals(0, component(view[0], ListingCardGrid.class, null).getComponentCount()));

            releaseLatest.countDown();
            await(cardAdded);
            SwingUtilities.invokeAndWait(() -> {
                ListingCardGrid grid = component(view[0], ListingCardGrid.class, null);
                assertEquals(1, grid.getComponentCount());
                ListingCard card = (ListingCard) grid.getComponent(0);
                assertEquals("View listing: Desk lamp", card.getAccessibleContext().getAccessibleName());
                card.doClick(0);
                assertEquals(2, opened.get());
            });
        } finally {
            releaseInitial.countDown();
            releaseLatest.countDown();
        }
    }

    @Test
    void usesTheProfileCampusInitiallyAndKeepsTheChosenCampusWhenClearing() throws Exception {
        LinkedBlockingQueue<SearchListingFilters> searches = new LinkedBlockingQueue<>();
        searchListingsViewModel model = new searchListingsViewModel();
        searchListingsPresenter presenter = new searchListingsPresenter(model);
        searchListingsController controller = new searchListingsController(input -> {
            searches.add(input.getFilters());
            searchListingOutputData result = new searchListingOutputData(input.getUserInput(), List.of());
            presenter.prepareSuccessView(result);
            return result;
        });
        SearchListingsView[] view = new SearchListingsView[1];

        SwingUtilities.invokeAndWait(() -> {
            view[0] = new SearchListingsView(null, "  scarborough  ");
            assertEquals("Scarborough", campusFilter(view[0]).getSelectedItem());
            view[0].connect(controller, model);
        });

        SearchListingFilters initial = searches.poll(5, TimeUnit.SECONDS);
        assertNotNull(initial);
        assertEquals("Scarborough", initial.getCampus());

        SwingUtilities.invokeAndWait(() -> campusFilter(view[0]).setSelectedItem("Mississauga"));
        SearchListingFilters changed = searches.poll(5, TimeUnit.SECONDS);
        assertNotNull(changed);
        assertEquals("Mississauga", changed.getCampus());

        SwingUtilities.invokeAndWait(() -> {
            JTextField search = component(view[0], JTextField.class, "Search listings");
            search.setText("lamp");
            component(view[0], JButton.class, "Clear all").doClick(0);
            assertEquals("", search.getText());
            assertEquals("Mississauga", campusFilter(view[0]).getSelectedItem());
        });
        SearchListingFilters cleared = searches.poll(5, TimeUnit.SECONDS);
        assertNotNull(cleared);
        assertEquals("Mississauga", cleared.getCampus());

        SwingUtilities.invokeAndWait(() -> campusFilter(view[0]).setSelectedItem("Any campus"));
        SearchListingFilters unfiltered = searches.poll(5, TimeUnit.SECONDS);
        assertNotNull(unfiltered);
        assertNull(unfiltered.getCampus());
    }

    @Test
    void showsTheSelectedCampusPhotoWithStGeorgeAsTheDefault() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SearchListingsView view = new SearchListingsView();
            for (String selection : List.of("Any campus", "Mississauga", "Scarborough", "St. George", "Any campus")) {
                campusFilter(view).setSelectedItem(selection);
                String campus = "Any campus".equals(selection) ? "St. George" : selection;
                CampusBannerPhoto photo = component(view, CampusBannerPhoto.class, campus + " campus photo");
                assertNotNull(photo);
                Container banner = photo.getParent();
                banner.setSize(760, 224);
                banner.doLayout();
                assertEquals(0, photo.getY());
                assertEquals(banner.getHeight(), photo.getHeight());
                assertEquals(banner.getWidth(), photo.getX() + photo.getWidth());
                BufferedImage snapshot = new BufferedImage(photo.getWidth(), photo.getHeight(),
                        BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = snapshot.createGraphics();
                try {
                    photo.paint(graphics);
                } finally {
                    graphics.dispose();
                }
                int centerY = photo.getHeight() / 2;
                assertEquals(MarketplaceStyle.NAVY.getRGB(), snapshot.getRGB(0, centerY),
                        campus + " photo should fade into the banner background");
                assertEquals(0xFF, snapshot.getRGB(photo.getWidth() / 2, centerY) >>> 24,
                        campus + " photo should render");
            }
        });
    }

    @Test
    void paintsContinuousBannerEdgesAcrossThePhotoSeam() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SearchListingsView view = new SearchListingsView();
            CampusBannerPhoto photo = component(view, CampusBannerPhoto.class, "St. George campus photo");
            assertNotNull(photo);
            Container banner = photo.getParent();
            banner.setSize(760, 224);
            banner.doLayout();

            for (double scale : List.of(1.0, 1.25)) {
                int height = (int) (banner.getHeight() * scale);
                BufferedImage snapshot = new BufferedImage((int) (banner.getWidth() * scale), height,
                        BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = snapshot.createGraphics();
                try {
                    graphics.scale(scale, scale);
                    banner.paint(graphics);
                } finally {
                    graphics.dispose();
                }

                int seam = (int) (photo.getX() * scale);
                for (int y : new int[]{0, 1, height - 2, height - 1}) {
                    assertEquals(snapshot.getRGB(seam - 4, y) >>> 24, snapshot.getRGB(seam + 4, y) >>> 24,
                            "Banner edge coverage should match at scale " + scale + " on row " + y);
                }
            }
        });
    }

    private static JComboBox<?> campusFilter(SearchListingsView view) {
        return (JComboBox<?>) component(view, JLabel.class, "Campus").getLabelFor();
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS), "The search did not reach the expected state");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError(exception);
        }
    }

    private static <T extends Component> T component(Container root, Class<T> type, String accessibleName) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child) && (accessibleName == null
                    || accessibleName.equals(child.getAccessibleContext().getAccessibleName()))) {
                return type.cast(child);
            }
            if (child instanceof Container) {
                T nested = component((Container) child, type, accessibleName);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }
}
