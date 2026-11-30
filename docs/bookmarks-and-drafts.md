# Bookmarks and listing drafts

UC9 and UC10 share one bookmark repository. The existing demo uses its in-memory users and listings. A database-backed login can construct the same controllers with Tyler's `SupabaseRestClient`:

```java
MarketplaceSession session = new MarketplaceSession(client, signedInUsername, marketplaceSessionToken);
SavedListingFeatures features = new SavedListingFeatures(session, draftStore);
features.bookmark.execute(databaseListingId);
features.bookmarks.execute();
```

Create the features once per database login and discard them at logout. Pass IDs returned by the database listing use case. The demo's locally assigned IDs and local login are separate. UC9 changes only the current user's bookmark for the selected listing. UC10 returns listing IDs, names and prices in saved order.

The SQL in `supabase/migrations/20261130020000_bookmark_operations.sql` targets the existing marketplace schema with `public.bookmarks`, `public.listings` and `public.session_username(uuid)`. The last function resolves the signed-in account from a server-issued marketplace session token. Confirm the team uses this schema before applying the migration. If login uses Supabase Auth instead, the adapter must pass its bearer token and the database functions must use the matching authenticated identity.

For local drafts, supply a `LocalListingDraftStore` pointed at a private application directory for the relevant environment. UC11 has a dedicated controller, presenter and view model. Save a partial `CreateListingInputData` with `features.drafts.save(null, form)`, keep the returned ID for subsequent edits, and call `features.drafts.list()` to load drafts into `features.draftsState`. Pass the selected form to UC5 to publish. Call `features.drafts.published(owner, id)` only after UC5 reports success.

Run `app.SavedListingFeaturesTest` under `test/app` for an offline integration check. Its HTTP server runs on loopback and uses disposable tokens.
