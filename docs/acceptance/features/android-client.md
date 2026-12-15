# Android client

The [Android diagram](../../../NAVIGATION.md) shows the stock launcher. AA-T01
through AA-T07 and the named branches below have `implementation_status=implemented`
in the OpenProject 174 change on `a6b395ac147f6`. The [client bindings](../../../client/src/commonMain/kotlin/ClientPlugin.kt)
own stack changes. External password approval has no Android launcher entry.

## Launch, navigation and account

- **AA-T01** starts [MainActivity](../../../client/android/src/main/kotlin/MainActivity.kt)
  in **AA-ST01**, setup or a configured scaffold. [ClientAndroidPlugin](../../../client/android/src/main/kotlin/ClientAndroidPlugin.kt)
  mounts **AA-ST02**, Browse with header and bottom navigation, once configured.
  Recreation reuses live chains. **AA-T01a** reopens Server from More.
  Cancel or equivalent save returns to the previous screen without a write.
  **AA-T01b** keeps a signed-in account read-only. Invalid input or a failed
  write retains the draft. **AA-T01c** accepts a first or changed address from
  an idle guest, writes [preferences](../../../features/auth/client/src/androidMain/kotlin/SharedPreferencesServerUrlStorage.kt)
  and resets server state before fresh Browse. New bare addresses use HTTPS.
  Legacy stored bare addresses resolve as HTTP, so resaving bare switches to
  HTTPS. Explicit HTTP requires cleartext permission, and saving does not test
  connectivity or certificate trust. See [ServerUrlViewModel](../../../features/ui/serverUrl/src/commonMain/kotlin/ui/ServerUrlViewModel.kt)
  and [AuthServerSwitch](../../../features/auth/client/src/commonMain/kotlin/AuthServerSwitch.kt).
- **AA-T02** resets the main stack from AA-ST02 to Browse, Home (AA-ST05),
  Saved (AA-ST06) or Admin Panel (AA-ST07). [PhoneNavigationViewModel](../../../features/ui/sidebar/src/androidMain/kotlin/ui/PhoneNavigationViewModel.kt)
  requires a live caller except for Browse and Server, and admin permission
  for Admin Panel. More → Settings pushes AA-ST04. **AA-T02a** ignores
  unauthorized selections. **AA-T02b** handles system Back from section roots
  to Browse and admin indexes to dashboard. Editors own Back. Caller loss
  restores Browse without exposing the prior private stack.
- **AA-T03** opens login or policy-enabled registration in **AA-ST03**, the
  embedded [AuthView](../../../features/ui/auth/src/androidMain/kotlin/ui/AuthView.kt).
  Authorization stores credentials and closes the form. Pending verification
  shows a dismissible notice without credentials. **AA-T03a** keeps failed
  logout in place with a polite error. **AA-T03b** retries via Log out.
  Successful logout clears credentials and returns the active caller to guest
  Browse. [AuthViewModel](../../../features/ui/auth/src/commonMain/kotlin/ui/AuthViewModel.kt)
  invalidates late failure on observed sign-out. [AuthFeatureService](../../../features/auth/client/src/commonMain/kotlin/AuthFeatureService.kt)
  owns credential commits.

## Directory and gifts

- **AA-T04** opens a user's overview from Browse or the signed-in caller's
  profile from My profile. The [directory ViewModel](../../../features/ui/users/src/commonMain/kotlin/ui/UsersListViewModel.kt)
  distinguishes loading, failure and a successful empty response. Retry reloads
  the directory. Names stay selectable if avatars fail to load.
  **AA-ST04** includes public profile and permitted
  edit states. [UserEditViewModel](../../../features/ui/users/src/commonMain/kotlin/ui/UserEditViewModel.kt)
  restricts email and password requests to the matching owner. Invalid email
  disables submission. Dirty Back asks before discard. Profile Back resolves
  the user's overview. [Users model](../../../features/ui/users/src/commonMain/kotlin/ui/DefaultUsersModel.kt)
- **AA-T05** opens **AA-ST05**, wishlist collections, details, owner editors
  and copy destinations. Selecting a grouped title opens that list. Item Back
  resolves its parent. List Back with a known owner resolves the overview.
  [WishlistEditViewModel](../../../features/ui/wishlist/src/commonMain/kotlin/ui/WishlistEditViewModel.kt)
  and [WishlistItemEditViewModel](../../../features/ui/wishlist/src/commonMain/kotlin/ui/WishlistItemEditViewModel.kt)
  close the active editor after a confirmed write. **AA-T05a** retains failed
  drafts for retry without another concurrent save. See [editor exits](wishlist-editor.md).
  **AA-T05b** lets a signed-in non-owner [choose a copy target](../../../features/ui/wishlist/src/commonMain/kotlin/ui/WishlistItemCopyViewModel.kt),
  reload targets after creation and return on success. Only the chosen list
  receives the copy. [Item routes](../../../features/wishlist/server/src/commonMain/kotlin/configurators/WishlistItemRoutingsConfigurator.kt)
- **AA-T06** mounts **AA-ST06**, [inline booking](../../../features/ui/booking/src/androidMain/kotlin/ui/BookingView.kt),
  from a [loaded item](../../../features/ui/wishlist/src/androidMain/kotlin/ui/WishlistItemView.kt)
  with a known parent and signed-in non-owner. Booking a free gift adds it
  to the caller's read-only Saved list. **AA-T06a** hides controls for
  guests and owners. Other visitors see anonymous occupancy without Cancel.
  **AA-T06b** lets the booker cancel, removing that reservation.
  [BookingService](../../../features/booking/server/src/commonMain/kotlin/services/BookingService.kt)
- **AA-T07** opens **AA-ST07**, the [admin dashboard](../../../features/ui/adminPanel/src/androidMain/kotlin/ui/AdminPanelView.kt),
  directories, details and user, wishlist or item forms. Details pop on Back.
  Creation can preselect an owner. Existing ownership stays fixed.
  [Admin wishlist](../../../features/ui/adminPanel/src/commonMain/kotlin/ui/AdminWishlistEditViewModel.kt)
  and [item](../../../features/ui/adminPanel/src/commonMain/kotlin/ui/AdminWishlistItemEditViewModel.kt)
  saves follow AA-T05's active-editor rule. **AA-T07a** keeps rejected drafts.
  **AA-T07b** retries Save or confirms deletion of the named item from detail.
  [AdminRoutingsConfigurator](../../../features/admin/server/src/commonMain/kotlin/configurators/AdminRoutingsConfigurator.kt)
  enforces permissions independently of visibility.

## Conformance

The following checks passed within the stated limits. Use the [host guide](../../../client/android/README.md#verification)
and isolated test accounts for phone checks.

- **AA-CK01 / AA-E01** covered AA-T01–07 by visual review on API 26 at
  320 × 640 and 412 × 824 dp. The comparison build required startup and
  Internet corrections. Saved and Admin lacked original Android entries.
- **AA-CK02–03 / AA-E02–03** covered AA-T01–03 through launch, recreation,
  section navigation, picker return, Server locking, switching and logout
  failure and retry. [Phone tests](../../../features/ui/sidebar/src/androidUnitTest/kotlin/ui/PhoneNavigationTest.kt)
  supplement device checks. Rendered cross-server currency changes, delayed
  picker return after exit and populated late responses remain unverified.
- **AA-CK04–05 / AA-E04–05** covered AA-T03–07 via phone keyboard, scrolling,
  validation, discard, retry, copy, reservation and persisted data checks.
  [Booking route tests](../../../features/booking/server/src/jvmTest/kotlin/configurators/BookingRoutingsConfiguratorTest.kt)
  checked denial separately. [Password renderer tests](../../../features/ui/users/src/androidUnitTest/kotlin/ui/PasswordChangeViewTest.kt)
  cannot verify external approval on a device. TalkBack speech, touch
  exploration and display cutouts remain unverified.
- **AA-CK03 and AA-CK05 / AA-E03 and AA-E05** also covered AA-T01, AA-T01c,
  AA-T02 and AA-T04 with synthetic users. API 35 Robolectric checks on explicit
  HTTPS ports exercised setup, restart, selection, empty success, HTTP 503
  with an empty array, Retry, avatar failure and a delayed old-server response.
  Two API 26 emulator sizes exercised failure and single-tap recovery.
- For the [default port](../../../features/auth/client/README.md#server-url-resolution)
  follow-up to AA-CK03 and AA-CK05, API 26 at 412 × 824 dp used disposable
  builds with localhost trust and a loopback proxy. Before the fix, HTTPS
  attempted port 80 and Browse offered Retry. Afterward, fresh bare and HTTPS
  inputs and retained settings reached port 443. Anonymous requests returned
  HTTP 200 JSON and Browse showed a name even after a cold restart. The stock
  APK rejected the test certificate and passed a separate loopback HTTP check.
  Network restrictions blocked the live check before DNS. The deployed cause
  and Android response remain unverified.
- **AA-CK06 / AA-E06** covered assembly, focused tests and the full build.
  The served browser suite checked Web compatibility only.
