package dev.inmo.wishlist.features.ui.wishlist.ui

import dev.inmo.micro_utils.coroutines.compose.StyleSheetsAggregator
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media as cssMedia
import org.jetbrains.compose.web.css.mediaMaxWidth

/**
 * Per-view stylesheet for [WishlistItemEditView] — holds the raw layout rules specific to the item-edit
 * form (the links editor) that do not belong in the shared design system
 * [dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet].
 *
 * Self-registers into the [StyleSheetsAggregator] from [init], so the single
 * `StyleSheetsAggregator.draw()` in `ClientJSPlugin` renders it reactively the first time the view
 * reads one of its class names — no per-call `Style(...)` needed. `var(--cs-*)` tokens resolve against
 * the `:root` block emitted by `CalmStudioStyleSheet` (same document).
 */
object WishlistItemEditStyleSheet : StyleSheet() {
    /** Screen-local compact form layout; shared components retain their other consumers' geometry. */
    val editor by style {
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            className(CalmStudioStyleSheet.input) style {
                property(
                    "min-width",
                    "0",
                )
                property(
                    "min-height",
                    "44px",
                )
            }
            className(CalmStudioStyleSheet.`form-row`) style {
                property(
                    "display",
                    "grid",
                )
                property(
                    "grid-template-columns",
                    "minmax(0, 1.65fr) minmax(0, 1fr)",
                )
            }
            className(CalmStudioStyleSheet.fieldset) style {
                property(
                    "min-width",
                    "0",
                )
            }
            className(CalmStudioStyleSheet.priopt) style {
                property(
                    "min-height",
                    "44px",
                )
            }
            className(CalmStudioStyleSheet.priopts) style {
                property(
                    "margin-bottom",
                    "10px",
                )
                property(
                    "display",
                    "grid",
                )
                property(
                    "grid-template-columns",
                    "repeat(2, minmax(0, 1fr))",
                )
            }
            className(CalmStudioStyleSheet.formactions) style {
                property(
                    "border-top",
                    "1px solid var(--cs-line-2)",
                )
                property(
                    "padding-top",
                    "20px",
                )
                property(
                    "flex-wrap",
                    "wrap",
                )
                "button" style {
                    property(
                        "min-height",
                        "44px",
                    )
                    property(
                        "padding-inline",
                        "10px",
                    )
                    property(
                        "justify-content",
                        "center",
                    )
                }
                "button:first-child" style {
                    property(
                        "flex",
                        "1",
                    )
                }
            }
        }
    }

    /** Keep both decisions reachable when the viewport is shorter than the confirmation. */
    val confirmation by style {
        property(
            "color",
            "inherit",
        )
        property(
            "border",
            "0",
        )
        property(
            "padding",
            "0",
        )
        property(
            "overflow",
            "visible",
        )
        (self + selector("::backdrop")) style {
            property(
                "background",
                "transparent",
            )
        }
        className(CalmStudioStyleSheet.mfoot) style {
            property(
                "flex-wrap",
                "wrap",
            )
        }
        className(CalmStudioStyleSheet.modal) style {
            property(
                "max-height",
                "calc(100dvh - 40px)",
            )
            property(
                "overflow-y",
                "auto",
            )
        }
    }

    /** One already-added link row: the link text on the left, the remove button on the right. */
    val linkRow by style {
        property("display", "flex")
        property("align-items", "center")
        property("gap", "8px")
        property("margin-bottom", "6px")
        property(
            "border-bottom",
            "1px solid var(--cs-line-2)",
        )
        property(
            "padding-bottom",
            "6px",
        )
    }

    /** Link display text inside a [linkRow]; takes the remaining width and stays shrinkable. */
    val linkText by style {
        property("flex", "1")
        property("min-width", "0")
        property(
            "overflow-wrap",
            "anywhere",
        )
    }

    /** The add-link input row holding the title input, the url input and the add button. */
    val addLinkRow by style {
        property("display", "flex")
        property("gap", "8px")
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property(
                    "flex-direction",
                    "column",
                )
            }
        }
    }

    /** Separates the attachment section from the item details. */
    val attachments by style {
        property(
            "border-top",
            "1px solid var(--cs-line-2)",
        )
        property(
            "padding-top",
            "20px",
        )
    }

    /** Inline error shown under the links when two or more links share the same url. */
    val dupError by style {
        property("color", "var(--cs-danger)")
        property("font-size", "12px")
        property("margin-top", "6px")
    }

    /** Top spacing for the custom-priority weight input shown under the priority options. */
    val customWeight by style {
        property("margin-top", "8px")
    }

    /** Wrapping flex grid of attached-image thumbnails. */
    val imageGrid by style {
        property("display", "flex")
        property("flex-wrap", "wrap")
        property("gap", "8px")
        property("margin-bottom", "8px")
    }

    /** One image cell — positioning context for its overlaid remove button. */
    val imageCell by style {
        property("position", "relative")
    }

    /** Attached-image thumbnail (fixed square, cropped to cover). */
    val imageThumb by style {
        property("width", "96px")
        property("height", "96px")
        property("object-fit", "cover")
        property("border-radius", "10px")
    }

    /** Remove button overlaid in the top-right corner of an [imageCell]. */
    val imageRemove by style {
        property("position", "absolute")
        property("top", "4px")
        property("right", "4px")
    }

    init {
        StyleSheetsAggregator.addStyleSheet(this)
    }
}
