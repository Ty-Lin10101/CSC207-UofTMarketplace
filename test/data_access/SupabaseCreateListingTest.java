package data_access;

import Entities.User;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import data_access.supabase.Json;
import database.SupabaseRestClient;
import database.SupabaseUserSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.create_listing.CreateListingInputData;
import use_case.create_listing.CreateListingInteractor;
import use_case.create_listing.CreateListingOutputBoundary;
import use_case.create_listing.CreateListingOutputData;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseCreateListingTest {
    private static final String SELLER_ID = "68d2e6d5-a0a4-4bac-9a60-ef411a2058b4";
    private static final String OBJECT_ROOT = "/storage/v1/object/listing_images";
    private static final String PUBLIC_ROOT = "/storage/v1/object/public/listing_images";
    private static final String LISTINGS = "/rest/v1/listings";
    private static final String LISTING_IMAGES = "/rest/v1/listing_images";
    private final List<Request> requests = new CopyOnWriteArrayList<>();
    private final User seller = new User();
    private final Result result = new Result();
    private HttpServer server;
    private String baseUrl;
    private CreateListingInteractor interactor;
    private int listingInsertStatus = 201;
    private int failUploadNumber;
    private int failPhotoInsertNumber;
    private int photoInsertCount;
    private boolean denyListingDelete;

    @TempDir Path tempDirectory;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();

        SupabaseRestClient client = new SupabaseRestClient(baseUrl, "test-key");
        SupabaseUserSession session = client.createUserSession();
        session.signIn("seller@utoronto.ca", "test-password");
        seller.setUsername("seller");
        seller.setCampus("Mississauga");
        session.setCurrentUser(seller);
        interactor = new CreateListingInteractor(new SupabaseCreateListingDataAccessObject(client, session),
                new SupabaseImageUploadGateway(client, session), result);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void publishesWithOrderedPublicPhotoUrlsAndDatabaseId() throws IOException {
        publish(List.of(photo("first.png"), photo("second.png")));

        assertNull(result.error);
        assertEquals(42, result.listing.getListingId());
        assertEquals(42, seller.getListings().get(0).getId());
        assertEquals(5, requests.size());
        List<String> urls = List.of(publicUrl(requests.get(0)), publicUrl(requests.get(1)));
        assertEquals(urls, result.listing.getPhotos());
        Request publication = requests.get(2);
        assertEquals(LISTINGS, publication.path);
        assertEquals("POST", publication.method);
        Map<?, ?> values = (Map<?, ?>) Json.parse(publication.body);
        assertEquals("Desk", values.get("name"));
        assertEquals(List.of("Furniture"), values.get("categories"));
        assertFalse(values.containsKey("status"));
        assertEquals(SELLER_ID, values.get("seller_id"));
        assertEquals("Mississauga", values.get("campus"));
        assertEquals("Mississauga", result.listing.getCampus());
        Instant.parse((String) values.get("time_posted"));
        assertPhotoRow(requests.get(3), urls.get(0), true);
        assertPhotoRow(requests.get(4), urls.get(1), false);
        assertTrue(requests.stream().allMatch(request -> "Bearer seller-token".equals(request.authorization)));
        assertEquals("image/png", requests.get(0).contentType);
    }

    @Test
    void publishesWithoutCallingStorageWhenNoPhotosAreSelected() {
        publish(List.of());

        assertNull(result.error);
        assertEquals(List.of(), result.listing.getPhotos());
        assertEquals(1, requests.size());
        assertEquals(LISTINGS, requests.get(0).path);
    }

    @Test
    void asksSellerToSetProfileCampusBeforeUploading() throws IOException {
        seller.setCampus(" ");
        publish(List.of(photo("desk.png")));

        assertEquals("Set your campus in My profile before publishing.", result.error);
        assertNull(result.listing);
        assertTrue(requests.isEmpty());
    }

    @Test
    void discardsUploadedPhotosAfterAConfirmedDatabaseRejection() throws IOException {
        listingInsertStatus = 403;
        publish(List.of(photo("desk.png")));

        assertEquals("Couldn't save the listing. Please try again.", result.error);
        assertNull(result.listing);
        assertTrue(seller.getListings().isEmpty());
        assertEquals(3, requests.size());
        assertCleanup(requests.get(2), List.of(objectPath(requests.get(0))));
    }

    @Test
    void rollsBackPartialUploadAndSkipsTheDatabase() throws IOException {
        failUploadNumber = 2;
        publish(List.of(photo("first.png"), photo("second.png")));

        assertTrue(result.error.startsWith("Couldn't upload photos."));
        assertNull(result.listing);
        assertEquals(3, requests.size());
        assertCleanup(requests.get(2), List.of(objectPath(requests.get(0)), objectPath(requests.get(1))));
    }

    @Test
    void retainsPhotosWhenPublicationMayHaveCompleted() throws IOException {
        listingInsertStatus = 503;
        publish(List.of(photo("desk.png")));

        assertTrue(result.error.startsWith("Couldn't confirm publication."));
        assertNull(result.listing);
        assertEquals(2, requests.size());
        assertEquals(LISTINGS, requests.get(1).path);
    }

    @Test
    void removesTheNewListingAndUploadsWhenTheSecondPhotoRowFails() throws IOException {
        failPhotoInsertNumber = 2;
        publish(List.of(photo("first.png"), photo("second.png")));

        assertEquals("Couldn't save the listing. Please try again.", result.error);
        assertNull(result.listing);
        assertTrue(seller.getListings().isEmpty());
        assertEquals(7, requests.size());
        assertListingDelete(requests.get(5));
        assertCleanup(requests.get(6), List.of(objectPath(requests.get(0)), objectPath(requests.get(1))));
    }

    @Test
    void retainsTheUploadedFileWhenTheListingDeleteAffectsNoRows() throws IOException {
        failPhotoInsertNumber = 1;
        denyListingDelete = true;
        publish(List.of(photo("desk.png")));

        assertTrue(result.error.startsWith("Couldn't confirm publication."));
        assertNull(result.listing);
        assertTrue(seller.getListings().isEmpty());
        assertEquals(4, requests.size());
        assertListingDelete(requests.get(3));
    }

    private void publish(List<String> photos) {
        interactor.execute(new CreateListingInputData("Desk", "Wooden desk", "25.50",
                "Furniture", "Used", photos));
    }

    private String photo(String name) throws IOException {
        Path path = tempDirectory.resolve(name);
        ImageIO.write(new BufferedImage(3, 3, BufferedImage.TYPE_INT_RGB), "png", path.toFile());
        return path.toString();
    }

    private String publicUrl(Request upload) {
        return baseUrl + PUBLIC_ROOT + "/" + objectPath(upload);
    }

    private static String objectPath(Request upload) {
        String prefix = OBJECT_ROOT + "/listings/" + SELLER_ID + "/";
        assertTrue(upload.path.startsWith(prefix));
        assertEquals("POST", upload.method);
        return upload.path.substring(OBJECT_ROOT.length() + 1);
    }

    private static void assertCleanup(Request request, List<String> paths) {
        assertEquals(OBJECT_ROOT, request.path);
        assertEquals("DELETE", request.method);
        assertEquals("Bearer seller-token", request.authorization);
        assertEquals(Map.of("prefixes", paths), Json.parse(request.body));
    }

    private static void assertPhotoRow(Request request, String url, boolean main) {
        assertEquals(LISTING_IMAGES, request.path);
        assertEquals("POST", request.method);
        Map<?, ?> values = (Map<?, ?>) Json.parse(request.body);
        assertEquals(42, ((Number) values.get("listing_id")).intValue());
        assertEquals(url, values.get("storage_path"));
        assertEquals(main, values.get("is_main"));
    }

    private static void assertListingDelete(Request request) {
        assertEquals(LISTINGS, request.path);
        assertEquals("DELETE", request.method);
        assertEquals("Bearer seller-token", request.authorization);
        assertTrue(request.query.contains("id=eq.42"));
        assertTrue(request.query.contains("seller_id=eq." + SELLER_ID));
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            Request request = new Request(exchange);
            if (request.path.equals("/auth/v1/token")) {
                respond(exchange, 200, "{\"access_token\":\"seller-token\",\"user\":{\"id\":\"" + SELLER_ID + "\"}}");
                return;
            }
            requests.add(request);
            if (request.path.equals(LISTINGS) && request.method.equals("POST")) {
                respond(exchange, listingInsertStatus, listingInsertStatus == 201 ? "[{\"id\":42}]" : "{}");
            } else if (request.path.equals(LISTINGS) && request.method.equals("DELETE")) {
                respond(exchange, 200, denyListingDelete ? "[]" : "[{\"id\":42}]");
            } else if (request.path.equals(LISTING_IMAGES) && request.method.equals("POST")) {
                photoInsertCount++;
                if (photoInsertCount == failPhotoInsertNumber) {
                    respond(exchange, 403, "{}");
                } else {
                    respond(exchange, 201, "[" + request.body + "]");
                }
            } else if (request.path.startsWith(OBJECT_ROOT + "/") && request.method.equals("POST")) {
                respond(exchange, requests.size() == failUploadNumber ? 400 : 200, "{}");
            } else if (request.path.equals(OBJECT_ROOT) && request.method.equals("DELETE")) {
                respond(exchange, 200, "[]");
            } else {
                respond(exchange, 404, "{}");
            }
        } finally {
            exchange.close();
        }
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private static final class Request {
        private final String method;
        private final String path;
        private final String query;
        private final String authorization;
        private final String contentType;
        private final String body;

        private Request(HttpExchange exchange) throws IOException {
            method = exchange.getRequestMethod();
            path = exchange.getRequestURI().getPath();
            query = exchange.getRequestURI().getQuery();
            authorization = exchange.getRequestHeaders().getFirst("Authorization");
            contentType = exchange.getRequestHeaders().getFirst("Content-Type");
            body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static final class Result implements CreateListingOutputBoundary {
        private CreateListingOutputData listing;
        private String error;

        @Override
        public void prepareSuccessView(CreateListingOutputData outputData) {
            listing = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
