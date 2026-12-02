package dev.inmo.wishlist.features.sample.common

/** Relative route segments and path for the authenticated sample text endpoint. */
object SampleConstants {
    /** Feature route segment. */
    const val prefixPathPart = "sample"
    /** Sample text operation segment. */
    const val getTextPathPart = "getSampleText"
    /** Endpoint path relative to the shared API prefix. */
    const val getSampleTextPath = "$prefixPathPart/$getTextPathPart"
}
