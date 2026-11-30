package use_case.search_listings;

/**
 * What the buyer typed into the search bar and filter controls. Prices arrive as
 * the raw text the buyer entered; the interactor validates them.
 */
public class SearchListingsInputData {
    private final String keywords;
    private final String minimumPrice;
    private final String maximumPrice;
    private final String category;
    private final String condition;
    private final String campus;
    private final SearchSortOrder sortOrder;

    /**
     * Creates search input.
     *
     * @param keywords words to search for; blank matches every listing
     * @param minimumPrice lowest price as typed, or blank for no minimum
     * @param maximumPrice highest price as typed, or blank for no maximum
     * @param category category to keep, or blank for any
     * @param condition condition to keep, or blank for any
     * @param campus campus to keep, or blank for any
     * @param sortOrder result order; null means newest first
     */
    public SearchListingsInputData(String keywords, String minimumPrice, String maximumPrice,
                                   String category, String condition, String campus,
                                   SearchSortOrder sortOrder) {
        this.keywords = keywords;
        this.minimumPrice = minimumPrice;
        this.maximumPrice = maximumPrice;
        this.category = category;
        this.condition = condition;
        this.campus = campus;
        if (sortOrder == null) {
            this.sortOrder = SearchSortOrder.NEWEST;
        }
        else {
            this.sortOrder = sortOrder;
        }
    }

    public String getKeywords() {
        return keywords;
    }

    public String getMinimumPrice() {
        return minimumPrice;
    }

    public String getMaximumPrice() {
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

    public SearchSortOrder getSortOrder() {
        return sortOrder;
    }
}
