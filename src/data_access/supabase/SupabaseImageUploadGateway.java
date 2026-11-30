package data_access.supabase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.imageio.ImageIO;

import use_case.create_listing.ImageUploadGateway;

/**
 * Uploads listing photos to the project's public {@code listing-photos} bucket and returns
 * their public URLs, so every copy of the app can show them.
 *
 * @author Tony Lin
 */
public final class SupabaseImageUploadGateway implements ImageUploadGateway {
    /** The Storage bucket listing photos go in. */
    public static final String BUCKET = "listing-photos";
    private static final Logger LOGGER = Logger.getLogger(SupabaseImageUploadGateway.class.getName());
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final SupabaseClient client;

    public SupabaseImageUploadGateway(SupabaseClient client) {
        this.client = client;
    }

    @Override
    public List<String> uploadImages(List<String> imagePaths) throws IOException {
        final List<String> urls = new ArrayList<>();
        for (String imagePath : imagePaths) {
            final Path source;
            try {
                source = Path.of(imagePath);
            }
            catch (InvalidPathException exception) {
                throw new IOException("Photo is missing or unreadable.", exception);
            }
            if (!Files.isRegularFile(source) || !Files.isReadable(source)) {
                throw new IOException("Photo is missing or unreadable.");
            }
            if (Files.size(source) > MAX_BYTES) {
                throw new IOException("Each photo must be 5 MB or smaller.");
            }
            final String contentType = contentType(source);
            final byte[] content = Files.readAllBytes(source);
            if (ImageIO.read(new ByteArrayInputStream(content)) == null) {
                throw new IOException("Photo is not a readable JPG or PNG image.");
            }
            final String extension;
            if ("image/png".equals(contentType)) {
                extension = ".png";
            }
            else {
                extension = ".jpg";
            }
            urls.add(client.upload(BUCKET, "listings/" + UUID.randomUUID() + extension, content, contentType));
        }
        return List.copyOf(urls);
    }

    @Override
    public void discardImages(List<String> imageLocations) {
        // The public key can upload but not delete, so photos from a failed publish stay in the
        // bucket. They aren't linked from any listing; remove them from the Supabase dashboard.
        if (!imageLocations.isEmpty()) {
            LOGGER.log(Level.INFO, "{0} uploaded photo(s) were not used by a listing.", imageLocations.size());
        }
    }

    private static String contentType(Path source) throws IOException {
        final String name = source.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".png")) {
            return "image/png";
        }
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        throw new IOException("Only JPG and PNG photos can be uploaded.");
    }
}
