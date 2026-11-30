package use_case.search_listings;

public class SearchListingFilters {
    private final Double minimumPrice;
    private final Double maximumPrice;
    private final String category;
    private final String condition;
    private final String campus;

    public SearchListingFilters(Double minimumPrice, Double maximumPrice,
                                String category, String condition, String campus) {
        if (minimumPrice != null && (!Double.isFinite(minimumPrice) || minimumPrice < 0)) {
            throw new IllegalArgumentException("Minimum price can't be negative.");
        }
        if (maximumPrice != null && (!Double.isFinite(maximumPrice) || maximumPrice < 0)) {
            throw new IllegalArgumentException("Maximum price can't be negative.");
        }
        if (minimumPrice != null && maximumPrice != null && minimumPrice > maximumPrice) {
            throw new IllegalArgumentException("Minimum price can't be more than the maximum.");
        }

        this.minimumPrice = minimumPrice;
        this.maximumPrice = maximumPrice;
        this.category = normalize(category);
        this.condition = normalize(condition);
        this.campus = normalize(campus);
    }

    public static SearchListingFilters none() {
        return new SearchListingFilters(null, null, null, null, null);
    }

    public Double getMinimumPrice() {
        return minimumPrice;
    }

    public Double getMaximumPrice() {
        return maximumPrice;
    }

    public String getCategory() {
        return category;
    }

    public String getCondition() {
        return condition;
    }

    public String getCampus() {
        return campus;
    }

    private static String normalize(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
