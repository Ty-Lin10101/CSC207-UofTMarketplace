package data_access.supabase;

import database.SupabaseRestClient;
import database.SupabaseTable;
import database.SupabaseTableOperations;
import use_case.create_listing.CreateListingInputData;
import use_case.listing_drafts.ListingDraft;
import use_case.listing_drafts.ListingDraftStore;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Stores listing fields on Supabase and keeps draft attachments on the seller's device. */
public final class SupabaseListingDraftStore implements ListingDraftStore {
    private static final Logger LOGGER = Logger.getLogger(SupabaseListingDraftStore.class.getName());
    private static final String COLUMNS = "id,seller_id,name,description,price,condition,categories";
    private static final int PAGE_SIZE = 100;
    private static final BigDecimal MAX_DRAFT_PRICE = new BigDecimal("99999999.99");
    private static final Pattern CHECK_CONSTRAINT = Pattern.compile(
            "violates check constraint \"([a-zA-Z_][a-zA-Z0-9_]{0,62})\"");
    private static final String SAVE_UNCONFIRMED = "Couldn’t confirm the save. Check Drafts before retrying.";

    private final SupabaseTable drafts;
    private final Supplier<MarketplaceSession> session;
    private final Supplier<String> campus;
    private final ListingDraftStore localDrafts;

    public SupabaseListingDraftStore(SupabaseTableOperations operations, Supplier<MarketplaceSession> session,
                                      Supplier<String> campus, ListingDraftStore localDrafts) {
        this.drafts = new SupabaseTable(operations, "listing_drafts");
        this.session = session;
        this.campus = campus;
        this.localDrafts = localDrafts;
    }

    @Override
    public List<ListingDraft> list(String seller) throws IOException {
        MarketplaceSession account = requireAccount(seller);
        Map<UUID, CreateListingInputData> localFields = new HashMap<>();
        for (ListingDraft local : localDrafts.list(account.getProfileId())) {
            localFields.put(local.getId(), local.getForm());
        }

        // The username directory may contain drafts saved by an older version.
        List<ListingDraft> result = new ArrayList<>(localDrafts.list(seller));
        Map<String, String> query = new HashMap<>(Map.of("select", COLUMNS,
                "seller_id", "eq." + account.getProfileId(), "order", "id.asc",
                "limit", Integer.toString(PAGE_SIZE)));
        int lastId = 0;
        List<Map<?, ?>> page;
        do {
            page = rows(drafts.select(query, account.getAccessToken()));
            for (Map<?, ?> row : page) {
                int id = ownedId(row, account);
                if (id <= lastId) {
                    throw new IOException("Supabase returned draft rows out of order.");
                }
                lastId = id;
                UUID key = remoteKey(id);
                result.add(new ListingDraft(key, form(row, localFields.get(key))));
            }
            query.put("id", "gt." + lastId);
        } while (page.size() == PAGE_SIZE);
        result.sort(Comparator.comparing(ListingDraft::toString, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ListingDraft::getId));
        return result;
    }

    @Override
    public UUID save(String seller, ListingDraft draft) throws IOException {
        MarketplaceSession account = requireAccount(seller);
        CreateListingInputData form = draft.getForm();
        BigDecimal price = numericPrice(form.getPrice());
        if (price != null && price.compareTo(MAX_DRAFT_PRICE) > 0) {
            throw new SaveFailure("Enter a draft price of $99,999,999.99 or less, or leave it blank.", null);
        }
        String category = text(form.getCategory());
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("name", text(form.getTitle()));
        values.put("description", text(form.getDescription()));
        values.put("price", price == null ? "NaN" : price);
        values.put("condition", text(form.getCondition()));
        values.put("categories", category.isBlank() ? List.of() : List.of(category));
        values.put("campus", campus.get());

        int existingId = remoteId(draft.getId());
        int id = saveRow(account, existingId, values);

        UUID key = remoteKey(id);
        try {
            rememberLocalFields(account, key, form, price);
            if (existingId == 0) {
                localDrafts.remove(seller, draft.getId());
            }
        } catch (IOException exception) {
            // The remote row is already saved. Returning a failure here would invite a duplicate insert.
            LOGGER.log(Level.WARNING, "The draft was saved, but its local attachments could not be synchronized.", exception);
        }
        return key;
    }

    @Override
    public void remove(String seller, UUID id) throws IOException {
        MarketplaceSession account = requireAccount(seller);
        int remoteId = remoteId(id);
        if (remoteId == 0) {
            localDrafts.remove(seller, id);
            return;
        }

        Map<String, String> match = filters(account, remoteId);
        List<Map<?, ?>> deleted = rows(drafts.delete(match, account.getAccessToken()));
        if (deleted.isEmpty()) {
            Map<String, String> verification = new HashMap<>(match);
            verification.put("select", "id");
            if (!rows(drafts.select(verification, account.getAccessToken())).isEmpty()) {
                throw new IOException("Supabase did not remove the saved draft.");
            }
        } else if (deleted.size() != 1 || ownedId(deleted.get(0), account) != remoteId) {
            throw new IOException("Supabase returned an unexpected deleted draft.");
        }
        try {
            localDrafts.remove(account.getProfileId(), id);
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "The remote draft was removed, but its local data could not be cleaned up.", exception);
        }
    }

    private MarketplaceSession requireAccount(String seller) throws IOException {
        MarketplaceSession account = session.get();
        if (account == null || !account.isSignedIn() || !account.getCurrentUsername().equals(seller)) {
            throw new IOException("Sign in with the draft owner's account.");
        }
        return account;
    }

    private int saveRow(MarketplaceSession account, int existingId, Map<String, Object> values)
            throws IOException {
        try {
            String response;
            if (existingId == 0) {
                values.put("seller_id", account.getProfileId());
                values.put("status", "Draft");
                values.put("time_posted", Instant.now().toString());
                response = drafts.insert(values, account.getAccessToken());
            } else {
                response = drafts.update(values, filters(account, existingId), account.getAccessToken());
            }
            List<Map<?, ?>> saved = rows(response);
            if (existingId != 0 && saved.isEmpty()) {
                throw new SaveFailure("The draft is unavailable or your account cannot edit it.", null);
            }
            if (saved.size() != 1) {
                throw new IOException("Supabase did not return one saved draft.");
            }
            int id = ownedId(saved.get(0), account);
            if (existingId != 0 && id != existingId) {
                throw new IOException("Supabase returned the wrong draft ID.");
            }
            return id;
        } catch (SupabaseRestClient.RequestException exception) {
            throw new SaveFailure(saveErrorMessage(exception), exception);
        } catch (SaveFailure exception) {
            throw exception;
        } catch (IOException exception) {
            throw new SaveFailure(SAVE_UNCONFIRMED, exception);
        }
    }

    private static String saveErrorMessage(SupabaseRestClient.RequestException exception) {
        Map<?, ?> error = errorFields(exception.getResponseBody());
        String code = text(error.get("code"));
        if ("22003".equals(code)) {
            return "That price is too large to save. Enter a smaller price or leave it blank for now.";
        }
        if ("23514".equals(code)) {
            Matcher constraint = CHECK_CONSTRAINT.matcher(text(error.get("message")));
            String rule = constraint.find() ? constraint.group(1) : "23514";
            return "The database rejected a draft field (" + rule + ").";
        }
        int status = exception.getStatusCode();
        if ("42501".equals(code) || status == 403) {
            return "Supabase denied permission to save drafts for this account.";
        }
        if (status == 401) {
            return "Your sign-in could not be verified. Log in again before saving.";
        }
        if (status >= 500 || status == 408) {
            return SAVE_UNCONFIRMED;
        }
        String reference = code.matches("(?:[A-Z0-9]{5}|PGRST[0-9]{3})") ? code : "HTTP " + status;
        return "Supabase rejected the draft (" + reference + ").";
    }

    private static Map<?, ?> errorFields(String response) {
        try {
            Object data = response == null ? null : Json.parse(response);
            if (data instanceof Map<?, ?>) {
                return (Map<?, ?>) data;
            }
        } catch (IllegalArgumentException ignored) {
            // The HTTP status is sufficient if the server did not send a structured error.
        }
        return Map.of();
    }

    private void rememberLocalFields(MarketplaceSession account, UUID key, CreateListingInputData form,
                                     BigDecimal price) throws IOException {
        String rawPrice = text(form.getPrice());
        if (form.getImagePaths().isEmpty() && rawPrice.equals(priceText(price))) {
            localDrafts.remove(account.getProfileId(), key);
        } else {
            CreateListingInputData fields = new CreateListingInputData("", "", rawPrice, "", "", form.getImagePaths());
            localDrafts.save(account.getProfileId(), new ListingDraft(key, fields));
        }
    }

    private static CreateListingInputData form(Map<?, ?> row, CreateListingInputData local) {
        BigDecimal price = numericPrice(row.get("price"));
        String rawPrice = priceText(price);
        if (local != null && Objects.equals(price, numericPrice(local.getPrice()))) {
            rawPrice = local.getPrice();
        }
        String category = "";
        Object categories = row.get("categories");
        if (categories instanceof List<?> && !((List<?>) categories).isEmpty()) {
            category = text(((List<?>) categories).get(0));
        }
        return new CreateListingInputData(text(row.get("name")), text(row.get("description")), rawPrice,
                category, text(row.get("condition")), local == null ? List.of() : local.getImagePaths());
    }

    private static BigDecimal numericPrice(Object input) {
        String text = input == null ? "" : input.toString().strip();
        try {
            BigDecimal price = new BigDecimal(text).stripTrailingZeros();
            if (price.signum() >= 0 && price.scale() <= 2 && Double.isFinite(price.doubleValue())) {
                return price;
            }
        } catch (NumberFormatException ignored) {
            // PostgreSQL numeric NaN represents an unfinished price in the required price column.
        }
        return null;
    }

    private static String priceText(BigDecimal price) {
        return price == null ? "" : price.toPlainString();
    }

    private static String text(Object value) {
        return value instanceof String ? (String) value : "";
    }

    private static Map<String, String> filters(MarketplaceSession account, int id) {
        return Map.of("seller_id", "eq." + account.getProfileId(), "id", "eq." + id);
    }

    /** UUIDs with zero high bits represent positive database IDs. Earlier local drafts use random UUIDs. */
    private static UUID remoteKey(int id) {
        return new UUID(0, id);
    }

    private static int remoteId(UUID key) {
        long value = key.getLeastSignificantBits();
        return key.getMostSignificantBits() == 0 && value > 0 && value <= Integer.MAX_VALUE ? (int) value : 0;
    }

    private static int ownedId(Map<?, ?> row, MarketplaceSession account) throws IOException {
        if (!account.getProfileId().equals(row.get("seller_id")) || !(row.get("id") instanceof BigDecimal)) {
            throw new IOException("Supabase returned a draft without the expected owner or ID.");
        }
        try {
            int id = ((BigDecimal) row.get("id")).intValueExact();
            if (id > 0) {
                return id;
            }
        } catch (ArithmeticException ignored) {
            // An out-of-range ID cannot be used by the draft table.
        }
        throw new IOException("Supabase returned an invalid draft ID.");
    }

    private static List<Map<?, ?>> rows(String response) throws IOException {
        Object parsed;
        try {
            parsed = response == null ? null : Json.parse(response);
        } catch (IllegalArgumentException exception) {
            throw new IOException("Supabase returned invalid draft data.", exception);
        }
        if (!(parsed instanceof List<?>)) {
            throw new IOException("Supabase returned an unexpected draft response.");
        }
        List<Map<?, ?>> records = new ArrayList<>();
        for (Object record : (List<?>) parsed) {
            if (!(record instanceof Map<?, ?>)) {
                throw new IOException("Supabase returned an invalid draft row.");
            }
            records.add((Map<?, ?>) record);
        }
        return records;
    }
}
