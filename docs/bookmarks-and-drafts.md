# Bookmarks and listing drafts

Run `database.SupabaseConnectionCheck` in IntelliJ with the project folder as the working directory. Tyler's client reads `SUPABASE_URL` and `SUPABASE_KEY` from the environment or a local `.env` file in that folder. The check asks the live database for zero rows to verify access to the three tables and the bookmark-to-listing relationship.

## Bookmarks

After sign-in, `app.Main` wires bookmarks to Supabase using the current profile ID and access token. UC9 inserts or deletes the user's `bookmarks` row for the selected listing. UC10 joins those rows to `listings` to return the ID, name and price in saved order. Access to live rows depends on the database permissions for the signed-in account.

## Listing drafts

Sign in, choose **Sell an item**, and click **Save Draft**. Open **Drafts** to edit or publish a saved draft. The app saves drafts per username under `.uoft-marketplace/demo-drafts` in your home folder. Publishing uses the same Supabase listing and photo adapters as UC5. The app removes a draft after successful publication and keeps it if validation or saving fails.

Run `app.SavedListingFeaturesTest` for an offline check of the controllers, bookmark DAO and local draft storage.
