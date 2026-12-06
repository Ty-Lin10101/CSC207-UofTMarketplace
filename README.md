# UofT Marketplace

CSC207 Fall 2026 Group Project · TUT2220 Group 15

## Team Information

### Team Members
- Owen Zhang
- Houssam Kadri (GitHub: House-House)
- Jeffrey Chan (GitHub: jycxn)
- Millie Bay (GitHub: millieb-code)
- Tyler Lin (GitHub: Ty-Lin10101)
- Tony Lin (GitHub: ToniSucks)

---

## Project Description

### Domain
**E-commerce / Student Marketplace**

UofT Marketplace is a buy-and-sell platform for University of Toronto students. Users sign up with a UofT email, then post items for sale (title, description, price, category, condition, photos, campus). Other users browse, search and filter listings, view item details, bookmark items, and message sellers to arrange a meetup. After a sale, buyers and sellers rate and review each other so the community can judge who is reliable.

Every account can both buy and sell; "buyer" and "seller" below are roles, not separate account types.

---

## User Stories

Each team member owns one user story and leads its use cases (see [MVP](#minimal-viable-product-mvp)).

### User Story 1 — Sign up and log in
As a user, I want to sign up and log in using my email or social accounts with a secure password, so that I can securely manage my profile, listings, and saved items.

### User Story 2 — Public profile
As a user, I want to create and edit a public profile (display name, profile picture, bio, UofT campus), so that other marketplace members know who they are interacting with.

### User Story 3 — Create a listing
As a seller, I want to create a new listing by adding a title, description, price, category, condition, and up to 10 photos, so that potential buyers have all the information they need to evaluate the item.

### User Story 4 — Search and filter
As a buyer, I want to search for items using keywords in the search bar, and filter results by category, price range, and condition, sorted by newest or price, so that I can quickly find items that fit my needs and budget.

### User Story 5 — Item page
As a buyer, I want to view a dedicated item page showing high-resolution photos, description, price, condition, and seller profile info, so that I can thoroughly evaluate the product before reaching out.

### User Story 6 — Bookmarks
As a buyer, I want to bookmark/save listings to a favorites folder, so that I can easily refer back to them later without losing track.

### User Story 7 — Listing management
As a seller, I want to save a listing as a draft and permanently delete my own listing, so that I can finish a listing later and remove it if I decide not to sell.

### User Story 8 — Chat and reviews
As a buyer or seller, I want to message the other person from a listing and rate them after we've talked, so that we can arrange a meetup without sharing personal contact details and the community can judge who is reliable.

### Future User Stories (if time allows)
**As a user,**
- I want new accounts to go through verification (such as email or phone number confirmation), so that the marketplace is protected from automated bots and malicious spam accounts.
- I want to report suspicious listings or user profiles, so that moderators can investigate and remove malicious actors from the platform.
- I want to receive notifications when someone messages me, so that I don't miss a reply.

**As a seller,**
- I want to edit my existing listing details (price, description, photos), so that I can correct mistakes or update information without recreating the listing.
- I want to permanently delete my listing, so that it is completely removed from the marketplace if I decide not to sell.
- I want to message potential buyers through an in-app chat interface, so that we can negotiate terms and coordinate a meetup without exchanging personal phone numbers or emails.
- I want to rate and review a buyer after a transaction is completed, so that I can inform the rest of the community about my experience with them.

**As a buyer,**
- I want to message a seller directly from an item listing page, so that I can ask questions, make offers, or show interest privately.
- I want to receive notifications when a seller replies to my message, so that I don’t miss out on purchasing the item.
- I want to rate and review a seller after a transaction is completed, so that I can help future buyers gauge the seller's reliability.

---

## Use Cases

### User Story 1 — Sign up and log in

#### Use Case 1: Register an Account
- **Name:** Register an Account
- **Primary Actor:** User
- **Precondition:** The user does not have an account and is not logged in.
- **Trigger:** The user chooses to sign up.
- **Main Success Scenario:**
  1. User enters their name, UofT email, username, password, and campus.
  2. System checks that the email is a UofT email and the username is not taken.
  3. System creates the account.
  4. System logs the user in and presents the home page.
- **Extensions:**
  - **1a.** User cancels → no account is created → use case ends.
  - **2a.** Email is not a UofT email → system shows an error → user re-enters email (back to step 1).
  - **2b.** Username or email is already taken → system shows an error → back to step 1.
  - **2c.** Password is too weak → system shows the password requirements → back to step 1.
- **Success Outcome:** A new account exists and the user is logged in.

#### Use Case 2: Log In
- **Name:** Log In
- **Primary Actor:** User
- **Precondition:** The user has an account and is not logged in.
- **Trigger:** The user chooses to log in.
- **Main Success Scenario:**
  1. User enters their email and password.
  2. System checks the credentials.
  3. System logs the user in.
  4. System presents the home page.
- **Extensions:**
  - **1a.** User cancels → user stays logged out → use case ends.
  - **2a.** Email or password is wrong → system shows "Incorrect email or password" → back to step 1.
- **Success Outcome:** The user is logged in.

### User Story 2 — Public profile

#### Use Case 3: View Profile
- **Name:** View Profile
- **Primary Actor:** User
- **Precondition:** The profile to view belongs to an existing account.
- **Trigger:** The user clicks a seller's name or opens "My profile".
- **Main Success Scenario:**
  1. User chooses the profile to view.
  2. System retrieves the profile.
  3. System presents the display name, profile picture, bio, campus, rating, and listings.
- **Extensions:**
  - **2a.** The account no longer exists → system shows "This user is no longer available" → use case ends.
- **Success Outcome:** The user sees the chosen profile.

#### Use Case 4: Edit Profile
- **Name:** Edit Profile
- **Primary Actor:** User
- **Precondition:** The user is logged in.
- **Trigger:** The user chooses to edit their profile.
- **Main Success Scenario:**
  1. User opens their profile and chooses "Edit".
  2. System provides the profile's current information.
  3. User provides updated display name, profile picture, bio, or campus.
  4. System updates the profile.
  5. System presents the updated profile.
- **Extensions:**
  - **3a.** User cancels → profile remains unchanged → use case ends.
  - **4a.** Input is invalid (e.g. empty display name) → system shows an error → back to step 3.
- **Success Outcome:** The profile contains the updated information.

### User Story 3 — Create a listing

#### Use Case 5: Create Listing
- **Name:** Create Listing
- **Primary Actor:** User (seller)
- **Precondition:** The user is logged in.
- **Trigger:** The user chooses to create a new listing.
- **Main Success Scenario:**
  1. System provides an empty listing form.
  2. User provides a title, description, price, category, condition, and up to 10 photos.
  3. System validates the information and uploads the photos.
  4. System saves the listing using the seller's profile campus.
  5. System presents the new listing page.
- **Extensions:**
  - **2a.** User cancels → no listing is created → use case ends.
  - **3a.** A required field is missing or the price is invalid → system shows which field is wrong → back to step 2.
  - **3b.** More than 10 photos → system shows "Maximum 10 photos" → back to step 2.
  - **3c.** Photo upload fails → system keeps the form filled in and asks the user to retry → back to step 2.
- **Success Outcome:** A new listing exists and is visible to other users.

### User Story 4 — Search and filter

#### Use Case 6: Search Listings by Keyword
- **Name:** Search Listings by Keyword
- **Primary Actor:** User (buyer)
- **Precondition:** None.
- **Trigger:** The user types a keyword in the search bar and submits.
- **Main Success Scenario:**
  1. User provides a keyword.
  2. System finds listings whose title or description match the keyword.
  3. System presents the matching listings.
- **Extensions:**
  - **1a.** Keyword is empty → system presents all listings.
  - **2a.** No listings match → system shows "No listings found" → use case ends.
- **Success Outcome:** The user sees the listings that match the keyword.

#### Use Case 7: Filter and Sort Listings
- **Name:** Filter and Sort Listings
- **Primary Actor:** User (buyer)
- **Precondition:** The user is viewing a list of listings.
- **Trigger:** The user changes a filter or the sort order.
- **Main Success Scenario:**
  1. User chooses a category, price range, and/or condition, and a sort order (newest or price).
  2. System finds the listings that match the filters.
  3. System sorts them in the chosen order.
  4. System presents the updated results.
- **Extensions:**
  - **1a.** Minimum price is higher than maximum price → system shows an error → back to step 1.
  - **2a.** No listings match → system shows "No listings found" → use case ends.
- **Success Outcome:** The user sees only listings that match the filters, in the chosen order.

### User Story 5 — Item page

#### Use Case 8: View Listing Details
- **Name:** View Listing Details
- **Primary Actor:** User (buyer)
- **Precondition:** The listing exists.
- **Trigger:** The user clicks a listing.
- **Main Success Scenario:**
  1. User chooses a listing.
  2. System retrieves the listing and its seller.
  3. System presents the photos, title, description, price, condition, campus, status, and the seller's name and rating.
- **Extensions:**
  - **2a.** The listing was deleted → system shows "This listing is no longer available" → use case ends.
- **Success Outcome:** The user sees the full details of the listing.

### User Story 6 — Bookmarks

#### Use Case 9: Bookmark a Listing
- **Name:** Bookmark a Listing
- **Primary Actor:** User (buyer)
- **Precondition:** The user is logged in and viewing a listing.
- **Trigger:** The user clicks "Bookmark" on a listing page.
- **Main Success Scenario:**
  1. User chooses to bookmark the listing.
  2. System adds the listing to the user's bookmarks.
  3. System shows the listing as bookmarked.
- **Extensions:**
  - **2a.** The listing is already bookmarked → system removes it from bookmarks → system shows it as not bookmarked → use case ends.
- **Success Outcome:** The listing is in the user's bookmarks.

#### Use Case 10: View Bookmarked Listings
- **Name:** View Bookmarked Listings
- **Primary Actor:** User (buyer)
- **Precondition:** The user is logged in.
- **Trigger:** The user opens "My bookmarks".
- **Main Success Scenario:**
  1. User chooses to view their bookmarks.
  2. System retrieves the user's bookmarked listings.
  3. System presents the bookmarked listings.
- **Extensions:**
  - **2a.** The user has no bookmarks → system shows "You haven't saved any listings yet" → use case ends.
  - **2b.** A bookmarked listing was deleted → system removes it from the bookmarks and presents the rest.
- **Success Outcome:** The user sees all their saved listings.

### User Story 7 — Listing management

#### Use Case 11: Delete Own Listing
- **Name:** Delete Own Listing
- **Primary Actor:** User (seller)
- **Precondition:** The user is logged in and owns the listing.
- **Trigger:** The seller opens their listing and chooses **Delete listing**.
- **Main Success Scenario:**
  1. System shows the delete control only to the listing's owner.
  2. Seller confirms the deletion.
  3. System removes the listing and its bookmarks, then returns to the marketplace.
- **Extensions:**
  - **2a.** Seller cancels → the listing remains unchanged.
  - **3a.** The listing is missing or the requester is not its owner → system reports the failure and keeps the seller on the listing.
- **Success Outcome:** The listing no longer appears in search, seller listings, or bookmarks.

#### Use Case 12: Save and Publish a Listing Draft
- **Name:** Save and Publish a Listing Draft
- **Primary Actor:** User (seller)
- **Precondition:** The user is logged in and filling in the listing form.
- **Trigger:** The seller chooses **Save Draft**.
- **Main Success Scenario:**
  1. System saves the form as a draft on the seller's computer.
  2. Seller later opens **Drafts** and chooses a draft.
  3. Seller edits it if needed and chooses **Publish Draft**.
  4. System publishes it the same way as Create Listing (UC5) and removes the draft.
- **Extensions:**
  - **4a.** The draft is invalid or saving fails → system shows the error and keeps the draft.
- **Success Outcome:** The draft becomes an Active listing.

### User Story 8 — Chat and reviews

#### Use Case 13: Message a Seller
- **Name:** Message a Seller
- **Primary Actor:** User (buyer)
- **Precondition:** The user is logged in and viewing another user's listing.
- **Trigger:** The buyer chooses **Message seller**.
- **Main Success Scenario:**
  1. System opens the conversation for this listing, creating it if needed.
  2. Buyer sends a message.
  3. Seller opens **Messages** and replies.
  4. System shows the latest messages to both participants and checks for new ones while the thread is open.
- **Extensions:**
  - **1a.** The buyer owns the listing → there is no Message seller button.
  - **2a.** The message is empty or longer than 2000 characters → system shows "Enter a message between 1 and 2000 characters." → back to step 2.
  - **2b.** Sending fails → system asks the user to refresh before sending again.
- **Success Outcome:** Only the buyer and seller can read the conversation.

#### Use Case 14: Rate a User
- **Name:** Rate a User
- **Primary Actor:** User
- **Precondition:** The two users have taken at least four alternating turns in a conversation.
- **Trigger:** The user opens the **Rate** panel in the conversation.
- **Main Success Scenario:**
  1. User chooses 1–5 stars and optionally writes a comment.
  2. System saves the review.
  3. System shows the review on the other user's profile and updates their average rating.
- **Extensions:**
  - **2a.** The user already reviewed this person → system rejects the review.
- **Success Outcome:** The review counts toward the other user's rating.

### Also implemented
- **Log Out:** the user logs out and returns to the login screen.

---

## Minimal Viable Product (MVP)

Each team member owns one user story and leads its use cases: they write most of the interactor and interfaces, controller, presenter, and the UI that triggers each use case and shows the result.

| Team Member | User Story | MVP Use Cases |
|-------------|------------|---------------|
| Jeffrey | 1 — Sign up and log in | UC1 Register an account, UC2 Log in |
| Tony | 2 — Public profile | UC3 View profile, UC4 Edit profile |
| Houssam| 3 — Create a listing | UC5 Create listing |
| Tyler | 4 — Search and filter | UC6 Search listings, UC7 Filter and sort listings |
| Owen | 5 — Item page | UC8 View listing details |
| Millie | 6 — Bookmarks | UC9 Bookmark a listing, UC10 View bookmarked listings |

Beyond the MVP, the team also built UC11 Delete own listing (Tyler), UC12 Listing drafts (Millie), UC13 Message a seller and UC14 Rate a user (Houssam), and Log out (Jeffrey).

---

## Entities

### User
One account can both buy and sell.
- **Fields:** `profile: UserProfile`, `username` (unique), `email` (UofT only), `password`, `listings: List<Listing>`, `reviews: List<Review>`, `userRating`, `accountCreatedDate`
- **Methods:** getters/setters, `addListing(Listing)`, `addReview(Review)`, `getUserRating()` (average of review stars)

### UserProfile
The public part of a user, shown on their profile.
- **Fields:** `firstName`, `lastName`, `profileImage`, `bio`, `campus`

### Listing
- **Fields:** `id` (unique), `name`, `description`, `price`, `condition`, `categories`, `campus`, `seller: User`, `mainImage`, `imageGallery` (max 10), `timePosted`
- **Methods:** getters/setters, `addImage(image)` (rejects more than 10)

### Review
The reviewer reviews the reviewee.
- **Fields:** `id` (unique), `reviewer: User`, `reviewee: User`, `listingId`, `starRating` (1–5), `description`, `isItemBought`, `timeReviewed`
- **Methods:** getters

Chat is stored in the `conversations` and `messages` tables. Reporting is not implemented.

---

## API Usage

### **API Name:** Supabase

**Documentation:** [https://supabase.com/docs](https://supabase.com/docs)

**How it is used in the program:** `database.SupabaseRestClient` uses Java 11's `HttpClient` for Supabase PostgREST, and `database.SupabaseUserSession` uses Supabase Auth for email/password sign-up, login, and logout.

**Status:** Used by every feature. Supabase Auth handles sign-up, login and logout. The app reads and writes the `profiles`, `listings`, `listing_images`, `bookmarks`, `conversations`, `messages` and `reviews` tables, and stores listing photos in the `listing_images` Storage bucket.


For DAO implementations, `database.SupabaseTable` binds `database.SupabaseTableOperations` to one table and provides `select`, `insert`, `update`, and `delete` methods. `SupabaseRestClient` implements that interface; DAOs can instead supply another implementation or a test double. These methods return raw JSON, so DAOs remain responsible for mapping it to application entities.

```java
SupabaseRestClient client = SupabaseRestClient.fromEnvironment();
SupabaseTable listings = new SupabaseTable(client, "listings");
String rows = listings.select(
        Map.of("select", "id,title,price", "category", "eq.Books"),
        null);
```

Location is shown only at campus level, never as a street address.

---

## Design Diagrams

PlantUML diagrams are in [`docs/architecture`](docs/architecture):
- [Create Listing (UC5)](docs/architecture/uc5-create-listing.puml)
- [Search and Filter Listings (UC6, UC7)](docs/architecture/uc-search-filter-listings.puml)
- [Delete Listing (UC11)](docs/architecture/uc-delete-listing.puml)

More notes: [Profiles (UC3, UC4)](docs/tony-profile.md) and [Bookmarks and drafts (UC9, UC10, UC12)](docs/bookmarks-and-drafts.md).

---

## How to Run
1. Copy `.env.example` to `.env` in the project root and fill in `SUPABASE_URL` and `SUPABASE_KEY` with the team's project URL and publishable key. Never commit `.env`.
2. Run `app.Main` with JDK 11 or newer, using the project root as the working directory. In IntelliJ or VS Code, just run `app.Main`. From the repository root in PowerShell:

```powershell
$sources = (Get-ChildItem src -Recurse -Filter '*.java' -File).FullName
javac -d out $sources
java -cp 'out;src/main/resources' app.Main
```

### Run the tests
The tests use JUnit 5, one test class per class. Run them with Maven:

```powershell
mvn test
```

To check the database connection, run `database.SupabaseConnectionCheck`.

### Try Create Listing

1. Sign in and choose **Sell an item**. Fill in the form, optionally attach JPG or PNG photos, and click **Publish**. The listing uses the campus from **My profile**.
2. Confirm that the listing details open and that any attached photos load. Return to the marketplace and open **My profile** to see the published listing.
3. To try the draft flow, save a draft and choose **Publish Draft** from **Drafts**. Draft fields sync to the seller’s Supabase account. Photo selections stay on the original device until publication. Both publish actions use the same Supabase adapters.

UC5 uses the team's `SupabaseTableOperations` to insert a listing and its photo URLs into `public.listings` and `public.listing_images`. It uses the team's public `listing_images` Storage bucket for photo files. Check that the existing policies let signed-in sellers insert and read back their own rows and upload photos to their own folder. On a failed photo insert, UC5 tries to delete the new listing and then its uploaded files. That cleanup uses the owner's delete permissions and the `listing_images.listing_id` foreign key with `ON DELETE CASCADE`.

To verify the buyer flow, go back to the marketplace, search for the new listing by title, and open it to check the photos.

### Try marketplace chat

Use the shared Supabase `conversations` and `messages` tables with the team's participant-only policies. Sign in as a buyer, open another user's marketplace listing, and click **Message seller**. Send a message, then sign in as the seller and open **Messages** to reply. The app shows the latest 100 messages per thread and checks for new messages every few seconds while the thread is open. Use a third account to check that the thread stays private.

Deleting a listing also removes its conversations and their messages through the database's cascade rules.

### Add a review from chat

Both participants get a **Rate** panel after four alternating turns, two from each account. Consecutive messages by the same person count as one turn. The panel stays available in that thread until a review is submitted. Each account can review the other account once across all their conversations.

Choose 1–5 stars and enter an optional public comment. The review appears immediately on the recipient's profile and counts toward their average rating.

The app uses the shared `reviews` table directly. Supabase needs public review reads, a unique index on `(reviewer_id, reviewee_id)`, and an authenticated insert policy that verifies the reviewer, chat partner, listing, and four alternating turns. To keep reviews after a listing is deleted, set the nullable review listing foreign key to `ON DELETE SET NULL`.

The Supabase delete-listing adapter relies on Row Level Security to authorize deletes only for the listing owner. Configure the `bookmarks.listing_id` foreign key with `ON DELETE CASCADE` so removing a listing also removes other users' bookmark rows.

---

## Notes

**Tech stack**
- Prototype UI: Figma, HTML/CSS
- Final UI: Java Swing
- Backend: Java, following Clean Architecture / SOLID
- Database: PostgreSQL (via Supabase)

**Milestone 1 checklist (due Fri Nov 13)**
- [x] Repo created and shared with all team members
- [x] Team name picked
- [x] MVP use cases finalized and each one assigned a lead
- [x] Core entities implemented in Java
- [x] Started each MVP use case (interactor + UI)
- [x] At least one API called successfully

**Workflow:** every PR should update this README if it changes a use case, entity, or API.
