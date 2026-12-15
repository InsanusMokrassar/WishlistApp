package dev.inmo.wishlist.features.ui.sidebar.ui

import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.ui.adminPanel.ui.AdminPanelViewConfig
import dev.inmo.wishlist.features.ui.adminPanel.ui.AdminUserEditViewConfig
import dev.inmo.wishlist.features.ui.adminPanel.ui.AdminUsersListViewConfig
import dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistEditViewConfig
import dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistItemEditViewConfig
import dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistsListViewConfig
import dev.inmo.wishlist.features.ui.booking.ui.MyPresentsBooksViewConfig
import dev.inmo.wishlist.features.ui.users.ui.UserEditViewConfig
import dev.inmo.wishlist.features.ui.users.ui.UsersListViewConfig
import dev.inmo.wishlist.features.ui.wishlist.ui.WishlistEditViewConfig
import dev.inmo.wishlist.features.ui.wishlist.ui.WishlistItemEditViewConfig
import dev.inmo.wishlist.features.ui.wishlist.ui.WishlistViewConfig
import dev.inmo.wishlist.features.ui.wishlist.ui.WishlistsListViewConfig
import dev.inmo.wishlist.features.users.common.models.UserId
import dev.inmo.wishlist.features.wishlist.common.models.WishlistId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Checks Android-specific Back and editor admission with real route configurations. */
class PhoneNavigationTest {
    /** Editors hide shortcuts and retain Back to handle unsaved drafts. */
    @Test
    fun editorsRetainBack() {
        val editors = listOf(
            UserEditViewConfig(UserId(1L)),
            WishlistEditViewConfig(null),
            WishlistItemEditViewConfig(
                null,
                WishlistId(1L),
            ),
            AdminUserEditViewConfig(null),
            AdminWishlistEditViewConfig(null),
            AdminWishlistItemEditViewConfig(
                null,
                WishlistId(1L),
            ),
        )
        for (editor in editors) {
            val stack = listOf(
                UsersListViewConfig(),
                editor,
            )
            assertNull(phoneSection(stack))
            assertNull(back(stack))
        }
    }

    /** Back exits Browse, opens Browse from other roots and leaves details to their own handlers. */
    @Test
    fun rootsAndNestedDestinations() {
        assertNull(back(listOf(UsersListViewConfig())))
        for (root in listOf(
            WishlistsListViewConfig(),
            MyPresentsBooksViewConfig(),
            AdminPanelViewConfig(),
        )) {
            assertEquals(
                SidebarSection.Discover,
                back(listOf(root)),
            )
        }
        val nested = listOf(
            WishlistsListViewConfig(),
            WishlistViewConfig(WishlistId(2L)),
        )
        assertEquals(
            SidebarSection.MyLists,
            phoneSection(nested),
        )
        assertNull(back(nested))
    }

    /** Both administration directories return to the dashboard. */
    @Test
    fun adminDirectoriesReturnToDashboard() {
        for (directory in listOf(
            AdminUsersListViewConfig(),
            AdminWishlistsListViewConfig(),
        )) {
            val stack = listOf(
                AdminPanelViewConfig(),
                directory,
            )
            assertEquals(
                SidebarSection.Admin,
                back(stack),
            )
        }
    }

    /** Resolves a platform fallback from the same stack as the current section. */
    private fun back(stack: List<ViewConfig>) = phoneBackDestination(
        stack,
        phoneSection(stack),
    )
}
