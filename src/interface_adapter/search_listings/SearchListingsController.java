package interface_adapter.search_listings;

import use_case.search_listings.SearchListingsInputBoundary;
import use_case.search_listings.SearchListingsInputData;
import use_case.search_listings.SearchSortOrder;

public class SearchListingsController {
    /** The sort choices to offer, in order. The first is the default. */
    public static final String[] SORT_OPTIONS = sortLabels();

    private final SearchListingsInputBoundary interactor;

    public SearchListingsController(SearchListingsInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Runs a search with everything the buyer entered.
     *
     * @param query the search form contents
     */
    public void execute(SearchQuery query) {
        interactor.execute(new SearchListingsInputData(query.getKeywords(), query.getMinimumPrice(),
                query.getMaximumPrice(), query.getCategory(), query.getCondition(), query.getCampus(),
                query.getSortOrder()));
    }

    private static String[] sortLabels() {
        final SearchSortOrder[] orders = SearchSortOrder.values();
        final String[] labels = new String[orders.length];
        for (int i = 0; i < orders.length; i++) {
            labels[i] = orders[i].toString();
        }
        return labels;
    }

    /** The search form contents, as typed. */
    public static final class SearchQuery {
        private String keywords = "";
        private String minimumPrice = "";
        private String maximumPrice = "";
        private String category = "";
        private String condition = "";
        private String campus = "";
        private SearchSortOrder sortOrder = SearchSortOrder.NEWEST;

        public String getKeywords() {
            return keywords;
        }

        /**
         * Sets the keywords.
         *
         * @param value the keywords
         * @return this query
         */
        public SearchQuery keywords(String value) {
            this.keywords = value;
            return this;
        }

        public String getMinimumPrice() {
            return minimumPrice;
        }

        public String getMaximumPrice() {
            return maximumPrice;
        }

        /**
         * Sets the price range as typed.
         *
         * @param minimum the lowest price, or blank
         * @param maximum the highest price, or blank
         * @return this query
         */
        public SearchQuery priceRange(String minimum, String maximum) {
            this.minimumPrice = minimum;
            this.maximumPrice = maximum;
            return this;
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

        /**
         * Sets the category, condition and campus filters.
         *
         * @param newCategory the category, or blank for any
         * @param newCondition the condition, or blank for any
         * @param newCampus the campus, or blank for any
         * @return this query
         */
        public SearchQuery filters(String newCategory, String newCondition, String newCampus) {
            this.category = newCategory;
            this.condition = newCondition;
            this.campus = newCampus;
            return this;
        }

        public SearchSortOrder getSortOrder() {
            return sortOrder;
        }

        /**
         * Sets the sort order from one of {@link #SORT_OPTIONS}.
         *
         * @param label the chosen option; anything else means newest first
         * @return this query
         */
        public SearchQuery sortOrder(String label) {
            this.sortOrder = SearchSortOrder.NEWEST;
            for (SearchSortOrder order : SearchSortOrder.values()) {
                if (order.toString().equals(label)) {
                    this.sortOrder = order;
                }
            }
            return this;
        }
    }
}
