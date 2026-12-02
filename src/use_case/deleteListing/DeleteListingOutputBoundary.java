package use_case.deleteListing;

public interface DeleteListingOutputBoundary {
    void prepareSuccessView(DeleteListingOutputData outputData);

    void prepareFailView(String errorMessage);
}
