package dev.inmo.wishlist.features.ui.wishlist.ui

import kotlinx.coroutines.flow.MutableStateFlow
import dev.inmo.micro_utils.coroutines.MutableRedeliverStateFlow
import dev.inmo.micro_utils.coroutines.launchLoggingDropExceptions
import dev.inmo.micro_utils.coroutines.subscribeLoggingDropExceptions
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.core.onResumeFlow
import dev.inmo.navigation.mvvm.ViewModel
import dev.inmo.micro_utils.common.MPPFile
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.utils.attemptEditorWrite
import dev.inmo.wishlist.features.common.client.utils.subscribeOnLoggedOut
import dev.inmo.wishlist.features.common.common.models.Amount
import dev.inmo.wishlist.features.files.common.models.FileId
import dev.inmo.wishlist.features.wishlist.common.models.NewWishlistItem
import dev.inmo.wishlist.features.wishlist.common.models.Priority
import dev.inmo.wishlist.features.wishlist.common.models.WishlistItemLink
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch

/** Price and quantity selected for saving, with a flag for disclosing conversions in the form. */
internal data class ItemPriceDecision(
    val quantity: UInt,
    val price: Amount?,
    val showPreview: Boolean,
)

/** Selects an exact or safely reduced legacy price for the same quantity submitted on save. */
internal fun itemPriceDecision(
    input: String,
    quantityInput: String,
): ItemPriceDecision {
    val text = input.trim()
    val quantity = quantityInput.trim().toUIntOrNull()?.coerceAtLeast(1u) ?: 1u
    val legacy = text.toDoubleOrNull()?.takeIf {
        it.isFinite()
    }?.let {
        Amount(it)
    }
    val exact = exactItemPrice(text)?.takeIf {
        legacy != null && it.decimalPlaces <= legacy.decimalPlaces && it.fitsQuantity(quantity)
    }
    if (exact != null) {
        return ItemPriceDecision(
            quantity,
            exact,
            false,
        )
    }
    var fallback = legacy
    while (fallback != null && !fallback.fitsQuantity(quantity) && fallback.decimalPlaces > 0) {
        fallback = fallback.copy(
            decimalPart = fallback.decimalPart / 10uL,
            decimalPlaces = fallback.decimalPlaces - 1,
        )
    }
    return ItemPriceDecision(
        quantity,
        fallback?.takeIf {
            it.fitsQuantity(quantity)
        },
        text.isNotBlank(),
    )
}

/** Checks the scaled magnitude against the multiplication budget without forming an overflowing product. */
private fun Amount.fitsQuantity(quantity: UInt): Boolean {
    val budget = ULong.MAX_VALUE / quantity.toULong()
    var scale = 1uL
    repeat(decimalPlaces) {
        scale *= 10uL
    }
    return decimalPart <= budget && integerPart <= (budget - decimalPart) / scale
}

/** Ordinary signed decimal notation, with the fractional digits captured separately. */
private val itemPricePattern = Regex("^(-?[0-9]+)(?:\\.([0-9]*))?$")

/** Restricts the decimal scale and whole part to the bounds of the existing numeric conversion. */
internal fun exactItemPrice(text: String): Amount? {
    val match = itemPricePattern.matchEntire(text) ?: return null
    val whole = match.groupValues[1].toIntOrNull() ?: return null
    val decimals = match.groupValues[2].trimEnd('0')
    if (decimals.length > 14 || whole == Int.MIN_VALUE) {
        return null
    }
    // Keep the original sign for fractions between -1 and 0.
    val signedWhole = if (whole == 0 && decimals.isNotEmpty()) match.groupValues[1] else whole.toString()
    return Amount.fromString(signedWhole + if (decimals.isEmpty()) "" else ".$decimals")
}

/**
 * ViewModel for the wishlist item create/edit screen.
 *
 * When [WishlistItemEditViewConfig.wishlistItemId] is null, operates in create mode.
 * When non-null, loads the existing item and pre-fills all fields.
 *
 * [priceState] holds decimal text. Save and preview use bounded exact parsing and the effective
 * quantity; other finite inputs use the legacy numeric conversion, reducing fractional precision
 * when necessary to avoid quantity overflow. Blank, invalid or unsafe prices become `null`.
 *
 * Back navigation shows a discard-changes confirmation modal when [isDirtyState] is `true`.
 * Navigation side-effects are delegated to [interactor].
 *
 * On logout this screen exits unconditionally to its non-edit view, bypassing the dirty-changes
 * confirm dialog. Both CREATE and EDIT modes call
 * [WishlistItemEditViewInteractor.onNavigateBackToParent], which routes internally:
 * EDIT → item read view ([WishlistItemViewConfig]); CREATE → containing wishlist detail
 * ([WishlistViewConfig]).
 *
 * @param node Navigation node this ViewModel is bound to.
 * @param model Wishlist data source.
 * @param interactor Navigation delegate for this screen.
 */
class WishlistItemEditViewModel(
    private val node: NavigationNode<WishlistItemEditViewConfig, ViewConfig>,
    private val model: WishlistsModel,
    private val interactor: WishlistItemEditViewInteractor
) : ViewModel<ViewConfig>(node) {
    /** `true` when this screen is in create mode (no existing item id). */
    val isCreating: Boolean = node.config.wishlistItemId == null

    private val _titleState = MutableRedeliverStateFlow("")

    /** Current value of the title input field. */
    val titleState = _titleState.asStateFlow()

    private val _backLabelState = MutableRedeliverStateFlow<String?>(null)

    /**
     * Label for the contextual Back button. In EDIT mode Back replaces this screen with the item's
     * read view, so the label is that item's title; in CREATE mode Back replaces it with the
     * containing wishlist's detail screen, so the label is the wishlist's title. Both are resolved
     * when the form's initial data loads. `null` until resolved — the view then falls back to the
     * generic back string.
     */
    val backLabelState = _backLabelState.asStateFlow()

    private val _descriptionState = MutableRedeliverStateFlow("")

    /** Current value of the description input field. */
    val descriptionState = _descriptionState.asStateFlow()

    private val _amountState = MutableRedeliverStateFlow("1")

    /** Current desired quantity as a string; always represents a value `>= 1`. */
    val amountState = _amountState.asStateFlow()

    private val _priceState = MutableRedeliverStateFlow("")

    /** Current price as decimal string; blank means no price. */
    val priceState = _priceState.asStateFlow()

    private val _priceUnitsState = MutableRedeliverStateFlow("")

    /** Current currency or units label. */
    val priceUnitsState = _priceUnitsState.asStateFlow()

    private val _priorityState = MutableRedeliverStateFlow<Priority>(Priority.Medium)

    /** Currently selected item [Priority]; defaults to [Priority.Medium]. */
    val priorityState = _priorityState.asStateFlow()

    private val _linksState = MutableRedeliverStateFlow<List<WishlistItemLink>>(emptyList())

    /** Current list of external links (each with a url and optional title). */
    val linksState = _linksState.asStateFlow()

    private val _newLinkState = MutableRedeliverStateFlow("")

    /** Url currently typed in the "add link" input field. */
    val newLinkState = _newLinkState.asStateFlow()

    private val _newLinkTitleState = MutableRedeliverStateFlow("")

    /** Optional title currently typed in the "add link" title input field. */
    val newLinkTitleState = _newLinkTitleState.asStateFlow()

    private val _imageIdsState = MutableRedeliverStateFlow<List<FileId>>(emptyList())

    /** Ids of images attached to the item, in display order. */
    val imageIdsState = _imageIdsState.asStateFlow()

    private val _uploadingImageState = MutableRedeliverStateFlow(false)

    /** `true` while an image upload is in flight. */
    val uploadingImageState = _uploadingImageState.asStateFlow()

    private val _isDirtyState = MutableRedeliverStateFlow(false)

    /** `true` when any field has been modified since the screen was opened. */
    val isDirtyState = _isDirtyState.asStateFlow()

    private val _loadingState = MutableStateFlow(false)

    /** `true` while a network request is in flight. */
    val loadingState = _loadingState.asStateFlow()

    /** Prevents a second write while a confirmed edit awaits navigation. */
    private val saveCompleted = MutableStateFlow(false)

    /** Signals that the last mutation failed and the current draft can be retried. */
    private val _saveFailed = MutableStateFlow(false)

    /** Whether to show the retry message for this draft. */
    val saveFailed = _saveFailed.asStateFlow()

    private val _showConfirmDialogState = MutableRedeliverStateFlow(false)

    /** `true` when the discard-changes confirmation dialog should be visible. */
    val showConfirmDialogState = _showConfirmDialogState.asStateFlow()

    private val _showDeleteDialogState = MutableRedeliverStateFlow(false)

    /** `true` when the delete-item confirmation dialog should be visible. */
    val showDeleteDialogState = _showDeleteDialogState.asStateFlow()

    /** `true` when this screen edits an existing item and may therefore offer deletion. */
    val canDelete: Boolean = !isCreating

    init {
        var inited = false
        merge(flowOf(Unit), node.onResumeFlow).takeWhile { inited == false }.subscribeLoggingDropExceptions(scope) {
            node.config.wishlistItemId?.let { itemId ->
                _loadingState.value = true
                try {
                    val item = model.getWishlistItems(node.config.wishlistId).find { it.id == itemId }
                    if (item != null) {
                        _titleState.value = item.title
                        _backLabelState.value = item.title
                        _amountState.value = item.amount.toString()
                        _descriptionState.value = item.description
                        _priceState.value = item.approximatePrice?.toString() ?: ""
                        _priceUnitsState.value = item.priceUnits
                        _linksState.value = item.links
                        _priorityState.value = item.priority
                        _imageIdsState.value = item.imageIds
                    }
                } finally {
                    _loadingState.value = false
                }
            } ?: run {
                // Create mode: pre-fill the currency field with the wishlist's default units.
                _loadingState.value = true
                try {
                    val wishlist = model.getWishlist(node.config.wishlistId)
                    if (wishlist != null) {
                        if (_priceUnitsState.value.isBlank()) {
                            _priceUnitsState.value = wishlist.defaultPriceUnits
                        }
                        _backLabelState.value = wishlist.title
                    }
                } finally {
                    _loadingState.value = false
                }
            }
            inited = true
        }
        model.userAuthorisedState.subscribeOnLoggedOut(scope) {
            interactor.onNavigateBackToParent(node)
        }
    }

    /** @param v New title value. */
    fun onTitleChanged(v: String) { _titleState.value = v; _isDirtyState.value = true }

    /** @param v New description value. */
    fun onDescriptionChanged(v: String) { _descriptionState.value = v; _isDirtyState.value = true }

    /**
     * Updates the desired quantity. Keeps the raw text while the user is typing but never
     * stores a value below `1`: an empty/zero/negative/non-numeric input is normalized to `"1"`
     * only when it is not in the middle of a valid edit. The canonical clamp to `>= 1` is also
     * applied in [onSave].
     *
     * @param v New amount text typed by the user.
     */
    fun onAmountChanged(v: String) {
        val trimmed = v.trim()
        _amountState.value = when {
            trimmed.isEmpty() -> ""
            else -> (trimmed.toUIntOrNull()?.coerceAtLeast(1u)?.toString()) ?: _amountState.value
        }
        _isDirtyState.value = true
    }

    /** @param v New price string (decimal notation). */
    fun onPriceChanged(v: String) { _priceState.value = v; _isDirtyState.value = true }

    /** @param v New currency/units label. */
    fun onPriceUnitsChanged(v: String) { _priceUnitsState.value = v; _isDirtyState.value = true }

    /**
     * Selects a preset [Priority] (preserving any [Priority.Custom] passed in).
     *
     * @param priority New priority value.
     */
    fun onPrioritySelected(priority: Priority) { _priorityState.value = priority; _isDirtyState.value = true }

    /**
     * Switches priority to [Priority.Custom] with the weight parsed from [v].
     * Non-numeric or blank input is treated as weight `0`.
     *
     * @param v New custom weight as a decimal string.
     */
    fun onCustomWeightChanged(v: String) {
        _priorityState.value = Priority.Custom(v.trim().toUIntOrNull() ?: 0u)
        _isDirtyState.value = true
    }

    /** @param v Url typed in the new-link url input. */
    fun onNewLinkChanged(v: String) { _newLinkState.value = v }

    /** @param v Optional title typed in the new-link title input. */
    fun onNewLinkTitleChanged(v: String) { _newLinkTitleState.value = v }

    /**
     * Appends a [WishlistItemLink] built from [newLinkState] (url) and [newLinkTitleState] (optional title)
     * to the links list, then clears both inputs. No-op when the url is blank; a blank title is stored as `null`.
     */
    fun onAddLink() {
        val url = _newLinkState.value.trim()
        if (url.isNotBlank()) {
            val title = _newLinkTitleState.value.trim().takeIf { it.isNotBlank() }
            _linksState.value = _linksState.value + WishlistItemLink(url = url, title = title)
            _newLinkState.value = ""
            _newLinkTitleState.value = ""
            _isDirtyState.value = true
        }
    }

    /**
     * Removes the link at [index] from the links list.
     *
     * @param index Zero-based index of the link to remove.
     */
    fun onRemoveLink(index: Int) {
        _linksState.value = _linksState.value.toMutableList().also { it.removeAt(index) }
        _isDirtyState.value = true
    }

    /**
     * Uploads [file] as an image and appends the resulting [FileId] to [imageIdsState] on success.
     * Toggles [uploadingImageState] for the duration; failures are logged and ignored.
     *
     * @param file Image file chosen by the user.
     */
    fun onAddImage(file: MPPFile) {
        scope.launchLoggingDropExceptions {
            uploadImage(file)
        }
    }

    /** Waits in the retained editor, then consumes and releases only its own picked file. */
    fun onPickImage(
        pick: suspend () -> MPPFile?,
        release: (MPPFile) -> Unit,
    ) {
        scope.launchLoggingDropExceptions {
            if (!(node.chain.stackFlow.value.lastOrNull() === node && model.userAuthorisedState.value)) return@launchLoggingDropExceptions
            val file = pick() ?: return@launchLoggingDropExceptions
            try {
                if (node.chain.stackFlow.value.lastOrNull() === node && model.userAuthorisedState.value) uploadImage(file)
            } finally {
                release(file)
            }
        }
    }

    /** Keeps uploaded image IDs in the draft for later save attempts. */
    private suspend fun uploadImage(file: MPPFile) {
        _uploadingImageState.value = true
        try {
            val id = model.uploadImage(file)
            if (id != null) {
                _imageIdsState.value = _imageIdsState.value + id
                _isDirtyState.value = true
            }
        } finally {
            _uploadingImageState.value = false
        }
    }

    /**
     * Removes the image at [index] from the attached images list.
     *
     * @param index Zero-based index of the image to remove.
     */
    fun onRemoveImage(index: Int) {
        _imageIdsState.value = _imageIdsState.value.toMutableList().also { it.removeAt(index) }
        _isDirtyState.value = true
    }

    /**
     * Builds the download URL for an attached image so the view can render it.
     *
     * @param id Image identifier.
     * @return Relative download URL.
     */
    fun imageUrl(id: FileId): String = model.imageUrl(id)

    /**
     * Downloads the raw bytes of an attached image (for platforms that decode images locally).
     *
     * @param id Image identifier.
     * @return Payload bytes, or `null` on failure.
     */
    suspend fun loadImageBytes(id: FileId): ByteArray? = model.loadImageBytes(id)

    /**
     * Attempts to navigate back. Shows confirm dialog when [isDirtyState] is `true`, otherwise
     * navigates to the logical parent via [WishlistItemEditViewInteractor.onNavigateBackToParent]
     * (the item's read view in EDIT mode, the containing wishlist in CREATE mode).
     */
    fun onBack() {
        if (_isDirtyState.value) {
            _showConfirmDialogState.value = true
        } else {
            navigateBackToParent()
        }
    }

    /** Confirms discarding changes and navigates to the logical parent (see [onBack]). */
    fun onConfirmBack() {
        _showConfirmDialogState.value = false
        navigateBackToParent()
    }

    /**
     * Returning to the parent can dispose the editor and cancel its own navigation job.
     * Use structured cancellation so normal teardown does not produce an error log.
     */
    private fun navigateBackToParent() {
        scope.launch {
            interactor.onNavigateBackToParent(node)
        }
    }

    /** Cancels the confirm dialog, returning the user to the form. */
    fun onCancelBack() {
        _showConfirmDialogState.value = false
    }

    /** Requests item deletion: shows the delete confirmation dialog. No-op in create mode. */
    fun onDelete() {
        if (!canDelete) return
        _showDeleteDialogState.value = true
    }

    /**
     * Confirms deletion: removes the item via the model, then navigates back exactly as a
     * plain "back" would (delegates to [WishlistItemEditViewInteractor.onNavigateBack]).
     */
    fun onConfirmDelete() {
        val itemId = node.config.wishlistItemId ?: run {
            _showDeleteDialogState.value = false
            return
        }
        scope.launchLoggingDropExceptions {
            _showDeleteDialogState.value = false
            _loadingState.value = true
            try {
                model.deleteWishlistItem(itemId)
            } finally {
                _loadingState.value = false
            }
            interactor.onNavigateBack(node)
        }
    }

    /** Cancels the delete dialog, returning the user to the form. */
    fun onCancelDelete() {
        _showDeleteDialogState.value = false
    }

    /** Reserves one valid submission and closes the originating editor after a confirmed write. */
    fun onSave() {
        val title = _titleState.value.trim()
        if (title.isBlank() || _uploadingImageState.value) return
        val links = _linksState.value
        if (links.size != links.distinctBy {
            it.url.trim()
        }.size) return
        if (node.chain.stackFlow.value.lastOrNull() !== node || !model.userAuthorisedState.value) return
        if (!_loadingState.compareAndSet(
            false,
            true
        )) return
        if (saveCompleted.value) {
            _loadingState.value = false
            return
        }
        _saveFailed.value = false
        scope.launchLoggingDropExceptions {
            try {
                val decision = itemPriceDecision(
                    _priceState.value,
                    _amountState.value,
                )
                val item = NewWishlistItem(
                    wishlistId = node.config.wishlistId,
                    title = title,
                    amount = decision.quantity,
                    description = _descriptionState.value.trim(),
                    priceUnits = _priceUnitsState.value.trim(),
                    approximatePrice = decision.price,
                    links = _linksState.value,
                    priority = _priorityState.value,
                    imageIds = _imageIdsState.value
                )
                val itemId = node.config.wishlistItemId
                val saved = attemptEditorWrite {
                    if (itemId == null) {
                        model.createWishlistItem(item) != null
                    } else {
                        model.updateWishlistItem(
                            itemId,
                            item,
                        )
                    }
                }
                saveCompleted.value = saved
                _saveFailed.value = !saved
                if (saved && model.userAuthorisedState.value && node.chain.stackFlow.value.lastOrNull() === node) {
                    interactor.onSaved(node)
                }
            } finally {
                _loadingState.value = false
            }
        }
    }
}
