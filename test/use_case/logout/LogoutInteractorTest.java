package use_case.logout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import data_access.InMemoryMarketplaceDataAccessObject;

class LogoutInteractorTest {
    @Test
    void logoutClearsTheSession() {
        final InMemoryMarketplaceDataAccessObject store = new InMemoryMarketplaceDataAccessObject();
        store.setCurrentUsername("Tony");
        final String[] presented = new String[1];
        new LogoutInteractor(store, username -> presented[0] = username).execute();
        assertNull(store.getCurrentUsername());
        assertEquals("tony", presented[0]);
    }
}
