package data_access;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import use_case.create_listing.CreateListingInputData;
import use_case.listing_drafts.ListingDraft;
import use_case.listing_drafts.ListingDraftStore;

/** Each draft has its own file. Saving one form never rewrites another seller's drafts. */
public final class LocalListingDraftStore implements ListingDraftStore {
    private final Path root;

    public LocalListingDraftStore(Path root) {
        this.root = root;
    }

    private Path folder(String seller) {
        return root.resolve(UUID.nameUUIDFromBytes(seller.getBytes(StandardCharsets.UTF_8)).toString());
    }

    @Override
    public List<ListingDraft> list(String seller) throws IOException {
        List<ListingDraft> drafts = new ArrayList<>();
        Path directory = folder(seller);
        if (Files.notExists(directory)) {
            return drafts;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory, "*.draft")) {
            for (Path file : files) {
                Properties fields = new Properties();
                try (InputStream in = Files.newInputStream(file)) {
                    fields.loadFromXML(in);
                }
                List<String> photos = new ArrayList<>();
                while (fields.containsKey("photo." + photos.size())) {
                    photos.add(fields.getProperty("photo." + photos.size()));
                }
                String name = file.getFileName().toString();
                UUID id = UUID.fromString(name.substring(0, name.length() - ".draft".length()));
                CreateListingInputData form = new CreateListingInputData(fields.getProperty("title", ""),
                        fields.getProperty("description", ""), fields.getProperty("price", ""),
                        fields.getProperty("category", ""), fields.getProperty("condition", ""),
                        fields.getProperty("campus", ""), photos);
                drafts.add(new ListingDraft(id, form));
            }
        }
        catch (IllegalArgumentException exception) {
            throw new IOException("Couldn't read the saved draft.", exception);
        }
        drafts.sort(Comparator.comparing(ListingDraft::toString, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ListingDraft::getId));
        return drafts;
    }

    @Override
    public void save(String seller, ListingDraft draft) throws IOException {
        CreateListingInputData form = draft.getForm();
        Properties fields = new Properties();
        fields.setProperty("title", form.getTitle());
        fields.setProperty("description", form.getDescription());
        fields.setProperty("price", form.getPrice());
        fields.setProperty("category", form.getCategory());
        fields.setProperty("condition", form.getCondition());
        fields.setProperty("campus", form.getCampus());
        for (int i = 0; i < form.getImagePaths().size(); i++) {
            fields.setProperty("photo." + i, form.getImagePaths().get(i));
        }
        Path directory = Files.createDirectories(folder(seller));
        Path temporary = Files.createTempFile(directory, "save-", ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(temporary)) {
                fields.storeToXML(out, null, StandardCharsets.UTF_8);
            }
            Files.move(temporary, directory.resolve(draft.getId() + ".draft"),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        }
        finally {
            Files.deleteIfExists(temporary);
        }
    }

    @Override
    public void remove(String seller, UUID id) throws IOException {
        Files.deleteIfExists(folder(seller).resolve(id + ".draft"));
    }
}
