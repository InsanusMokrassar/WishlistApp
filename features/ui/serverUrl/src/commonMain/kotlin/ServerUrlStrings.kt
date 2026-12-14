package dev.inmo.wishlist.features.ui.serverUrl

import dev.inmo.micro_utils.language_codes.IetfLang
import dev.inmo.micro_utils.strings.buildStringResource
import dev.inmo.wishlist.features.common.client.CommonStrings

/** Localized strings for the server URL editor screen. */
object ServerUrlStrings {
    /** Screen title. */
    val title = buildStringResource("Server address") {
        IetfLang.Russian("Адрес сервера")
    }

    /** Placeholder for the URL input field. */
    val urlPlaceholder = buildStringResource("https://example.com") {
        IetfLang.Russian("https://example.com")
    }

    /** Explains how to unlock the address editor. */
    val signOutToEdit = buildStringResource("Log out before changing the server address.") {
        IetfLang.Russian("Выйдите из аккаунта, чтобы изменить адрес сервера.")
    }

    /** Explains that the address was not accepted and can be retried. */
    val saveFailed = buildStringResource("Could not save the server address. Check it and try again.") {
        IetfLang.Russian("Не удалось сохранить адрес сервера. Проверьте адрес и повторите попытку.")
    }

    /** Save button caption. */
    val saveButton = CommonStrings.save
}
