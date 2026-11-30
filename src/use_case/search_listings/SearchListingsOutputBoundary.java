package use_case.search_listings;

public interface SearchListingsOutputBoundary {
    /**
     * Shows the search results.
     *
     * @param outputData the results
     */
    void prepareSuccessView(SearchListingsOutputData outputData);

    /**
     * Shows why the search couldn't run, such as an invalid price filter.
     *
     * @param errorMessage the message for the buyer
     */
    void prepareFailView(String errorMessage);
}
