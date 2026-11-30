package interface_adapter.view_listing_details;

import java.time.LocalDateTime;
import java.util.Locale;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNames;
import interface_adapter.shared.DisplayFormat;
import use_case.view_listing_details.ViewListingDetailsOutputBoundary;
import use_case.view_listing_details.ViewListingDetailsOutputData;

public class ViewListingDetailsPresenter implements ViewListingDetailsOutputBoundary {
    private final ViewListingDetailsViewModel viewModel;
    private final ViewManagerModel viewManagerModel;

    public ViewListingDetailsPresenter(ViewListingDetailsViewModel viewModel, ViewManagerModel viewManagerModel) {
        this.viewModel = viewModel;
        this.viewManagerModel = viewManagerModel;
    }

    @Override
    public void prepareSuccessView(ViewListingDetailsOutputData data) {
        String category = "";
        if (!data.getCategories().isEmpty()) {
            category = data.getCategories().get(0);
        }
        final String rating;
        if (data.getSellerReviewCount() == 0) {
            rating = "No reviews yet";
        }
        else {
            final String reviews;
            if (data.getSellerReviewCount() == 1) {
                reviews = "1 review";
            }
            else {
                reviews = data.getSellerReviewCount() + " reviews";
            }
            rating = String.format(Locale.CANADA, "%.1f  \u00b7  %s", data.getSellerRating(), reviews);
        }
        final String status = data.getStatus().charAt(0) + data.getStatus().substring(1).toLowerCase(Locale.ROOT);

        viewModel.showListing(new ViewListingDetailsViewModel.Details()
                .listing(data.getId(), data.getTitle(), data.getDescription(), DisplayFormat.price(data.getPrice()))
                .facts(data.getCondition(), category, data.getCampus(), status,
                        DisplayFormat.timeAgo(data.getTimePosted(), LocalDateTime.now()))
                .seller(data.getSellerName(), data.getSellerUsername(), rating)
                .media(data.getImageGallery(), data.isBookmarked()));
        viewManagerModel.setActiveView(ViewNames.LISTING_DETAILS);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.showError(errorMessage);
        viewManagerModel.setActiveView(ViewNames.LISTING_DETAILS);
    }
}
