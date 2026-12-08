package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface GalleryRoute {
    @Serializable
    data object Home : GalleryRoute

    @Serializable
    data class AlbumDetail(val albumId: String, val albumName: String) : GalleryRoute

    @Serializable
    data class Viewer(
        val mediaId: String,
        val scopeAlbumId: String? = null,
        val isVaultScope: Boolean = false,
        val startSlideshow: Boolean = false
    ) : GalleryRoute

    @Serializable
    data class Editor(val mediaId: String, val initialTab: Int = 0, val initialAutoEnhance: Boolean = false) : GalleryRoute

    @Serializable
    data class VideoEditor(val mediaId: String) : GalleryRoute

    @Serializable
    data class CollageGif(val initialIdsCsv: String = "", val startWithGif: Boolean = false) : GalleryRoute

    @Serializable
    data object SmartSearch : GalleryRoute

    @Serializable
    data object PhotoMap : GalleryRoute

    @Serializable
    data object Cleaner : GalleryRoute

    @Serializable
    data object Trash : GalleryRoute

    @Serializable
    data object Vault : GalleryRoute

    @Serializable
    data object CloudSync : GalleryRoute

    @Serializable
    data object Settings : GalleryRoute
}
