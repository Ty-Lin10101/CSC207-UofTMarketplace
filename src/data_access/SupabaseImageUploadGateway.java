package data_access;

import database.SupabaseRestClient;
import database.SupabaseUserSession;
import use_case.create_listing.ImageUploadGateway;

import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Uploads photos to the seller's folder in the public listing_images bucket. */
public final class SupabaseImageUploadGateway implements ImageUploadGateway {
    private static final String BUCKET = "listing_images";
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final Logger LOGGER = Logger.getLogger(SupabaseImageUploadGateway.class.getName());

    private final SupabaseRestClient client;
    private final SupabaseUserSession session;

    public SupabaseImageUploadGateway(SupabaseRestClient client, SupabaseUserSession session) {
        this.client = client;
        this.session = session;
    }

    @Override
    public List<String> uploadImages(List<String> imagePaths) throws IOException {
        if (imagePaths.isEmpty()) {
            return List.of();
        }
        final String prefix;
        final String token;
        synchronized (session) {
            prefix = sellerFolder();
            token = session.getAccessToken();
        }
        if (prefix == null || token == null) {
            throw new IOException("Sign in to upload listing photos.");
        }

        List<String> paths = new ArrayList<>();
        List<String> urls = new ArrayList<>();
        try {
            for (String imagePath : imagePaths) {
                byte[] content = readPhoto(Path.of(imagePath));
                final String contentType;
                try (MemoryCacheImageInputStream input = new MemoryCacheImageInputStream(
                        new ByteArrayInputStream(content))) {
                    contentType = ListingPhotoFormat.readContentType(input);
                }
                String extension = "image/png".equals(contentType) ? ".png" : ".jpg";
                String path = prefix + UUID.randomUUID() + extension;
                paths.add(path);
                client.uploadStorageObject(BUCKET, path, content, contentType, token);
                urls.add(client.publicStorageUrl(BUCKET, path));
            }
        } catch (IOException | InvalidPathException exception) {
            discardPaths(paths, token);
            throw new IOException("Couldn't store the selected listing photos.", exception);
        }
        return List.copyOf(urls);
    }

    @Override
    public void discardImages(List<String> imageLocations) {
        final String prefix;
        final String token;
        synchronized (session) {
            prefix = sellerFolder();
            token = session.getAccessToken();
        }
        if (prefix == null || token == null) {
            return;
        }

        String urlPrefix = client.publicStorageUrl(BUCKET, prefix);
        List<String> paths = new ArrayList<>();
        for (String location : imageLocations) {
            if (location.startsWith(urlPrefix)) {
                String filename = location.substring(urlPrefix.length());
                if (filename.matches("[a-f0-9-]{36}\\.(jpg|png)")) {
                    paths.add(prefix + filename);
                }
            }
        }
        discardPaths(paths, token);
    }

    private String sellerFolder() {
        return session.userId().map(id -> "listings/" + id + "/").orElse(null);
    }

    private void discardPaths(List<String> paths, String token) {
        if (!paths.isEmpty()) {
            try {
                client.deleteStorageObjects(BUCKET, paths, token);
            } catch (IOException exception) {
                LOGGER.log(Level.WARNING, "Couldn't remove unused listing photos from Supabase.", exception);
            }
        }
    }

    private static byte[] readPhoto(Path path) throws IOException {
        if (!Files.isRegularFile(path)) {
            throw new IOException("Photo is missing or unreadable.");
        }
        try (InputStream file = Files.newInputStream(path)) {
            byte[] content = file.readNBytes(MAX_BYTES + 1);
            if (content.length > MAX_BYTES) {
                throw new IOException("Each photo must be 5 MB or smaller.");
            }
            return content;
        }
    }
}
