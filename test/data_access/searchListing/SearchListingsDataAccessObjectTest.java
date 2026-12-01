package data_access.searchListing;

import Entities.Listing;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import database.SupabaseRestClient;
import database.SupabaseTable;
import org.junit.jupiter.api.Test;
import use_case.searchListings.SearchListingFilters;
import use_case.searchListings.searchListingInputData;
import use_case.searchListings.searchListingOutputData;
import use_case.searchListings.searchListingsInteractor;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

final class SearchListingsDataAccessObjectTest {
    @Test
    void mapsListingRowsAndFiltersKeywordsAndFields() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicInteger requests = new AtomicInteger();
        server.createContext("/rest/v1/listings", exchange -> {
            requests.incrementAndGet();
            assertEquals("select=*",
                    URLDecoder.decode(exchange.getRequestURI().getRawQuery(), StandardCharsets.UTF_8));
            respond(exchange, 200, "["
                    + "{\"id\":10,\"name\":\"Physics Textbook\","
                    + "\"description\":\"Lightly used edition\",\"price\":25.5,"
                    + "\"condition\":\"Good\",\"categories\":[\"Books\"],"
                    + "\"campus\":\"St. George\",\"status\":\"active\","
                    + "\"main_image\":\"cover.jpg\","
                    + "\"image_gallery\":[\"cover.jpg\",\"inside.jpg\"],"
                    + "\"time_posted\":\"2026-01-02T03:04:05Z\"},"
                    + "{\"id\":11,\"title\":\"Calculus Notes\","
                    + "\"description\":\"Lecture notes\",\"price\":5,"
                    + "\"condition\":\"Fair\",\"category\":\"Books\","
                    + "\"campus\":\"Scarborough\",\"status\":\"pending\"}"
                    + "]");
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort();
            searchListingsDataAccessObject dao = new searchListingsDataAccessObject(
                    new SupabaseTable(new SupabaseRestClient(url, "mock-key"), "listings"));

            java.util.ArrayList<Listing> matches = dao.findListingsByKeyword("physics");
            assertEquals(1, matches.size());
            Listing listing = matches.get(0);
            assertEquals(10, listing.getId());
            assertEquals("Physics Textbook", listing.getName());
            assertEquals(25.5, listing.getPrice());
            assertEquals(Listing.Status.Active, listing.getStatus());
            assertEquals(List.of("Books"), listing.getCategories());
            assertEquals(List.of("cover.jpg", "inside.jpg"), listing.getImageGallery());
            assertEquals("cover.jpg", listing.getMainImage());
            assertEquals(2026, listing.getTimePosted().getYear());
            assertEquals(2, dao.findListingsByKeyword("physics calculus").size());

            searchListingsInteractor interactor = new searchListingsInteractor(dao, output -> { });
            searchListingOutputData filtered = interactor.execute(new searchListingInputData("physics",
                    new SearchListingFilters(20.0, 30.0, "books", "good", "st. george")));
            assertEquals(1, filtered.getListings().size());
            assertEquals(10, filtered.getListings().get(0).getId());
            assertEquals(3, requests.get());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsMalformedListingResponse() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/rest/v1/listings", exchange -> respond(exchange, 200, "{not-json}"));
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort();
            searchListingsDataAccessObject dao = new searchListingsDataAccessObject(
                    new SupabaseTable(new SupabaseRestClient(url, "mock-key"), "listings"));
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                    () -> dao.findListingsByKeyword(""));
        }
        finally {
            server.stop(0);
        }
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
