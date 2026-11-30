# Tony: public profiles (UC3 and UC4)

## Run and test

Profiles are part of the main app: run `app.Main`, log in, and choose **Profile** in the top bar.
Choose **Edit profile** to change the name, bio, campus or picture, then **Save** or **Cancel**.
To see someone else's profile, open any listing and choose **View profile** under the seller.
An account's profile ID is its username.

The tests are in `test/profile/ProfileTest.java` (JUnit 5); run them with `mvn test` or from IntelliJ.

Pictures are local PNG/JPG/GIF files, selected through a file chooser (up to 5 MB).
Missing files show the person's initials instead. Remove picture clears it on save.
Images are not uploaded or shared between computers. Profile edits last for the current session only.

## Architecture and SOLID

All new production files are under `src/profile`, with packages matching folders.

```text
Swing ProfilePanel -> ProfileController -> input boundaries -> interactors
                                                   |              |
                                  output boundary <-+              -> entities
                                         ^                         -> storage/session interfaces
                                  ProfilePresenter                        ^
                                         |                         MarketplaceProfileRepository
                                  ProfileViewModel
                                         |
                                    Swing listener
```

- Entities hold immutable public data and editable-field invariants. They have no
  Swing, storage or use-case dependencies. Public projections contain no email,
  password, bookmarks or other private account fields.
- UC3 retrieves a profile and filters its listing summaries to active listings.
- UC4 handles prefill, authorization, validation, save and cancellation. It validates
  the target against a trusted session on every operation, including save. The
  repository atomically replaces editable fields only; rating/listings/identity
  cannot be overwritten by form data. Cancellation performs no write.
- The controller translates UI actions to requests. The presenter updates observable
  state. The view owns drafts; error events do not refill and erase unsaved input.
- Single responsibility: persistence, orchestration, validation and rendering are
  separate. Interface segregation: view requires only `ProfileReader`; editing
  uses `ProfileReader` and `ProfileWriter`. Dependency inversion: interactors depend
  on ports rather than concrete storage or Swing. Open/closed: new persistence and
  session adapters can be wired without changing the use cases. Substitutability:
  adapters must follow the documented missing-account/update/error contracts.
- `app.AppBuilder` is the composition root and the only place choosing concrete adapters.

Validation: trimmed display name 1–80 characters, bio at most 1000 characters,
picture reference at most 2048 characters, and one of St. George, Scarborough or
Mississauga. Empty bio/picture are supported. These length limits are explicit
implementation choices; the README specifies nonempty names but no numeric limits.

## Team integration

Profiles are connected to the shared marketplace accounts:

1. `data_access.MarketplaceProfileRepository` implements `ProfileReader`, `ProfileWriter`
   and `CurrentUser` over the shared in-memory store. It maps the account's username,
   name, picture, bio, campus, average rating and listings to `PublicProfile`, and
   updates only the editable fields. Deleted accounts return empty.
2. `CurrentUser` comes from the login session and is null when nobody is signed in,
   so the form's target ID is never trusted as authentication.
3. `app.AppBuilder` wires the adapter into the interactors, mounts `ProfilePanel` under
   the **Profile** tab, and item pages call `ProfileController.viewProfile(username)`.
4. For remote storage, execute use cases off the Swing event thread and dispatch
   presenter updates onto it. The current MarketplaceProfileRepository is synchronous.
5. For shared profile pictures, replace the local picker/reference renderer with
   the team's image storage/upload adapter. No Supabase/Imgur calls are claimed here.

Tests cover successful view/edit, active listing filtering, missing accounts, all
validation limits, immutable snapshots, ownership, logged-out access, session
changes, storage failures, deletion during save, and Swing save/cancel/error flows.

## Sequence diagrams

```mermaid
sequenceDiagram
    actor User
    participant View
    participant Controller
    participant ViewProfileInteractor
    participant ProfileReader
    participant Presenter
    User->>View: Open seller / My profile
    View->>Controller: viewProfile(id) / myProfile()
    Controller->>ViewProfileInteractor: execute(id) / viewOwnProfile()
    ViewProfileInteractor->>ProfileReader: findById(id)
    ProfileReader-->>ViewProfileInteractor: Public profile / empty
    ViewProfileInteractor->>Presenter: Public fields + active listings / error
    Presenter-->>View: View-model event
```

```mermaid
sequenceDiagram
    actor User
    participant View
    participant EditProfileInteractor
    participant CurrentUser
    participant Store
    participant Presenter
    User->>View: Edit
    View->>EditProfileInteractor: begin(id), through controller
    EditProfileInteractor->>CurrentUser: userId()
    EditProfileInteractor->>Store: Read current profile if authorized
    EditProfileInteractor->>Presenter: Prefill form
    User->>View: Change fields
    alt Save
        View->>EditProfileInteractor: save(request), through controller
        EditProfileInteractor->>CurrentUser: Recheck userId()
        EditProfileInteractor->>EditProfileInteractor: Validate editable details
        EditProfileInteractor->>Store: Atomic update of existing profile
        EditProfileInteractor->>Presenter: Updated profile / error preserving draft
    else Cancel
        View->>EditProfileInteractor: cancel(id), through controller
        EditProfileInteractor->>Store: Read persisted profile; no write
        EditProfileInteractor->>Presenter: Display persisted profile
    end
```
