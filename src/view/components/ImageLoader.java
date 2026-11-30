package view.components;

import java.awt.Component;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.imageio.ImageIO;

/**
 * Loads pictures from files or web addresses and caches them. Web pictures download in the
 * background; the component that asked is repainted when the picture arrives.
 *
 * @author Tony Lin
 */
public final class ImageLoader {
    private static final int CACHE_SIZE = 96;
    private static final int THREADS = 3;
    private static final Map<String, BufferedImage> CACHE = Collections.synchronizedMap(
            new LinkedHashMap<String, BufferedImage>(CACHE_SIZE, 0.75f, true) {
                private static final long serialVersionUID = 1L;

                @Override
                protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) {
                    return size() > CACHE_SIZE;
                }
            });
    private static final Set<String> LOADING = Collections.synchronizedSet(new HashSet<>());
    private static final ExecutorService DOWNLOADS = Executors.newFixedThreadPool(THREADS, runnable -> {
        final Thread thread = new Thread(runnable, "image-download");
        thread.setDaemon(true);
        return thread;
    });

    private ImageLoader() {
    }

    /**
     * Returns a picture if it's ready. Files load straight away; a web picture returns null at
     * first and the component is repainted once it has downloaded.
     *
     * @param location a file path or an http(s) address
     * @param requester repainted when a download finishes
     * @return the picture, or null if there is none or it's still downloading
     */
    public static BufferedImage get(String location, Component requester) {
        if (location == null || location.isBlank()) {
            return null;
        }
        if (CACHE.containsKey(location)) {
            return CACHE.get(location);
        }
        if (!isWebAddress(location)) {
            final BufferedImage image = readFile(location);
            CACHE.put(location, image);
            return image;
        }
        if (LOADING.add(location)) {
            DOWNLOADS.execute(() -> {
                BufferedImage image;
                try {
                    image = ImageIO.read(new URI(location).toURL());
                }
                catch (IOException | URISyntaxException | IllegalArgumentException exception) {
                    image = null;
                }
                CACHE.put(location, image);
                LOADING.remove(location);
                Ui.onEdt(requester::repaint);
            });
        }
        return null;
    }

    private static boolean isWebAddress(String location) {
        final String lower = location.toLowerCase(Locale.ROOT);
        return lower.startsWith("https://") || lower.startsWith("http://");
    }

    private static BufferedImage readFile(String path) {
        try {
            return ImageIO.read(new File(path));
        }
        catch (IOException exception) {
            return null;
        }
    }
}
