package use_case.search_listings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SearchListingsOutputData {
    private final String keywords;
    private final List<ListingSummaryData> listings;

    /**
     * Creates search results.
     *
     * @param keywords the cleaned-up keywords that were searched for
     * @param listings matching listings in display order
     */
    public SearchListingsOutputData(String keywords, List<ListingSummaryData> listings) {
        this.keywords = keywords;
        this.listings = Collections.unmodifiableList(new ArrayList<>(listings));
    }

    public String getKeywords() {
        return keywords;
    }

    public List<ListingSummaryData> getListings() {
        return listings;
    }
}
