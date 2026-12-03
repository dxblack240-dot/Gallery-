package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface GalleryRoute {
    @Serializable
    data object Home : GalleryRoute

    @Serializable
    data class AlbumDetail(val albumId: String, val albumName: String) : GalleryRoute

    @Serializable
    data class Viewer(val mediaId: String, val scopeAlbumId: String? = null, val isVaultScope: Boolean = false) : GalleryRoute

    @Serializable
    data class Editor(val mediaId: String) : GalleryRoute

    @Serializable
    data object Trash : GalleryRoute

    @Serializable
    data object Vault : GalleryRoute

    @Serializable
    data object CloudSync : GalleryRoute

    @Serializable
    data object Settings : GalleryRoute
}
