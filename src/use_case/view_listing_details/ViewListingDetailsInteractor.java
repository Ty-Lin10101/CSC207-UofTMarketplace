package use_case.view_listing_details;

import java.util.ArrayList;
import java.util.List;

import entity.Listing;
import entity.User;
import use_case.DataAccessException;

public class ViewListingDetailsInteractor implements ViewListingDetailsInputBoundary {
    private final ViewListingDetailsDataAccessInterface dataAccess;
    private final ViewListingDetailsOutputBoundary presenter;

    public ViewListingDetailsInteractor(ViewListingDetailsDataAccessInterface dataAccess,
                                        ViewListingDetailsOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(ViewListingDetailsInputData inputData) {
        try {
            run(inputData);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView(DataAccessException.USER_MESSAGE);
        }
    }

    private void run(ViewListingDetailsInputData inputData) {
        final Listing listing = dataAccess.getListingById(inputData.getListingId());
        if (listing == null) {
            presenter.prepareFailView("This listing is no longer available.");
            return;
        }

        // Put the main photo first so the page can show the gallery in order.
        final List<String> gallery = new ArrayList<>(listing.getImageGallery());
        final String mainImage = listing.getMainImage();
        if (mainImage != null && gallery.remove(mainImage)) {
            gallery.add(0, mainImage);
        }

        final ViewListingDetailsOutputData.ListingFields fields = new ViewListingDetailsOutputData.ListingFields(
                listing.getId(), listing.getName(), listing.getDescription(), listing.getPrice(),
                listing.getCondition(), listing.getCategories(), listing.getCampus(),
                listing.getStatus().name(), listing.getTimePosted(), gallery);
        presenter.prepareSuccessView(new ViewListingDetailsOutputData(
                fields, sellerData(listing.getSeller()), dataAccess.isBookmarkedByCurrentUser(listing.getId())));
    }

    private static ViewListingDetailsOutputData.SellerData sellerData(User seller) {
        if (seller == null) {
            return new ViewListingDetailsOutputData.SellerData("Unknown seller", null, 0.0f, 0);
        }
        final String firstName = textOrEmpty(seller.getFirstName());
        final String lastName = textOrEmpty(seller.getLastName());
        String name = (firstName + " " + lastName).trim();
        if (name.isEmpty()) {
            name = textOrEmpty(seller.getUsername());
        }
        return new ViewListingDetailsOutputData.SellerData(
                name, seller.getUsername(), seller.getUserRating(), seller.getReviews().size());
    }

    private static String textOrEmpty(String value) {
        if (value == null) {
            return "";
        }
        return value;
    }
}
