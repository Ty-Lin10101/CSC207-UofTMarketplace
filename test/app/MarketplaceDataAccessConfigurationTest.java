package app;

import Entities.User;
import Entities.UserBuilder;
import data_access.InMemoryMarketplaceDataAccessObject;
import org.junit.jupiter.api.Test;
import use_case.searchListings.searchListingDataAccessInterface;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertSame;

final class MarketplaceDataAccessConfigurationTest {
    @Test
    void allowsUseCasesToReceiveIndependentDataAccessImplementations() {
        User seller = new UserBuilder().username("demo-seller").build();
        InMemoryMarketplaceDataAccessObject createStore = new InMemoryMarketplaceDataAccessObject(seller);
        searchListingDataAccessInterface searchDao = keyword -> new ArrayList<>();

        MarketplaceDataAccessConfiguration configuration =
                MarketplaceDataAccessConfiguration.using(createStore, searchDao);

        assertSame(createStore, configuration.createListingDataAccess());
        assertSame(searchDao, configuration.searchListingDataAccess());
    }

    @Test
    void sharesOneInMemoryStoreBetweenCreateAndSearch() {
        User seller = new UserBuilder().username("demo-seller").build();
        MarketplaceDataAccessConfiguration configuration = MarketplaceDataAccessConfiguration.inMemory(seller);

        assertSame(configuration.createListingDataAccess(), configuration.searchListingDataAccess());
    }
}
