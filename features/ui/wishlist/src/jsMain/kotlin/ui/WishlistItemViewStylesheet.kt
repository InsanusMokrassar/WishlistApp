package dev.inmo.wishlist.features.ui.wishlist.ui

import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import org.jetbrains.compose.web.css.*

/** Installed by [WishlistItemView] for the lifetime of its detail layout. */
object WishlistItemViewStylesheet : StyleSheet() {
    /** Let grid columns shrink even with intrinsic image sizes and unbroken links. */
    val screen by style {
        property(
            "overflow-wrap",
            "anywhere",
        )
    }

    /** Anchor the position indicator to the displayed photo. */
    val preview by style {
        position(Position.Relative)
        "img" style {
            display(DisplayStyle.Block)
        }
    }

    /** Keep the position legible on light and dark photographs. */
    val counter by style {
        position(Position.Absolute)
        bottom(10.px)
        right(12.px)
        property(
            "padding",
            "4px 10px",
        )
        borderRadius(32.px)
        property(
            "background",
            "white",
        )
        property(
            "color",
            "var(--cs-ink)",
        )
        fontSize(12.px)
        property(
            "font-weight",
            "700",
        )
    }

    /** Five slots fit between the gutters. Extra photos scroll within the padded focus area. */
    val thumbStrip by style {
        display(DisplayStyle.Flex)
        property(
            "gap",
            "8px",
        )
        property(
            "margin",
            "6px -4px -4px",
        )
        padding(4.px)
        property(
            "overflow-x",
            "auto",
        )
        "button" style {
            property(
                "flex",
                "0 0 calc((100% - 32px) / 5)",
            )
            minWidth(44.px)
            property(
                "aspect-ratio",
                "1",
            )
            position(Position.Relative)
            property(
                "border",
                "none",
            )
            padding(0.px)
            borderRadius(10.px)
            property(
                "cursor",
                "pointer",
            )
        }
        "button[aria-pressed=true]" style {
            property(
                "outline",
                "2px solid var(--cs-accent)",
            )
            property(
                "outline-offset",
                "2px",
            )
        }
        "button:focus-visible img" style {
            property(
                "outline",
                "2px solid var(--cs-ink)",
            )
            property(
                "outline-offset",
                "-3px",
            )
        }
        "img" style {
            position(Position.Absolute)
            property(
                "inset",
                "0",
            )
            width(100.percent)
            height(100.percent)
            property(
                "object-fit",
                "cover",
            )
            property(
                "border-radius",
                "inherit",
            )
        }
    }

    /** Leave room below priority even when no actions are available. */
    val priorityRow by style {
        display(DisplayStyle.Flex)
        marginBottom(16.px)
    }

    /** Keep currency beside short prices and wrap longer conversions. */
    val priceRow by style {
        display(DisplayStyle.Flex)
        alignItems(AlignItems.Center)
        justifyContent(JustifyContent.SpaceBetween)
        flexWrap(FlexWrap.Wrap)
        property(
            "gap",
            "8px",
        )
        "select" style {
            maxWidth(100.percent)
            minHeight(44.px)
        }
    }

    init {
        val calm = CalmStudioStyleSheet
        val detail = ".$screen .${calm.detail}"
        val actions = "$detail .${calm.actbar}"
        "$detail > div" style {
            minWidth(0.px)
        }
        actions style {
            flexWrap(FlexWrap.Wrap)
            property(
                "margin",
                "0 0 22px",
            )
        }
        "$detail .${calm.linkrow} svg" style {
            property(
                "margin-left",
                "auto",
            )
            property(
                "flex-shrink",
                "0",
            )
        }

        media(mediaMaxWidth(calm.compactMaxWidth)) {
            detail style {
                property(
                    "padding-inline",
                    "4px",
                )
                property(
                    "--cs-h-detail",
                    "25px",
                )
            }
            actions style {
                flexDirection(FlexDirection.Column)
                alignItems(AlignItems.FlexStart)
            }
            "$detail h1" style {
                property(
                    "line-height",
                    "1.18",
                )
            }
            "$actions > button" style {
                justifyContent(JustifyContent.Center)
                width(100.percent)
                minHeight(44.px)
                property(
                    "white-space",
                    "normal",
                )
            }
        }
    }
}
