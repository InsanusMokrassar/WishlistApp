package dev.inmo.wishlist.features.sample.server

/** Server-facing sample contract retained as a distinct dependency injection key. */
interface SampleFeature : dev.inmo.wishlist.features.sample.common.SampleFeature {
    /** Returns the sample text provided by the service. */
    override suspend fun getSampleText(): String
}
