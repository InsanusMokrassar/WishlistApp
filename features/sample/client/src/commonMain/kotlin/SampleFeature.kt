package dev.inmo.wishlist.features.sample.client

/** Client-facing sample contract retained as a distinct dependency injection key. */
interface SampleFeature : dev.inmo.wishlist.features.sample.common.SampleFeature {
    /** Returns the server's sample text, propagating request failures. */
    override suspend fun getSampleText(): String
}
