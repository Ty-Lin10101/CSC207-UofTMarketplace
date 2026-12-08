package Entities;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ListingBuilderTest {
    @Test void buildsListingWithAllSuppliedDetails() {
        User seller = new User();
        LocalDateTime time = LocalDateTime.of(2026, 12, 1, 12, 0);
        Listing listing = new ListingBuilder().id(7).name("Book").description("Textbook")
                .price(40).condition("Used").categories(List.of("Books")).campus("UTM")
                .seller(seller).imageGallery(List.of("one.jpg", "two.jpg"))
                .mainImage("two.jpg").timePosted(time).build();
        assertAll(() -> assertEquals(7, listing.getId()),
                () -> assertEquals("Book", listing.getName()),
                () -> assertEquals("Textbook", listing.getDescription()),
                () -> assertEquals(40, listing.getPrice()),
                () -> assertEquals("Used", listing.getCondition()),
                () -> assertEquals(List.of("Books"), listing.getCategories()),
                () -> assertEquals("UTM", listing.getCampus()),
                () -> assertSame(seller, listing.getSeller()),
                () -> assertEquals("two.jpg", listing.getMainImage()),
                () -> assertEquals(time, listing.getTimePosted()));
    }

    @Test void builderCopiesInputsAndDoesNotShareCollectionsAcrossBuilds() {
        List<String> categories = new ArrayList<>(List.of("Books"));
        ListingImages images = new ListingImages("cover.jpg");
        ListingBuilder builder = new ListingBuilder().categories(categories).images(images);
        categories.clear();
        images.addImage("external.jpg");
        Listing first = builder.build();
        first.getCategories().clear();
        first.addImage("first-only.jpg");
        Listing second = builder.build();
        assertEquals(List.of("Books"), second.getCategories());
        assertEquals(List.of("cover.jpg"), second.getImageGallery());
        Listing empty = builder.categories(null).images(null).build();
        assertTrue(empty.getCategories().isEmpty());
        assertTrue(empty.getImageGallery().isEmpty());
    }
}
