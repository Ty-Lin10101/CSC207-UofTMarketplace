# Bookmarks and listing drafts

Run `database.SupabaseConnectionCheck` in IntelliJ with the project folder as the working directory. Tyler's client reads `SUPABASE_URL` and `SUPABASE_KEY` from the environment or a local `.env` file in that folder. The check asks the live database for zero rows to verify access to the three tables and the bookmark-to-listing relationship.

## Bookmarks

After sign-in, `app.Main` wires bookmarks to Supabase using the current profile ID and access token. UC9 inserts or deletes the user's `bookmarks` row for the selected listing. UC10 joins those rows to `listings` to return the ID, name and price in saved order. Access to live rows depends on the database permissions for the signed-in account.

## Listing drafts

Sign in, choose **Sell an item**, and click **Save Draft**. Open **Drafts** to edit or publish it. The app stores the listing fields in `public.listing_drafts` using the signed-in user’s Supabase access token. Saving an edit updates the same row.

The existing table has a required price with a maximum of $99,999,999.99 and no draft photo column. An unfinished amount appears as an empty price on other devices. The app keeps its exact text and selected photo paths on the device that saved them. Older local drafts are still readable and sync when you save an edit.

Publishing uses the regular Create Listing use case and its photo gateway. Successful publication removes the saved draft. A draft stays available if validation or publication fails.

The shared draft table needs [Row Level Security](https://supabase.com/docs/guides/database/postgres/row-level-security). Grant draft reads, inserts, updates, and deletes to authenticated owners only, using `seller_id = auth.uid()` in the applicable policy conditions. The database generates the draft ID. The app uses PostgreSQL numeric `NaN` for a blank or unfinished price. Publishing creates a separate row in `public.listings`.

Run `app.SavedListingFeaturesTest` for an offline check of the controllers, bookmark DAO and local draft storage.

## Supabase schema cleanup

The application omits the legacy `status` columns on insert. An existing column can be kept during rollout if it is nullable or has a valid default. Once deployed clients have been updated, the database maintainer can remove both columns. Check any Supabase policies that refer to these columns before applying the change. Dropping the columns removes their stored values and check constraints while preserving the listing and draft rows. [PostgreSQL ALTER TABLE](https://www.postgresql.org/docs/current/sql-altertable.html)

```sql
begin;
alter table public.listings drop column if exists status;
alter table public.listing_drafts drop column if exists status;
commit;
```
