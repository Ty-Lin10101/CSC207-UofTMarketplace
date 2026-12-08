package Entities;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ListingTest {
    @Test void constructorAndSetterCopyCategories() {
        List<String> source = new ArrayList<>(List.of("Books"));
        Listing listing = new Listing("Book", "Textbook", 40, "Used", source, "UTM", null, "cover.jpg");
        source.clear();
        assertEquals(List.of("Books"), listing.getCategories());
        source.add("Electronics");
        listing.setCategories(source);
        source.clear();
        assertEquals(List.of("Electronics"), listing.getCategories());
        listing.setCategories(null);
        assertTrue(listing.getCategories().isEmpty());
        assertEquals("cover.jpg", listing.getMainImage());
    }

    @Test void assigningImagesCopiesThemAndNullResetsThem() {
        ListingImages source = new ListingImages("cover.jpg");
        Listing listing = new Listing();
        listing.setImages(source);
        source.addImage("other.jpg");
        assertEquals(List.of("cover.jpg"), listing.getImageGallery());
        listing.setImages(null);
        assertNull(listing.getMainImage());
        assertTrue(listing.getImageGallery().isEmpty());
    }

    @Test void listingEnforcesPhotoLimitThroughAddImage() {
        Listing listing = new Listing();
        for (int i = 0; i < 10; i++) {
            assertTrue(listing.addImage(i + ".jpg"));
        }
        assertFalse(listing.addImage("extra.jpg"));
        assertEquals(10, listing.getImageGallery().size());
    }
}
