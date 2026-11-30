package use_case.search_listings;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import entity.Listing;
import use_case.DataAccessException;

/**
 * Searches active listings. A listing matches only if it contains every keyword,
 * so "red chair" finds red chairs rather than everything red or every chair.
 */
public class SearchListingsInteractor implements SearchListingsInputBoundary {
    private final SearchListingsDataAccessInterface listingDataAccess;
    private final SearchListingsOutputBoundary searchPresenter;

    public SearchListingsInteractor(SearchListingsDataAccessInterface listingDataAccess,
                                    SearchListingsOutputBoundary searchPresenter) {
        this.listingDataAccess = listingDataAccess;
        this.searchPresenter = searchPresenter;
    }

    @Override
    public void execute(SearchListingsInputData inputData) {
        try {
            run(inputData);
        }
        catch (DataAccessException exception) {
            searchPresenter.prepareFailView(DataAccessException.USER_MESSAGE);
        }
    }

    private void run(SearchListingsInputData inputData) {
        final SearchListingFilters filters;
        try {
            filters = new SearchListingFilters(
                    parsePrice(inputData.getMinimumPrice(), "Minimum price"),
                    parsePrice(inputData.getMaximumPrice(), "Maximum price"),
                    inputData.getCategory(), inputData.getCondition(), inputData.getCampus());
        }
        catch (IllegalArgumentException exception) {
            searchPresenter.prepareFailView(exception.getMessage());
            return;
        }

        final String keywords = clean(inputData.getKeywords());
        final List<Listing> matches = findListingsWithAllKeywords(keywords);

        final List<Listing> results = new ArrayList<>();
        for (Listing listing : matches) {
            if (listing.getStatus() == Listing.Status.Active && matchesFilters(listing, filters)) {
                results.add(listing);
            }
        }
        results.sort(comparatorFor(inputData.getSortOrder()));

        final List<ListingSummaryData> summaries = new ArrayList<>();
        for (Listing listing : results) {
            summaries.add(toSummary(listing));
        }
        searchPresenter.prepareSuccessView(new SearchListingsOutputData(keywords, summaries));
    }

    private List<Listing> findListingsWithAllKeywords(String keywords) {
        if (keywords.isEmpty()) {
            return listingDataAccess.findListingsByKeyword("");
        }
        // Keyed by ID so the same listing returned for several words counts once.
        Map<Integer, Listing> matches = null;
        for (String keyword : keywords.split(" ")) {
            final Map<Integer, Listing> found = new LinkedHashMap<>();
            for (Listing listing : listingDataAccess.findListingsByKeyword(keyword)) {
                if (matches == null || matches.containsKey(listing.getId())) {
                    found.put(listing.getId(), listing);
                }
            }
            matches = found;
        }
        return new ArrayList<>(matches.values());
    }

    private static Comparator<Listing> comparatorFor(SearchSortOrder sortOrder) {
        final Comparator<Listing> newestFirst = Comparator.comparing(
                SearchListingsInteractor::postedTime, Comparator.reverseOrder());
        final Comparator<Listing> result;
        switch (sortOrder) {
            case PRICE_LOW_TO_HIGH:
                result = Comparator.comparingDouble(Listing::getPrice).thenComparing(newestFirst);
                break;
            case PRICE_HIGH_TO_LOW:
                result = Comparator.comparingDouble(Listing::getPrice).reversed().thenComparing(newestFirst);
                break;
            default:
                result = newestFirst;
                break;
        }
        return result;
    }

    private static LocalDateTime postedTime(Listing listing) {
        if (listing.getTimePosted() == null) {
            return LocalDateTime.MIN;
        }
        return listing.getTimePosted();
    }

    private static Double parsePrice(String text, String fieldName) {
        final String value = clean(text).replace("$", "");
        if (value.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(value);
        }
        catch (NumberFormatException exception) {
            throw new IllegalArgumentException(fieldName + " must be a number, like 25 or 12.50.");
        }
    }

    private static String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.trim().replaceAll("\\s+", " ");
    }

    private static ListingSummaryData toSummary(Listing listing) {
        String category = "";
        if (listing.getCategories() != null && !listing.getCategories().isEmpty()) {
            category = listing.getCategories().get(0);
        }
        return new ListingSummaryData(listing.getId(), listing.getName(), listing.getPrice(), category,
                listing.getCondition(), listing.getCampus(), listing.getMainImage(), listing.getTimePosted());
    }

    private boolean matchesFilters(Listing listing, SearchListingFilters filters) {
        final Double minimumPrice = filters.getMinimumPrice();
        final Double maximumPrice = filters.getMaximumPrice();
        boolean matches = true;
        if (minimumPrice != null && listing.getPrice() < minimumPrice) {
            matches = false;
        }
        else if (maximumPrice != null && listing.getPrice() > maximumPrice) {
            matches = false;
        }
        else if (filters.getCategory() != null
                && !containsIgnoreCase(listing.getCategories(), filters.getCategory())) {
            matches = false;
        }
        else if (filters.getCondition() != null
                && !equalsIgnoreCase(listing.getCondition(), filters.getCondition())) {
            matches = false;
        }
        else if (filters.getCampus() != null && !equalsIgnoreCase(listing.getCampus(), filters.getCampus())) {
            matches = false;
        }
        return matches;
    }

    private boolean containsIgnoreCase(List<String> values, String expected) {
        if (values == null) {
            return false;
        }
        for (String value : values) {
            if (equalsIgnoreCase(value, expected)) {
                return true;
            }
        }
        return false;
    }

    private boolean equalsIgnoreCase(String value, String expected) {
        return value != null && value.trim().equalsIgnoreCase(expected);
    }
}
