package dev.inmo.wishlist.features.ui.auth.ui

import androidx.compose.runtime.Composable
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import dev.inmo.wishlist.features.common.client.ui.components.ModalHeader
import kotlinx.browser.document
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.ElementBuilder
import org.jetbrains.compose.web.dom.TagElement
import org.w3c.dom.HTMLDialogElement
import org.w3c.dom.HTMLElement

/**
 * Opens credentials in the browser's modal layer and focuses the username field.
 * Escape and backdrop clicks ask [onDismiss] to close the form through its ViewModel.
 * Closing the dialog releases the modal layer and returns focus to the element that opened it.
 */
@Composable
internal fun AuthCredentialsDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    TagElement(
        elementBuilder = ElementBuilder.createBuilder<HTMLDialogElement>("dialog"),
        applyAttrs = {
            classes(
                CalmStudioStyleSheet.modal,
                CalmStudioStyleSheet.authCredentialsDialog,
            )
            // Keep dialog attributes stable so Compose preserves the browser-managed open attribute.
            attr(
                "aria-labelledby",
                "auth-dialog-title",
            )
            onClick {
                if (it.target == it.currentTarget) onDismiss()
            }
            addEventListener("cancel") {
                it.preventDefault()
                onDismiss()
            }
            ref { dialog ->
                val opener = document.activeElement as? HTMLElement
                dialog.showModal()
                (dialog.querySelector("#auth-username") as? HTMLElement)?.focus()
                onDispose {
                    dialog.close()
                    if (opener?.isConnected == true) opener.focus()
                }
            }
        },
    ) {
        Div({
            id("auth-dialog-title")
        }) {
            ModalHeader(title)
        }
        content()
    }
}
