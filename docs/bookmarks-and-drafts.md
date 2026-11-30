# Bookmarks and listing drafts

Run `database.SupabaseConnectionCheck` in IntelliJ with the project folder as the working directory. Tyler's client reads `SUPABASE_URL` and `SUPABASE_KEY` from the environment or a local `.env` file in that folder. The check asks the live database for zero rows to verify access to the three tables and the bookmark-to-listing relationship.

## Connecting the use cases after login

The demo in `app.Main` uses an in-memory login and local listing IDs. When database login and listings are available, the caller can create these controllers once for the signed-in user and discard them at logout.

```java
SupabaseTableOperations client = SupabaseRestClient.fromEnvironment();
MarketplaceSession session = new MarketplaceSession(profileId, signedInUsername, userAccessToken);
SavedListingFeatures features = new SavedListingFeatures(client, session, draftStore);
features.bookmark.execute(databaseListingId);
features.bookmarks.execute();
```

Use the signed-in user's `profiles.id` and Supabase Auth access token. UC9 inserts or deletes the user's `bookmarks` row for the selected listing. UC10 joins those rows to `listings` to return the ID, name and price in saved order. Access to live rows depends on the database permissions for the signed-in account.

## Listing drafts

Supply a `LocalListingDraftStore` pointed at an application directory on the seller's computer. UC11 has a dedicated controller, presenter and view model. Save a partial `CreateListingInputData` with `features.drafts.save(null, form)`. Keep the returned ID for subsequent edits, and call `features.drafts.list()` to load drafts into `features.draftsState`. Pass the selected form to UC5 to publish. Call `features.drafts.published(owner, id)` after UC5 reports success.

Run `app.SavedListingFeaturesTest` for an offline check of the controllers, bookmark DAO and local draft storage.
