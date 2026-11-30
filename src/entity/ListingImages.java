package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The photos of a listing: an ordered gallery of at most {@link #MAX_PHOTOS}
 * images, one of which is the main image. Blank or null images are never stored.
 */
public class ListingImages {
    public static final int MAX_PHOTOS = 10;

    private String mainImage;
    private List<String> gallery;

    /** Creates an empty set of images. */
    public ListingImages() {
        this.gallery = new ArrayList<>();
    }

    /**
     * Creates images with one main image.
     *
     * @param mainImage the main image; ignored when null or blank
     */
    public ListingImages(String mainImage) {
        this();
        setMainImage(mainImage);
    }

    /**
     * Copies another set of images.
     *
     * @param other the images to copy
     */
    public ListingImages(ListingImages other) {
        this.mainImage = other.mainImage;
        this.gallery = new ArrayList<>(other.gallery);
    }

    public String getMainImage() {
        return mainImage;
    }

    /**
     * Sets the main image, adding it to the gallery if needed. A null or blank
     * image clears the main image (the first gallery photo takes its place).
     *
     * @param image the new main image
     * @throws IllegalArgumentException if the gallery is already full
     */
    public void setMainImage(String image) {
        if (isBlank(image)) {
            mainImage = gallery.isEmpty() ? null : gallery.get(0);
            return;
        }
        if (!gallery.contains(image)) {
            if (gallery.size() >= MAX_PHOTOS) {
                throw new IllegalArgumentException("A listing can have at most " + MAX_PHOTOS + " photos.");
            }
            gallery.add(image);
        }
        this.mainImage = image;
    }

    public List<String> getGallery() {
        return Collections.unmodifiableList(new ArrayList<>(gallery));
    }

    /**
     * Replaces the gallery. Blank entries and duplicates are skipped.
     *
     * @param images the new photos in display order
     * @throws IllegalArgumentException if more than {@link #MAX_PHOTOS} photos are given
     */
    public void setGallery(List<String> images) {
        final List<String> replacement = new ArrayList<>();
        if (images != null) {
            for (String image : images) {
                if (!isBlank(image) && !replacement.contains(image)) {
                    replacement.add(image);
                }
            }
        }
        if (replacement.size() > MAX_PHOTOS) {
            throw new IllegalArgumentException("A listing can have at most " + MAX_PHOTOS + " photos.");
        }
        this.gallery = replacement;
        if (mainImage == null || !gallery.contains(mainImage)) {
            mainImage = gallery.isEmpty() ? null : gallery.get(0);
        }
    }

    /**
     * Adds a photo to the end of the gallery.
     *
     * @param image the photo to add
     * @return true if the photo is now in the gallery; false if it was blank or the gallery is full
     */
    public boolean addImage(String image) {
        if (isBlank(image)) {
            return false;
        }
        if (gallery.contains(image)) {
            return true;
        }
        if (gallery.size() >= MAX_PHOTOS) {
            return false;
        }
        gallery.add(image);
        if (mainImage == null) {
            mainImage = image;
        }
        return true;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
