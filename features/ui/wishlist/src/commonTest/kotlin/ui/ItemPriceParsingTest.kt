package dev.inmo.wishlist.features.ui.wishlist.ui

import dev.inmo.wishlist.features.common.common.models.Amount
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Covers exact decimal normalization and numeric fallback at the editor boundary. */
class ItemPriceParsingTest {
    private fun parseItemPrice(input: String): Amount? = itemPriceDecision(
        input,
        "1",
    ).price

    /** Preserves exact supported decimals and normalizes insignificant zeros. */
    @Test
    fun parsesSupportedInputs() {
        assertEquals(
            "-0.55",
            parseItemPrice("-0.550").toString(),
        )
        assertEquals(
            "129.95",
            parseItemPrice("129.95").toString(),
        )
        assertEquals(
            "1",
            parseItemPrice("1." + "0".repeat(64)).toString(),
        )
        assertEquals(
            "0.12345678901234",
            parseItemPrice("0.12345678901234").toString(),
        )
        assertEquals(
            14,
            parseItemPrice("0.12345678901234")?.decimalPlaces,
        )
        assertEquals(
            "0.5",
            parseItemPrice(".5").toString(),
        )
        assertEquals(
            "100",
            parseItemPrice("1e2").toString(),
        )
        assertNull(parseItemPrice("invalid"))
        assertNull(parseItemPrice(""))
    }

    /** Keeps the former numeric conversion for values outside the exact parser's bounds. */
    @Test
    fun fallsBackForUnsupportedInputs() {
        assertEquals(
            Amount(0.123456789012345),
            parseItemPrice("0.123456789012345"),
        )
        assertEquals(
            Amount(2147483648.0),
            parseItemPrice("2147483648"),
        )
        assertEquals(
            Amount(1e-15),
            parseItemPrice("1e-15"),
        )
    }

    /** Bounds the combined scaled price and quantity before multiplication. */
    @Test
    fun selectsSafePriceForQuantity() {
        val boundary = itemPriceDecision(
            "429496729.7",
            UInt.MAX_VALUE.toString(),
        )
        assertEquals(
            Amount.fromString("429496729.7"),
            boundary.price,
        )
        assertEquals(
            false,
            boundary.showPreview,
        )

        val overflow = itemPriceDecision(
            "429496729.8",
            UInt.MAX_VALUE.toString(),
        )
        assertEquals(
            true,
            overflow.showPreview,
        )
        assertEquals(
            Amount.fromString("429496729"),
            overflow.price,
        )
        assertEquals(
            Amount.fromString("429496729.8"),
            itemPriceDecision(
                "429496729.8",
                "1",
            ).price,
        )

        val input = "100000.00000000000001"
        val converted = itemPriceDecision(
            input,
            "2",
        )
        assertEquals(
            "100000",
            converted.price.toString(),
        )
        assertEquals(
            true,
            converted.showPreview,
        )
        assertEquals(
            2u,
            converted.quantity,
        )
        assertEquals(
            "-100000",
            itemPriceDecision(
                "-$input",
                "2",
            ).price.toString(),
        )
        assertNull(itemPriceDecision(
            "NaN",
            "2",
        ).price)
    }
}
