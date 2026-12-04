package interface_adapter.view_profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import use_case.view_profile.ViewProfileOutputBoundary;
import use_case.view_profile.ViewProfileOutputData;

/**
 * Presenter for Use Case 3, View Profile.
 *
 * @author Tony Lin
 */
public class ViewProfilePresenter implements ViewProfileOutputBoundary {
    private final ProfileViewModel viewModel;

    public ViewProfilePresenter(ProfileViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(ViewProfileOutputData outputData) {
        final ProfileState state = new ProfileState();
        state.setUsername(outputData.getUsername());
        state.setDisplayName(outputData.getDisplayName());
        state.setProfileImage(outputData.getProfileImage());
        state.setBio(outputData.getBio());
        state.setCampus(outputData.getCampus());
        if (outputData.getRating() == 0) {
            state.setRating("No ratings yet");
        }
        else {
            state.setRating(String.format(Locale.CANADA, "Rating: %.1f / 5", outputData.getRating()));
        }
        final List<ProfileState.ListingRow> listings = new ArrayList<>();
        for (ViewProfileOutputData.ListingSummary listing : outputData.getActiveListings()) {
            listings.add(new ProfileState.ListingRow(listing.getId(), listing.getTitle(),
                    String.format(Locale.CANADA, "$%.2f", listing.getPrice())));
        }
        state.setListings(listings);
        state.setReviews(outputData.getReviews());
        state.setOwnProfile(outputData.isOwnProfile());
        state.setEditing(false);
        viewModel.setState(state);
        viewModel.firePropertyChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.getState().setMessage(errorMessage);
        viewModel.fireError();
    }
}
