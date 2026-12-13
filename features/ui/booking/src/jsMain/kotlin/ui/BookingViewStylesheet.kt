package dev.inmo.wishlist.features.ui.booking.ui

import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.css.minHeight
import org.jetbrains.compose.web.css.px

/** Keeps booking controls in the host action bar's normal flow on desktop. */
internal object BookingViewStylesheet : StyleSheet() {
    /** Shares the compact row between status and action, allowing long translations to break. */
    val controls by style {
        property(
            "display",
            "contents",
        )

        media(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property(
                    "display",
                    "flex",
                )
                property(
                    "align-items",
                    "center",
                )
                property(
                    "justify-content",
                    "space-between",
                )
                property(
                    "width",
                    "100%",
                )
                property(
                    "gap",
                    "8px",
                )
                property(
                    "overflow-wrap",
                    "anywhere",
                )
            }

            className(CalmStudioStyleSheet.btn) style {
                minHeight(44.px)
                property(
                    "padding-inline",
                    "10px",
                )
                property(
                    "white-space",
                    "normal",
                )
            }

            className(CalmStudioStyleSheet.pill) style {
                minHeight(28.px)
            }
        }
    }
}
