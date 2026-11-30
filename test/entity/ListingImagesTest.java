package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class ListingImagesTest {
    private static List<String> photos(int count) {
        final List<String> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            result.add("photo" + i + ".png");
        }
        return result;
    }

    @Test
    void nullOrBlankMainImageIsNeverStored() {
        final ListingImages images = new ListingImages((String) null);
        assertNull(images.getMainImage());
        assertTrue(images.getGallery().isEmpty());
        images.setMainImage("  ");
        assertTrue(images.getGallery().isEmpty());
        assertTrue(new Listing("Desk", "", 10, "Good", null, "St. George", null, null)
                .getImageGallery().isEmpty());
    }

    @Test
    void galleryCannotExceedTenPhotos() {
        final ListingImages images = new ListingImages();
        images.setGallery(photos(ListingImages.MAX_PHOTOS));
        assertEquals(ListingImages.MAX_PHOTOS, images.getGallery().size());
        assertFalse(images.addImage("extra.png"));
        assertThrows(IllegalArgumentException.class, () -> images.setMainImage("extra.png"));
        assertThrows(IllegalArgumentException.class, () -> images.setGallery(photos(ListingImages.MAX_PHOTOS + 1)));
    }

    @Test
    void galleryDropsBlanksAndDuplicates() {
        final ListingImages images = new ListingImages();
        images.setGallery(Arrays.asList("a.png", null, "", "a.png", "b.png"));
        assertEquals(Arrays.asList("a.png", "b.png"), images.getGallery());
        assertEquals("a.png", images.getMainImage());
    }

    @Test
    void clearingMainImageFallsBackToFirstPhoto() {
        final ListingImages images = new ListingImages();
        images.setGallery(Arrays.asList("a.png", "b.png"));
        images.setMainImage("b.png");
        assertEquals("b.png", images.getMainImage());
        images.setMainImage(null);
        assertEquals("a.png", images.getMainImage());
    }

    @Test
    void addImageSetsMainImageWhenThereIsNone() {
        final ListingImages images = new ListingImages();
        assertFalse(images.addImage(" "));
        assertTrue(images.addImage("a.png"));
        assertTrue(images.addImage("a.png"));
        assertEquals("a.png", images.getMainImage());
        assertEquals(1, images.getGallery().size());
    }
}
