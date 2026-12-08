package Entities;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ListingImagesTest {
    @Test void firstValidImageBecomesMainAndInvalidImagesAreRejected() {
        ListingImages images = new ListingImages();
        assertFalse(images.addImage(null));
        assertFalse(images.addImage("  "));
        assertTrue(images.getGallery().isEmpty());
        assertNull(images.getMainImage());
        assertTrue(images.addImage("first.jpg"));
        assertEquals("first.jpg", images.getMainImage());
    }

    @Test void acceptsTenPhotosRejectsEleventhAndDoesNotDuplicateExistingPhoto() {
        ListingImages images = new ListingImages();
        for (int i = 0; i < 10; i++) {
            assertTrue(images.addImage(i + ".jpg"));
        }
        assertFalse(images.addImage("extra.jpg"));
        assertTrue(images.addImage("0.jpg"));
        assertEquals(10, images.getGallery().size());
        assertEquals("0.jpg", images.getMainImage());
    }

    @Test void replacingGalleryPreservesMainWhenPresentAndOtherwiseSelectsFirst() {
        ListingImages images = new ListingImages("main.jpg");
        images.setGallery(List.of("other.jpg", "main.jpg"));
        assertEquals("main.jpg", images.getMainImage());
        images.setGallery(List.of("replacement.jpg"));
        assertEquals("replacement.jpg", images.getMainImage());
        images.setGallery(null);
        assertNull(images.getMainImage());
        assertTrue(images.getGallery().isEmpty());
    }

    @Test void selectingMainAddsItOnlyOnce() {
        ListingImages images = new ListingImages();
        images.setMainImage("cover.jpg");
        images.setMainImage("cover.jpg");
        assertEquals(List.of("cover.jpg"), images.getGallery());
    }

    @Test void galleriesAndCopiesAreIndependentSnapshots() {
        List<String> source = new ArrayList<>(List.of("first.jpg"));
        ListingImages images = new ListingImages();
        images.setGallery(source);
        source.clear();
        List<String> snapshot = images.getGallery();
        ListingImages copy = new ListingImages(images);
        images.addImage("second.jpg");
        assertEquals(List.of("first.jpg"), snapshot);
        assertEquals(List.of("first.jpg"), copy.getGallery());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("third.jpg"));
    }
}
