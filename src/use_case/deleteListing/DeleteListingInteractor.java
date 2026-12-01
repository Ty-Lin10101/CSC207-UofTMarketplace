package use_case.deleteListing;

import java.io.IOException;

import use_case.CurrentUserDataAccessInterface;

public final class DeleteListingInteractor implements DeleteListingInputBoundary {
    private final DeleteListingDataAccessInterface dataAccess;
    private final CurrentUserDataAccessInterface currentUser;
    private final DeleteListingOutputBoundary presenter;

    public DeleteListingInteractor(DeleteListingDataAccessInterface dataAccess,
                                   CurrentUserDataAccessInterface currentUser,
                                   DeleteListingOutputBoundary presenter) {
        if (dataAccess == null || currentUser == null || presenter == null) {
            throw new IllegalArgumentException("Delete-listing dependencies are required.");
        }
        this.dataAccess = dataAccess;
        this.currentUser = currentUser;
        this.presenter = presenter;
    }

    @Override
    public void execute(DeleteListingInputData inputData) {
        if (inputData == null || inputData.getListingId() <= 0) {
            presenter.prepareFailView("Select a valid listing to delete.");
            return;
        }
        String username = currentUser.getCurrentUsername();
        if (username == null || username.isBlank()) {
            presenter.prepareFailView("Sign in to delete your listing.");
            return;
        }
        try {
            if (dataAccess.deleteListing(inputData.getListingId())) {
                presenter.prepareSuccessView(new DeleteListingOutputData(inputData.getListingId()));
            } else {
                presenter.prepareFailView("This listing is unavailable or you do not own it.");
            }
        } catch (IOException exception) {
            presenter.prepareFailView("Couldn't delete the listing. Please try again.");
        }
    }
}
