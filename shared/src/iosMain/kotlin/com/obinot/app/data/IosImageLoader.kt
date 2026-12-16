package com.obinot.app.data

import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.svg.SvgDecoder
import io.ktor.client.HttpClient
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header

/**
 * Coil 3 global ImageLoader for iOS (5c-2).
 *
 * Same contract as `BinotApplication.newImageLoader()` on Android: SVG decoder
 * + descriptive User-Agent (Wikimedia/Wikipedia CDNs reject the generic one),
 * backed by the Ktor Darwin engine already used by the AI providers.
 */
object IosImageLoader {
    fun install() {
        SingletonImageLoader.setSafe { context ->
            ImageLoader.Builder(context)
                .components {
                    add(SvgDecoder.Factory())
                    add(KtorNetworkFetcherFactory(httpClient = { createHttpClient() }))
                }
                .build()
        }
    }

    private fun createHttpClient(): HttpClient = HttpClient {
        defaultRequest {
            header("User-Agent", NoteImagesRepository.USER_AGENT)
        }
    }
}
