package use_case.search_listings;

/** The orders search results can be sorted in (User Story 4). */
public enum SearchSortOrder {
    NEWEST("Newest first"),
    PRICE_LOW_TO_HIGH("Price: low to high"),
    PRICE_HIGH_TO_LOW("Price: high to low");

    private final String label;

    SearchSortOrder(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
