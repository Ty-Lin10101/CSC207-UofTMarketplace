package use_case.search_listings;

public interface SearchListingsInputBoundary {
    /**
     * Searches active listings and sends the results to the presenter.
     *
     * @param inputData the keywords, filters and sort order
     */
    void execute(SearchListingsInputData inputData);
}
