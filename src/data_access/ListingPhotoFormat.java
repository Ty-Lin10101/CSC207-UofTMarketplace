package data_access;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;

final class ListingPhotoFormat {
    private ListingPhotoFormat() {
    }

    static String readContentType(ImageInputStream imageInput) throws IOException {
        if (imageInput == null) {
            throw new IOException("Photo could not be opened.");
        }

        Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
        if (!readers.hasNext()) {
            throw new IOException("Photo is not a supported image.");
        }

        ImageReader reader = readers.next();
        try {
            String format = reader.getFormatName().toLowerCase(Locale.ROOT);
            if (!format.equals("jpeg") && !format.equals("png")) {
                throw new IOException("Choose a JPG or PNG photo.");
            }
            reader.setInput(imageInput, true, true);
            reader.read(0).flush();
            return "image/" + format;
        } finally {
            reader.dispose();
        }
    }
}
