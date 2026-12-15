```mermaid
---
title: Web
---
flowchart TB
    %% dev.inmo.wishlist.client.ClientJSPlugin client/src/jsMain/kotlin/ClientJSPlugin.kt
    Launch["Launch or reload"]
    %% dev.inmo.wishlist.features.ui.scaffold.ui.ScaffoldView features/ui/scaffold/src/jsMain/kotlin/ui/ScaffoldView.kt
    ScaffoldView["ScaffoldView"]
    %% dev.inmo.wishlist.features.ui.topBar.ui.TopBarView features/ui/topBar/src/jsMain/kotlin/ui/TopBarView.kt
    TopBarView["TopBarView"]
    %% dev.inmo.wishlist.features.ui.sidebar.ui.SidebarView features/ui/sidebar/src/jsMain/kotlin/ui/SidebarView.kt
    SidebarView["SidebarView"]
    %% dev.inmo.wishlist.features.ui.sidebar.ui.SidebarView features/ui/sidebar/src/jsMain/kotlin/ui/SidebarView.kt
    SidebarMore["Compact navigation More panel"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistsListView features/ui/wishlist/src/jsMain/kotlin/ui/WishlistsListView.kt
    WishlistsListView["WishlistsListView"]
    %% dev.inmo.wishlist.features.ui.users.ui.UsersListView features/ui/users/src/jsMain/kotlin/ui/UsersListView.kt
    UsersListView["UsersListView"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/jsMain/kotlin/ui/AuthView.kt
    AuthView["AuthView"]
    %% dev.inmo.wishlist.features.ui.topBar.ui.TopBarViewModel features/ui/topBar/src/commonMain/kotlin/ui/TopBarViewModel.kt
    Current["Current main screen"]
    %% dev.inmo.wishlist.features.ui.topBar.ui.TopBarViewModel features/ui/topBar/src/commonMain/kotlin/ui/TopBarViewModel.kt
    Ancestor["Selected ancestor screen"]
    %% dev.inmo.wishlist.features.ui.booking.ui.MyPresentsBooksView features/ui/booking/src/jsMain/kotlin/ui/MyPresentsBooksView.kt
    MyPresentsBooksView["MyPresentsBooksView"]
    %% dev.inmo.wishlist.features.ui.users.ui.UserEditView features/ui/users/src/jsMain/kotlin/ui/UserEditView.kt
    UserEditView["UserEditView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminPanelView features/ui/adminPanel/src/jsMain/kotlin/ui/AdminPanelView.kt
    AdminPanelView["AdminPanelView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistView features/ui/wishlist/src/jsMain/kotlin/ui/WishlistView.kt
    WishlistView["WishlistView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistEditView features/ui/wishlist/src/jsMain/kotlin/ui/WishlistEditView.kt
    WishlistEditView["WishlistEditView"]
    %% dev.inmo.wishlist.features.ui.users.ui.UserView features/ui/users/src/jsMain/kotlin/ui/UserView.kt
    UserView["UserView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminUsersListView features/ui/adminPanel/src/jsMain/kotlin/ui/AdminUsersListView.kt
    AdminUsersListView["AdminUsersListView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistsListView features/ui/adminPanel/src/jsMain/kotlin/ui/AdminWishlistsListView.kt
    AdminWishlistsListView["AdminWishlistsListView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminUserView features/ui/adminPanel/src/jsMain/kotlin/ui/AdminUserView.kt
    AdminUserView["AdminUserView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminUserEditView features/ui/adminPanel/src/jsMain/kotlin/ui/AdminUserEditView.kt
    AdminUserEditView["AdminUserEditView"]
    %% dev.inmo.wishlist.features.common.client.models.ViewConfig features/common/client/src/commonMain/kotlin/models/ViewConfig.kt
    Previous["Previous entry if present"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistView features/ui/adminPanel/src/jsMain/kotlin/ui/AdminWishlistView.kt
    AdminWishlistView["AdminWishlistView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistEditView features/ui/adminPanel/src/jsMain/kotlin/ui/AdminWishlistEditView.kt
    AdminWishlistEditView["AdminWishlistEditView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistItemEditView features/ui/adminPanel/src/jsMain/kotlin/ui/AdminWishlistItemEditView.kt
    AdminWishlistItemEditView["AdminWishlistItemEditView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.UserWishlistsView features/ui/wishlist/src/jsMain/kotlin/ui/UserWishlistsView.kt
    UserWishlistsView["UserWishlistsView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistItemEditView features/ui/wishlist/src/jsMain/kotlin/ui/WishlistItemEditView.kt
    WishlistItemEditView["WishlistItemEditView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistItemView features/ui/wishlist/src/jsMain/kotlin/ui/WishlistItemView.kt
    WishlistItemView["WishlistItemView"]
    %% dev.inmo.wishlist.features.ui.booking.ui.BookingView features/ui/booking/src/jsMain/kotlin/ui/BookingView.kt
    BookingView["Inline gift reservation controls"]
    %% dev.inmo.wishlist.features.ui.users.ui.PasswordChangeView features/ui/users/src/jsMain/kotlin/ui/PasswordChangeView.kt
    PasswordPending["Password change"]
    %% dev.inmo.wishlist.features.ui.users.ui.PasswordChangeView features/ui/users/src/jsMain/kotlin/ui/PasswordChangeView.kt
    PasswordCompleted["Password changed"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistItemCopyView features/ui/wishlist/src/jsMain/kotlin/ui/WishlistItemCopyView.kt
    WishlistItemCopyView["WishlistItemCopyView"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/jsMain/kotlin/ui/AuthView.kt
    Login["Sign-in form"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/jsMain/kotlin/ui/AuthView.kt
    Register["Registration form"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/jsMain/kotlin/ui/AuthView.kt
    VerifyEmail["Pending email verification"]

    Launch -- "Open the Web app" --> ScaffoldView

    ScaffoldView -- "Mount the top slot" --> TopBarView
    ScaffoldView -- "Mount the sidebar slot" --> SidebarView
    ScaffoldView -- "Open My Lists at the root or an unrecognized URL with a stored session" --> WishlistsListView
    ScaffoldView -- "Open Discover at the root or an unrecognized URL while signed out" --> UsersListView
    ScaffoldView -- "Restore a recognized URL as a main stack rooted in Discover" --> UsersListView

    TopBarView -- "Mount the account control" --> AuthView

    Current -- "Click an earlier top-bar breadcrumb" --x Ancestor

    SidebarView -- "Click My Lists or Home while signed in" --x WishlistsListView
    SidebarView -- "Click Discover or Browse" --x UsersListView
    SidebarView -- "Click Reserved or Saved while signed in" --x MyPresentsBooksView
    SidebarView == "Click More in compact navigation" ==> SidebarMore
    SidebarView -- "Mount the signed-out account control, under More in compact navigation" --> AuthView
    SidebarView -- "Click Settings while signed in, under More in compact navigation" --x UserEditView
    SidebarView -- "Click Admin Panel as root, under More in compact navigation" --x AdminPanelView
    SidebarView -- "Click an owned wishlist, under More in compact navigation" --x WishlistView
    SidebarView -- "Click New list when signed in with at least one list, under More in compact navigation" --x WishlistEditView
    SidebarView -- "Click your profile while signed in, under More in compact navigation" --x UserView

    SidebarMore == "Click More again or outside the sidebar, press Escape, or cross the responsive breakpoint" ==> SidebarView

    WishlistsListView -- "Click a wishlist" --> WishlistView
    WishlistsListView -- "Click Create wishlist" --> WishlistEditView
    WishlistsListView -- "Click Profile when the signed-in profile is available" --> UserView

    AdminPanelView -- "Click Users" --> AdminUsersListView
    AdminPanelView -- "Click Wishlists" --> AdminWishlistsListView
    AdminPanelView -- "Select a recent user" --> AdminUserView

    AdminUsersListView -- "Click a user row" --> AdminUserView
    AdminUsersListView -- "Click Add User" --> AdminUserEditView

    AdminUserView -. "Click Back" .-> Previous
    AdminUserView -- "Click Edit" --> AdminUserEditView
    AdminUserView -- "Click one of the user’s wishlists" --> AdminWishlistView
    AdminUserView -- "Click Add Wishlist" --> AdminWishlistEditView

    AdminUserEditView -. "Click Back with no changes, confirm discard, finish saving, or sign out" .-> Previous

    AdminWishlistsListView -- "Click a wishlist row" --> AdminWishlistView
    AdminWishlistsListView -- "Click Create wishlist" --> AdminWishlistEditView

    AdminWishlistView -. "Click Back" .-> Previous
    AdminWishlistView -- "Click Edit wishlist" --> AdminWishlistEditView
    AdminWishlistView -- "Click Add item or click Edit on an existing item" --> AdminWishlistItemEditView

    AdminWishlistEditView -. "Click Back with no changes, confirm discard, finish saving, or sign out" .-> Previous

    AdminWishlistItemEditView -. "Click Back with no changes, confirm discard, finish saving, or sign out" .-> Previous

    UsersListView -- "Restore a user profile or its edit route" --> UserView
    UsersListView -- "Restore a user’s wishes route" --> UserWishlistsView
    UsersListView -- "Restore a wishlist or item route" --> WishlistView
    UsersListView -- "Restore the new wishlist route" --> WishlistEditView
    UsersListView -- "Open an exact password approval URL" --> PasswordPending
    UsersListView -- "Open the password completion URL" --> PasswordCompleted
    UsersListView -- "Click a user" --> UserWishlistsView
    UsersListView -- "Click My Profile while signed in" --> UserView

    UserView -- "Restore a profile edit route" --> UserEditView
    UserView -- "Click Edit as the owner or SuperAdmin" --> UserEditView
    UserView -- "Click Back through 760 CSS pixels or load a missing profile" --x UserWishlistsView

    WishlistView -- "Restore a wishlist edit route" --> WishlistEditView
    WishlistView -- "Restore the new item route" --> WishlistItemEditView
    WishlistView -- "Restore an item or item edit route" --> WishlistItemView
    WishlistView -- "Click Edit as the owner, under Options on compact screens" --> WishlistEditView
    WishlistView -- "Click a wishlist item" --> WishlistItemView
    WishlistView -- "Click Add item as the owner" --> WishlistItemEditView
    WishlistView -. "Load a missing wishlist and pop to the previous entry" .-> Previous

    WishlistItemView -- "Restore an item edit route" --> WishlistItemEditView
    WishlistItemView -- "Click Edit item as the owner" --> WishlistItemEditView
    WishlistItemView -- "Click Copy to my wishlist when signed in as a non-owner of the parent wishlist" --> WishlistItemCopyView
    WishlistItemView -- "Load a missing item, then drop to or replace with the parent wishlist" --x WishlistView
    WishlistItemView -- "Mount inline reservation controls when item details load for a signed-in non-owner of the parent wishlist" --> BookingView

    PasswordPending -- "Submit a new password and receive confirmation that it changed" --x PasswordCompleted
    PasswordPending -- "Click Continue if the pending page remains after submission stops" --x UsersListView

    PasswordCompleted -- "Click Continue from the confirmation page" --x UsersListView

    UserWishlistsView -- "Click a wish" --> WishlistItemView
    UserWishlistsView -- "Click the wishlist title through 760 CSS pixels or Open on desktop" --> WishlistView
    UserWishlistsView -- "Click Profile above 760 CSS pixels" --> UserView
    UserWishlistsView -- "Click Create wishlist as the owner" --> WishlistEditView
    UserWishlistsView -- "Click Add item on an owned wishlist" --> WishlistItemEditView

    UserEditView -. "Click Back with no changes, confirm discard, finish saving or deleting the profile, or sign out" .-> Previous

    WishlistEditView -. "Save, receive a delete rejection or exit create mode by clean Cancel, confirmed discard or sign-out" .-> Previous
    WishlistEditView -. "In edit mode, clean Cancel, confirmed discard or sign-out with matching detail directly below" .-> WishlistView
    WishlistEditView -- "Same edit exit with no adjacent match, return to earlier matching detail or replace editor" --x WishlistView
    WishlistEditView -. "Delete succeeds while editor is active, skip only an adjacent matching detail" .-> Previous

    WishlistItemEditView -- "In create mode, select Cancel and confirm any discard prompt, or sign out to return to the wishlist" --x WishlistView
    WishlistItemEditView -- "In edit mode, select Cancel and confirm any discard prompt, or sign out to return to the item" --x WishlistItemView
    WishlistItemEditView -. "Finish saving or deleting the item" .-> Previous

    WishlistItemCopyView -. "Select a destination wishlist and finish copying the item" .-> Previous
    WishlistItemCopyView -- "Click Create wishlist" --> WishlistEditView

    AuthView == "Click Log out and end the session" ==> AuthView
    AuthView == "Click Log in while signed out" ==> Login
    AuthView == "Click Register when registration is enabled in a wide layout" ==> Register

    Login == "Cancel the form or finish signing in" ==> AuthView
    Login == "Click the Register tab when registration is enabled" ==> Register

    Register == "Cancel the form or finish registration with an active session" ==> AuthView
    Register == "Submit registration and receive an email verification requirement" ==> VerifyEmail
    Register == "Click the Log in tab when registration is enabled" ==> Login

    VerifyEmail == "Dismiss the verification notice" ==> AuthView
```

```mermaid
---
title: Android
---
flowchart TB
    %% dev.inmo.wishlist.client.ClientAndroidPlugin client/android/src/main/kotlin/ClientAndroidPlugin.kt
    Launch["Launch"]
    %% dev.inmo.wishlist.features.ui.scaffold.ui.ScaffoldView features/ui/scaffold/src/androidJvmMain/kotlin/ui/ScaffoldView.kt
    ScaffoldView["ScaffoldView"]
    %% dev.inmo.wishlist.features.ui.topBar.ui.TopBarView features/ui/topBar/src/androidMain/kotlin/ui/TopBarView.kt
    TopBarView["TopBarView"]
    %% dev.inmo.wishlist.features.ui.users.ui.UsersListView features/ui/users/src/androidMain/kotlin/ui/UsersListView.kt
    UsersListView["UsersListView"]
    %% dev.inmo.wishlist.features.ui.serverUrl.ui.ServerUrlView features/ui/serverUrl/src/androidMain/kotlin/ui/ServerUrlView.kt
    ServerUrlView["ServerUrlView"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/androidMain/kotlin/ui/AuthView.kt
    AuthView["AuthView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.UserWishlistsView features/ui/wishlist/src/androidMain/kotlin/ui/UserWishlistsView.kt
    UserWishlistsView["UserWishlistsView"]
    %% dev.inmo.wishlist.features.ui.users.ui.UserView features/ui/users/src/androidMain/kotlin/ui/UserView.kt
    UserView["UserView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistItemView features/ui/wishlist/src/androidMain/kotlin/ui/WishlistItemView.kt
    WishlistItemView["WishlistItemView"]
    %% dev.inmo.wishlist.features.ui.booking.ui.BookingView features/ui/booking/src/androidMain/kotlin/ui/BookingView.kt
    BookingView["Inline gift reservation controls"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistView features/ui/wishlist/src/androidMain/kotlin/ui/WishlistView.kt
    WishlistView["WishlistView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistEditView features/ui/wishlist/src/androidMain/kotlin/ui/WishlistEditView.kt
    WishlistEditView["WishlistEditView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistItemEditView features/ui/wishlist/src/androidMain/kotlin/ui/WishlistItemEditView.kt
    WishlistItemEditView["WishlistItemEditView"]
    %% dev.inmo.wishlist.features.ui.users.ui.UserEditView features/ui/users/src/androidMain/kotlin/ui/UserEditView.kt
    UserEditView["UserEditView"]
    %% dev.inmo.wishlist.features.common.client.models.ViewConfig features/common/client/src/commonMain/kotlin/models/ViewConfig.kt
    Previous["Previous entry if present"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistItemCopyView features/ui/wishlist/src/androidMain/kotlin/ui/WishlistItemCopyView.kt
    WishlistItemCopyView["WishlistItemCopyView"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/androidMain/kotlin/ui/AuthView.kt
    Login["Sign-in form"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/androidMain/kotlin/ui/AuthView.kt
    Register["Registration form"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/androidMain/kotlin/ui/AuthView.kt
    VerifyEmail["Pending email verification"]
    %% dev.inmo.wishlist.features.ui.sidebar.ui.SidebarView features/ui/sidebar/src/androidMain/kotlin/ui/SidebarView.kt
    SidebarView["Bottom navigation"]
    %% dev.inmo.wishlist.features.ui.sidebar.ui.SidebarView features/ui/sidebar/src/androidMain/kotlin/ui/SidebarView.kt
    SidebarMore["More sheet"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistsListView features/ui/wishlist/src/androidMain/kotlin/ui/WishlistsListView.kt
    WishlistsListView["Home (My Lists)"]
    %% dev.inmo.wishlist.features.ui.booking.ui.MyPresentsBooksView features/ui/booking/src/androidMain/kotlin/ui/MyPresentsBooksView.kt
    MyPresentsBooksView["Saved (Reserved)"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminPanelView features/ui/adminPanel/src/androidMain/kotlin/ui/AdminPanelView.kt
    AdminPanelView["AdminPanelView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminUsersListView features/ui/adminPanel/src/androidMain/kotlin/ui/AdminUsersListView.kt
    AdminUsersListView["AdminUsersListView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminUserView features/ui/adminPanel/src/androidMain/kotlin/ui/AdminUserView.kt
    AdminUserView["AdminUserView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminUserEditView features/ui/adminPanel/src/androidMain/kotlin/ui/AdminUserEditView.kt
    AdminUserEditView["AdminUserEditView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistsListView features/ui/adminPanel/src/androidMain/kotlin/ui/AdminWishlistsListView.kt
    AdminWishlistsListView["AdminWishlistsListView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistView features/ui/adminPanel/src/androidMain/kotlin/ui/AdminWishlistView.kt
    AdminWishlistView["AdminWishlistView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistEditView features/ui/adminPanel/src/androidMain/kotlin/ui/AdminWishlistEditView.kt
    AdminWishlistEditView["AdminWishlistEditView"]
    %% dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistItemEditView features/ui/adminPanel/src/androidMain/kotlin/ui/AdminWishlistItemEditView.kt
    AdminWishlistItemEditView["AdminWishlistItemEditView"]

    Launch -- "Open the app" --> ScaffoldView

    ScaffoldView -- "Start with no saved address, before mounting slots" --> ServerUrlView
    ScaffoldView -- "Mount the top slot with a configured server" --> TopBarView
    ScaffoldView -- "Mount Browse as the initial main slot" --> UsersListView
    ScaffoldView -- "Mount the navigation slot below the main pane" --> SidebarView

    TopBarView -- "Mount the account control" --> AuthView

    SidebarView -- "Select Home with a resolved account" --x WishlistsListView
    SidebarView -- "Select Browse or lose the active account" --x UsersListView
    SidebarView -- "Select Saved with a resolved account" --x MyPresentsBooksView
    SidebarView == "Tap More" ==> SidebarMore

    SidebarMore == "Dismiss" ==> SidebarView
    SidebarMore -- "Tap Server" --> ServerUrlView
    SidebarMore -- "Tap Settings with a resolved account" --> UserEditView
    SidebarMore -- "Tap Admin Panel with an account and admin permission" --x AdminPanelView

    ServerUrlView -. "Cancel or press Back with a stored address and no save pending" .-> Previous
    ServerUrlView -- "Save an equivalent address as a guest and resume existing content" --x Previous
    ServerUrlView -- "Save a first or changed address as an idle guest and open fresh Browse" --x ScaffoldView
    ServerUrlView == "Reject invalid input or fail to write, keep draft for retry" ==> ServerUrlView

    WishlistsListView -- "Select a wishlist" --> WishlistView
    WishlistsListView -- "Create a wishlist as owner" --> WishlistEditView
    WishlistsListView -- "Open Profile when available" --> UserView
    WishlistsListView -- "Press system Back from Home" --x UsersListView

    MyPresentsBooksView -- "Press system Back from Saved" --x UsersListView

    UsersListView -- "Click a user" --> UserWishlistsView
    UsersListView -- "Click My Profile while signed in" --> UserView

    UserWishlistsView -- "Click a wish" --> WishlistItemView
    UserWishlistsView -- "Click a wishlist" --> WishlistView
    UserWishlistsView -- "Click Profile" --> UserView
    UserWishlistsView -- "Click Create wishlist as the owner" --> WishlistEditView
    UserWishlistsView -- "Click Add item on an owned wishlist" --> WishlistItemEditView
    UserWishlistsView -- "Click Back, dropping to Discover or replacing the current screen" --x UsersListView

    UserView -- "Click Edit profile when allowed" --> UserEditView
    UserView -- "Click Back or find that the profile no longer exists" --x UserWishlistsView

    UserEditView -. "Click Back with no changes, confirm discard, finish saving or deleting the profile, or sign out" .-> Previous

    WishlistView -- "Click Edit wishlist as the owner" --> WishlistEditView
    WishlistView -- "Click a wishlist item" --> WishlistItemView
    WishlistView -- "Click Add item as the owner" --> WishlistItemEditView
    WishlistView -- "Click Back with a known owner" --x UserWishlistsView
    WishlistView -. "Click Back without a known owner or find that the wishlist no longer exists" .-> Previous

    WishlistItemView -- "Click Edit item as the owner" --> WishlistItemEditView
    WishlistItemView -- "Click Copy to my wishlist when signed in as a non-owner of the parent wishlist" --> WishlistItemCopyView
    WishlistItemView -- "Click Back or find that the item no longer exists" --x WishlistView
    WishlistItemView -- "Mount for a loaded item with a known parent and signed-in non-owner" --> BookingView

    BookingView == "Reserve a free item or cancel own reservation and refresh" ==> BookingView

    WishlistEditView == "Save fails, keep draft for retry" ==> WishlistEditView
    WishlistEditView -. "Confirm save while active, receive a delete rejection or exit create mode by clean Back, confirmed discard or sign-out" .-> Previous
    WishlistEditView -. "In edit mode, clean Back, confirmed discard or sign-out with matching detail directly below" .-> WishlistView
    WishlistEditView -- "Same edit exit with no adjacent match, return to earlier matching detail or replace editor" --x WishlistView
    WishlistEditView -. "Delete succeeds while editor is active, skip only an adjacent matching detail" .-> Previous

    WishlistItemEditView == "Save fails, keep draft for retry" ==> WishlistItemEditView
    WishlistItemEditView -- "In create mode, click Back, confirm discard or sign out to return to the wishlist" --x WishlistView
    WishlistItemEditView -- "In edit mode, click Back, confirm discard or sign out to return to the item" --x WishlistItemView
    WishlistItemEditView -. "Confirm save while active or finish deleting the item" .-> Previous

    WishlistItemCopyView -. "Click Back or select a destination wishlist and finish copying the item" .-> Previous
    WishlistItemCopyView -- "Click Create wishlist" --> WishlistEditView

    AdminPanelView -- "Press system Back" --x UsersListView
    AdminPanelView -- "Click Users" --> AdminUsersListView
    AdminPanelView -- "Click Wishlists" --> AdminWishlistsListView
    AdminPanelView -- "Select a recent user" --> AdminUserView

    AdminUsersListView -- "Press system Back" --x AdminPanelView
    AdminUsersListView -- "Click a user row" --> AdminUserView
    AdminUsersListView -- "Click Add User" --> AdminUserEditView

    AdminUserView -. "Click Back" .-> Previous
    AdminUserView -- "Click Edit" --> AdminUserEditView
    AdminUserView -- "Click one of the user’s wishlists" --> AdminWishlistView
    AdminUserView -- "Click Add Wishlist" --> AdminWishlistEditView

    AdminUserEditView -. "Click Back with no changes, confirm discard, finish saving, or sign out" .-> Previous

    AdminWishlistsListView -- "Press system Back" --x AdminPanelView
    AdminWishlistsListView -- "Click a wishlist row" --> AdminWishlistView
    AdminWishlistsListView -- "Click Create wishlist" --> AdminWishlistEditView

    AdminWishlistView == "Confirm item deletion and reload items" ==> AdminWishlistView
    AdminWishlistView -. "Click Back" .-> Previous
    AdminWishlistView -- "Click Edit wishlist" --> AdminWishlistEditView
    AdminWishlistView -- "Click Add item or click Edit on an existing item" --> AdminWishlistItemEditView

    AdminWishlistEditView == "Save fails, keep draft for retry" ==> AdminWishlistEditView
    AdminWishlistEditView -. "Clean Back, confirm discard or save successfully while active" .-> Previous

    AdminWishlistItemEditView == "Save fails, keep draft for retry" ==> AdminWishlistItemEditView
    AdminWishlistItemEditView -. "Clean Back, confirm discard or save successfully while active" .-> Previous

    AuthView == "Logout fails, keep the account and offer retry" ==> AuthView
    AuthView -- "Log out and lose the active caller" --x UsersListView
    AuthView == "Click Log in while signed out" ==> Login
    AuthView == "Click Register when registration is available" ==> Register

    Login == "Cancel the form or finish signing in" ==> AuthView

    Register == "Cancel the form or finish registration with an active session" ==> AuthView
    Register == "Submit registration and receive an email verification requirement" ==> VerifyEmail

    VerifyEmail == "Dismiss the verification notice" ==> AuthView
```

```mermaid
---
title: Desktop (JVM)
---
flowchart TB
    %% dev.inmo.wishlist.client.ClientJVMPlugin client/src/jvmMain/kotlin/ClientJVMPlugin.kt
    Launch["Launch"]
    %% dev.inmo.wishlist.features.ui.scaffold.ui.ScaffoldView features/ui/scaffold/src/androidJvmMain/kotlin/ui/ScaffoldView.kt
    ScaffoldView["ScaffoldView"]
    %% dev.inmo.wishlist.features.ui.topBar.ui.TopBarView features/ui/topBar/src/jvmMain/kotlin/ui/TopBarView.kt
    TopBarView["TopBarView"]
    %% dev.inmo.wishlist.features.ui.users.ui.UsersListView features/ui/users/src/jvmMain/kotlin/ui/UsersListView.kt
    UsersListView["UsersListView"]
    %% dev.inmo.wishlist.features.ui.serverUrl.ui.ServerUrlView features/ui/serverUrl/src/jvmMain/kotlin/ui/ServerUrlView.kt
    ServerUrlView["ServerUrlView"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/jvmMain/kotlin/ui/AuthView.kt
    AuthView["AuthView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.UserWishlistsView features/ui/wishlist/src/jvmMain/kotlin/ui/UserWishlistsView.kt
    UserWishlistsView["UserWishlistsView"]
    %% dev.inmo.wishlist.features.ui.users.ui.UserView features/ui/users/src/jvmMain/kotlin/ui/UserView.kt
    UserView["UserView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistItemView features/ui/wishlist/src/jvmMain/kotlin/ui/WishlistItemView.kt
    WishlistItemView["WishlistItemView"]
    %% dev.inmo.wishlist.features.ui.booking.ui.BookingView features/ui/booking/src/jvmMain/kotlin/ui/BookingView.kt
    BookingView["Inline gift reservation controls"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistView features/ui/wishlist/src/jvmMain/kotlin/ui/WishlistView.kt
    WishlistView["WishlistView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistEditView features/ui/wishlist/src/jvmMain/kotlin/ui/WishlistEditView.kt
    WishlistEditView["WishlistEditView"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistItemEditView features/ui/wishlist/src/jvmMain/kotlin/ui/WishlistItemEditView.kt
    WishlistItemEditView["WishlistItemEditView"]
    %% dev.inmo.wishlist.features.ui.users.ui.UserEditView features/ui/users/src/jvmMain/kotlin/ui/UserEditView.kt
    UserEditView["UserEditView"]
    %% dev.inmo.wishlist.features.common.client.models.ViewConfig features/common/client/src/commonMain/kotlin/models/ViewConfig.kt
    Previous["Previous entry if present"]
    %% dev.inmo.wishlist.features.ui.wishlist.ui.WishlistItemCopyView features/ui/wishlist/src/jvmMain/kotlin/ui/WishlistItemCopyView.kt
    WishlistItemCopyView["WishlistItemCopyView"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/jvmMain/kotlin/ui/AuthView.kt
    Login["Sign-in form"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/jvmMain/kotlin/ui/AuthView.kt
    Register["Registration form"]
    %% dev.inmo.wishlist.features.ui.auth.ui.AuthView features/ui/auth/src/jvmMain/kotlin/ui/AuthView.kt
    VerifyEmail["Pending email verification"]

    Launch -- "Open the app" --> ScaffoldView

    ScaffoldView -- "Mount the top slot" --> TopBarView
    ScaffoldView -- "Mount the default users list" --> UsersListView
    ScaffoldView -- "Detect no saved server URL at startup" --> ServerUrlView

    TopBarView -- "Mount the account control" --> AuthView
    TopBarView -- "Click Server" --> ServerUrlView

    ServerUrlView -- "Save an accepted server URL and remove the server URL editor" --x ScaffoldView

    UsersListView -- "Click a user" --> UserWishlistsView
    UsersListView -- "Click My Profile while signed in" --> UserView

    UserWishlistsView -- "Click a wish" --> WishlistItemView
    UserWishlistsView -- "Click a wishlist" --> WishlistView
    UserWishlistsView -- "Click Profile" --> UserView
    UserWishlistsView -- "Click Create wishlist as the owner" --> WishlistEditView
    UserWishlistsView -- "Click Add item on an owned wishlist" --> WishlistItemEditView
    UserWishlistsView -- "Click Back, dropping to Discover or replacing the current screen" --x UsersListView

    UserView -- "Click Edit profile when allowed" --> UserEditView
    UserView -- "Click Back or find that the profile no longer exists" --x UserWishlistsView

    UserEditView -. "Click Back with no changes, confirm discard, finish saving or deleting the profile, or sign out" .-> Previous

    WishlistView -- "Click Edit wishlist as the owner" --> WishlistEditView
    WishlistView -- "Click a wishlist item" --> WishlistItemView
    WishlistView -- "Click Add item as the owner" --> WishlistItemEditView
    WishlistView -- "Click Back with a known owner" --x UserWishlistsView
    WishlistView -. "Click Back without a known owner or find that the wishlist no longer exists" .-> Previous

    WishlistItemView -- "Click Edit item as the owner" --> WishlistItemEditView
    WishlistItemView -- "Click Copy to my wishlist when signed in as a non-owner of the parent wishlist" --> WishlistItemCopyView
    WishlistItemView -- "Click Back or find that the item no longer exists" --x WishlistView
    WishlistItemView -- "Mount the inline reservation controls with the item details" --> BookingView

    WishlistEditView -. "Save, receive a delete rejection or exit create mode by clean Back, confirmed discard or sign-out" .-> Previous
    WishlistEditView -. "In edit mode, clean Back, confirmed discard or sign-out with matching detail directly below" .-> WishlistView
    WishlistEditView -- "Same edit exit with no adjacent match, return to earlier matching detail or replace editor" --x WishlistView
    WishlistEditView -. "Delete succeeds while editor is active, skip only an adjacent matching detail" .-> Previous

    WishlistItemEditView -- "In create mode, click Back, confirm discard or sign out to return to the wishlist" --x WishlistView
    WishlistItemEditView -- "In edit mode, click Back, confirm discard or sign out to return to the item" --x WishlistItemView
    WishlistItemEditView -. "Finish saving or deleting the item" .-> Previous

    WishlistItemCopyView -. "Click Back or select a destination wishlist and finish copying the item" .-> Previous
    WishlistItemCopyView -- "Click Create wishlist" --> WishlistEditView

    AuthView == "Click Log out and end the session" ==> AuthView
    AuthView == "Click Log in while signed out" ==> Login
    AuthView == "Click Register when registration is available" ==> Register

    Login == "Cancel the form or finish signing in" ==> AuthView

    Register == "Cancel the form or finish registration with an active session" ==> AuthView
    Register == "Submit registration and receive an email verification requirement" ==> VerifyEmail

    VerifyEmail == "Dismiss the verification notice" ==> AuthView
```
