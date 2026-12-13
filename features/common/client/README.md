# Common client

This multiplatform module owns shared client navigation models, HTTP client setup,
utilities and UI components. Its public navigation and component interfaces are
listed in the [common feature guide](../README.md). It depends on common models,
navigation, Koin, Ktor and Compose. Platform source sets supply their respective
client engines and UI implementations. HTTP configurators are collected by the
client plugin, and the Web client registers `CalmStudioStyleSheet` at startup.

The Web stylesheet owns `adminWishlists` and `adminWishlistRow` styles scoped to
the admin wishlist screen. They provide compact header layout, wrapping titles,
owner pill placement and button interaction states. The admin view renders
ViewModel state and delegates selection and creation to the ViewModel. See the [admin panel guide](../../ui/adminPanel/README.md).

Run `./gradlew :wishlist.features.ui.adminPanel:jsBrowserTest` for client unit
checks and `./gradlew browserTest` for the served Web scenario. See the
[browser test guide](../../../browserTests/README.md) for prerequisites and artifacts.
