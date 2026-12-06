package com.maxrave.simpmusic

import androidx.compose.ui.window.ComposeUIViewController
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.LocalPlatformContext
import coil3.compose.preferEndFirstIntrinsicSize
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import com.maxrave.simpmusic.utils.NetworkFirstInterceptor
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import okio.FileSystem

@OptIn(ExperimentalCoilApi::class)
fun MainViewController() =
    ComposeUIViewController {
        val context = LocalPlatformContext.current
        // The same loader Desktop builds in DesktopApp.kt, on Ktor's Darwin engine instead of OkHttp.
        setSingletonImageLoaderFactory {
            lateinit var imageLoader: ImageLoader
            imageLoader =
                ImageLoader
                    .Builder(context)
                    .components {
                        add(NetworkFirstInterceptor { imageLoader })
                        add(KtorNetworkFetcherFactory(httpClient = { HttpClient(Darwin) }))
                    }.diskCachePolicy(CachePolicy.ENABLED)
                    .networkCachePolicy(CachePolicy.ENABLED)
                    .diskCache(
                        DiskCache
                            .Builder()
                            .directory(FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "image_cache")
                            .maxSizeBytes(512L * 1024 * 1024)
                            .build(),
                    ).crossfade(true)
                    .preferEndFirstIntrinsicSize(true)
                    .build()
            imageLoader
        }
        App()
    }
