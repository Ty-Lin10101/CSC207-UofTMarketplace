# Tony Lin: public profiles (UC3 View Profile, UC4 Edit Profile)

## Run and test

Profiles are part of the main app. Run `app.Main`, log in, and choose **My profile**,
or open any listing and choose **Seller profile**. On your own profile choose
**Edit profile**, change the name, picture, bio or campus, then **Save** or **Cancel**.

From the repository folder in PowerShell:

```powershell
./profile.ps1 test   # builds everything and runs the profile tests
./profile.ps1 run    # starts the marketplace
```

## Where the code lives

Profiles use the same layout as every other use case and the shared `Entities.User`
and `Entities.Listing` classes, with no profile-only copies.

| Layer | Files |
| --- | --- |
| UC3 View Profile | `use_case/view_profile`: `ViewProfileInteractor`, `ViewProfileInputBoundary`, `ViewProfileInputData`, `ViewProfileOutputBoundary`, `ViewProfileOutputData`, `ViewProfileDataAccessInterface` |
| UC4 Edit Profile | `use_case/edit_profile`: `EditProfileInteractor`, `EditProfileInputBoundary`, `EditProfileInputData`, `EditProfileOutputBoundary`, `EditProfileOutputData`, `EditProfileDataAccessInterface` |
| Adapters | `interface_adapter/view_profile`: `ViewProfileController`, `ViewProfilePresenter`, `ProfileViewModel`, `ProfileState`; `interface_adapter/edit_profile`: `EditProfileController`, `EditProfilePresenter` |
| Screen | `view/ProfileView` |
| Storage (Supabase) | `data_access/view_profile/ViewProfileDataAccessObject`, `data_access/edit_profile/EditProfileDataAccessObject` |
| Tests | `test/use_case/view_profile`, `test/use_case/edit_profile`, `test/data_access/view_profile`, `test/data_access/edit_profile`, `test/view/ProfileViewTest` |

Both presenters update the same `ProfileViewModel`, because viewing and editing happen on
one screen (the same way `SignupPresenter` updates the `LoginViewModel`).

## Behaviour

- **UC3:** shows the display name, picture, bio, campus, rating and only **active**
  listings, never the email, password or bookmarks. If the account doesn't exist, it
  shows "This user is no longer available" (2a).
- **UC4:** "Edit" fills the form with the current information. Save validates and updates
  only the name, picture, bio and campus, then shows the updated profile. Cancel writes
  nothing (3a). Invalid input, such as an empty display name, shows an error and keeps
  the form open with the user's draft (4a).
- Every edit checks the username against the signed-in user, so a stale or forged form
  can't change someone else's profile. A failed save never reports success.

Validation: display name 1–80 characters after trimming, bio at most 1000 characters,
picture path at most 2048 characters, and campus one of St. George, Scarborough or
Mississauga. The first word of the display name is stored as the first name and the
rest as the last name.

## Supabase

Both use cases read and write Supabase only; neither uses the in-memory store.

- **View Profile** reads `profiles` by `username`, then the seller's rows from `listings`
  where `seller_id` is their `profiles.id`, and their `reviews` where `reviewee_id` is
  their id. Only `Active` listings are shown; the rating is the average `star_rating`.
  Profiles are public, so this works signed in or out.
- **Edit Profile** updates `first_name`, `last_name`, `profile_image`, `bio` and `campus`
  in `profiles`, with the user's access token and filtered on their own `id` and
  `username`. No other column can change.
- With no reviews yet, the rating shows "No ratings yet".

To check the live connection (read-only), run `database.ProfileConnectionCheck` from
the `test` folder with the team's `.env` in the project folder. It prints the `demo`
profile, or pass another username.

The database needs these policies (skip any that already exist):

```sql
create policy "Profiles are public" on public.profiles
  for select to anon, authenticated using (true);
create policy "Users edit their own profile" on public.profiles
  for update to authenticated using (auth.uid() = id) with check (auth.uid() = id);
create policy "Listings are public" on public.listings
  for select to anon, authenticated using (true);
create policy "Reviews are public" on public.reviews
  for select to anon, authenticated using (true);
```
