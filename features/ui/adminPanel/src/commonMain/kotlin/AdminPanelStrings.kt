package dev.inmo.wishlist.features.ui.adminPanel

import dev.inmo.micro_utils.language_codes.IetfLang
import dev.inmo.micro_utils.strings.buildStringResource
import dev.inmo.wishlist.features.common.client.CommonStrings

/** Localized strings for all admin panel screens. */
object AdminPanelStrings {
    val title = buildStringResource("Admin Panel") { IetfLang.Russian("Панель администратора") }
    val usersSection = buildStringResource("Users") { IetfLang.Russian("Пользователи") }
    val wishlistsSection = buildStringResource("Wishlists") { IetfLang.Russian("Списки желаний") }
    val loading = buildStringResource("Loading...") { IetfLang.Russian("Загрузка...") }
    val backButton = buildStringResource("Back") { IetfLang.Russian("Назад") }
    val saveButton = CommonStrings.save
    val addButton = buildStringResource("Add") { IetfLang.Russian("Добавить") }
    val editButton = buildStringResource("Edit") { IetfLang.Russian("Изменить") }
    val deleteButton = buildStringResource("Delete") { IetfLang.Russian("Удалить") }
    val cancelButton = CommonStrings.cancel
    val confirmButton = buildStringResource("Confirm") { IetfLang.Russian("Подтвердить") }

    // Users
    val usersListTitle = buildStringResource("All Users") { IetfLang.Russian("Все пользователи") }
    val addUserButton = buildStringResource("Add User") { IetfLang.Russian("Добавить пользователя") }
    val emptyUsers = buildStringResource("No users found.") { IetfLang.Russian("Пользователи не найдены.") }
    val newUserTitle = buildStringResource("New User") { IetfLang.Russian("Новый пользователь") }
    val editUserTitle = buildStringResource("Edit User") { IetfLang.Russian("Изменить пользователя") }
    val usernameLabel = buildStringResource("Username") { IetfLang.Russian("Имя пользователя") }
    val passwordLabel = buildStringResource("Password") { IetfLang.Russian("Пароль") }
    val userWishlistsSection = buildStringResource("Wishlists") { IetfLang.Russian("Списки желаний") }
    val addWishlistForUserButton = buildStringResource("Add Wishlist") { IetfLang.Russian("Добавить список") }
    val noWishlistsForUser = buildStringResource("No wishlists.") { IetfLang.Russian("Списков нет.") }

    // Wishlists
    val wishlistsListTitle = buildStringResource("All Wishlists") { IetfLang.Russian("Все списки желаний") }
    val addWishlistButton = buildStringResource("Add Wishlist") { IetfLang.Russian("Добавить список желаний") }
    val emptyWishlists = buildStringResource("No wishlists found.") { IetfLang.Russian("Списки желаний не найдены.") }
    val newWishlistTitle = buildStringResource("New Wishlist") { IetfLang.Russian("Новый список желаний") }
    val editWishlistTitle = buildStringResource("Edit Wishlist") { IetfLang.Russian("Изменить список желаний") }
    val wishlistTitleLabel = buildStringResource("Title") { IetfLang.Russian("Название") }
    val ownerLabel = buildStringResource("Owner") { IetfLang.Russian("Владелец") }
    val selectOwner = buildStringResource("Select owner...") { IetfLang.Russian("Выберите владельца...") }
    val itemsSection = buildStringResource("Items") { IetfLang.Russian("Элементы") }
    val addItemButton = buildStringResource("Add Item") { IetfLang.Russian("Добавить элемент") }
    val emptyItems = buildStringResource("No items.") { IetfLang.Russian("Элементов нет.") }

    // Wishlist items
    val newItemTitle = buildStringResource("New Item") { IetfLang.Russian("Новый элемент") }
    val editItemTitle = buildStringResource("Edit Item") { IetfLang.Russian("Изменить элемент") }
    val itemTitleLabel = buildStringResource("Title") { IetfLang.Russian("Название") }
    val itemPriceLabel = buildStringResource("Approximate price") { IetfLang.Russian("Примерная цена") }
    val itemPriceUnitsLabel = buildStringResource("Currency/units") { IetfLang.Russian("Валюта/единицы") }
    val itemDescriptionLabel = buildStringResource("Description") { IetfLang.Russian("Описание") }

    // Discard confirm
    val confirmDiscardTitle = buildStringResource("Discard changes?") { IetfLang.Russian("Отменить изменения?") }
    val confirmDiscardMessage = buildStringResource("Unsaved changes will be lost.") { IetfLang.Russian("Несохранённые изменения будут потеряны.") }

    val ownerIdLabel = buildStringResource("Owner ID") { IetfLang.Russian("ID владельца") }

    // Email feature
    /** Dashboard heading for the live registered-user list. */
    val dashboardUsersSection = buildStringResource("Registered users") {
        IetfLang.Russian("Зарегистрированные пользователи")
    }

    /** Web dashboard heading for the newest registered users. */
    val recentUsersSection = buildStringResource("Recent users") {
        IetfLang.Russian("Недавние пользователи")
    }

    /** Empty-state text for the dashboard user list. */
    val dashboardUsersEmpty = buildStringResource("No registered users found.") {
        IetfLang.Russian("Зарегистрированные пользователи не найдены.")
    }

    /** Error-state text for a failed dashboard user-list request. */
    val dashboardUsersLoadFailed = buildStringResource("Could not load registered users.") {
        IetfLang.Russian("Не удалось загрузить зарегистрированных пользователей.")
    }

    /** Retry action for a failed dashboard user-list request. */
    val retryButton = buildStringResource("Retry") { IetfLang.Russian("Повторить") }

    /** Section heading for the test-email form on the admin dashboard. */
    val sendTestEmailSection = buildStringResource("Send test email") {
        IetfLang.Russian("Отправить тестовое письмо")
    }

    /** Label for the recipient input in the test-email form. */
    val sendTestEmailRecipientLabel = buildStringResource("SMTP test recipient") {
        IetfLang.Russian("Получатель теста SMTP")
    }

    /** Explains that the entered address receives only the SMTP test message. */
    val sendTestEmailExplanation = buildStringResource(
        "Send a test message to this address. It is the SMTP test recipient and does not change any account email."
    ) {
        IetfLang.Russian(
            "Отправьте тестовое письмо на этот адрес. Адрес используется только как получатель теста SMTP и не меняет email аккаунтов."
        )
    }

    /** Status shown instead of the SMTP form when delivery is unavailable. */
    val sendTestEmailUnavailable = buildStringResource("SMTP email delivery is not configured.") {
        IetfLang.Russian("Отправка SMTP-почты не настроена.")
    }

    /** Label for the send button in the test-email form. */
    val sendTestEmailButton = buildStringResource("Send") { IetfLang.Russian("Отправить") }

    /** Busy label while the SMTP test request is in flight. */
    val sendTestEmailSending = buildStringResource("Sending...") { IetfLang.Russian("Отправка...") }

    /** Feedback shown after a successful test-email delivery. */
    val sendTestEmailSuccess = buildStringResource("Test email sent.") {
        IetfLang.Russian("Тестовое письмо отправлено.")
    }

    /** Feedback shown after a failed test-email delivery attempt. */
    val sendTestEmailFailure = buildStringResource("Failed to send test email.") {
        IetfLang.Russian("Не удалось отправить тестовое письмо.")
    }

    /** Validation hint shown when the entered address is not a valid email. */
    val sendTestEmailInvalid = buildStringResource("Invalid email address.") {
        IetfLang.Russian("Некорректный адрес.")
    }
}
