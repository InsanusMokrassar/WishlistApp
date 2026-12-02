package dev.inmo.wishlist.features.sample.common

/** Provides the sample text supplied by the server. */
interface SampleFeature {
    /** Returns the sample text. Transport implementations propagate request failures. */
    suspend fun getSampleText(): String
}
