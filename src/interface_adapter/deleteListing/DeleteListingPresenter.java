package interface_adapter.deleteListing;

import use_case.deleteListing.DeleteListingOutputBoundary;
import use_case.deleteListing.DeleteListingOutputData;

public final class DeleteListingPresenter implements DeleteListingOutputBoundary {
    private final DeleteListingViewModel viewModel;

    public DeleteListingPresenter(DeleteListingViewModel viewModel) {
        if (viewModel == null) {
            throw new IllegalArgumentException("A delete-listing view model is required.");
        }
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(DeleteListingOutputData outputData) {
        viewModel.showDeleted(outputData.getListingId());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.showError(errorMessage);
    }
}
