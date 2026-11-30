package entity;

import java.time.LocalDateTime;

public class Review {
    public static final float MIN_STARS = 1.0f;
    public static final float MAX_STARS = 5.0f;

    // Everything is final - Reviews can't be edited
    private final String id;
    private final User reviewer;
    private final User reviewee;
    private final int listingId;
    private final float starRating;
    private final String description;
    private final boolean isItemBought;
    private final LocalDateTime timeReviewed;

    public Review(String id, User reviewer, User reviewee, int listingId, float starRating, String description,
                  boolean isItemBought, LocalDateTime timeReviewed) {
        if (starRating < MIN_STARS || starRating > MAX_STARS) {
            throw new IllegalArgumentException("A rating must be between 1 and 5 stars.");
        }
        this.id = id;
        this.reviewer = reviewer;
        this.reviewee = reviewee;
        this.listingId = listingId;
        this.starRating = starRating;
        this.description = description;
        this.isItemBought = isItemBought;
        this.timeReviewed = timeReviewed;

    }

    public String getId() {
        return id;
    }

    public User getReviewer() {
        return reviewer;
    }

    public User getReviewee() {
        return reviewee;
    }

    public int getListingId() {
        return listingId;
    }

    public float getStarRating() {
        return starRating;
    }

    public String getDescription() {
        return description;
    }

    public boolean getIsItemBought() {
        return isItemBought;
    }

    public LocalDateTime getTimeReviewed() {
        return timeReviewed;
    }
}
