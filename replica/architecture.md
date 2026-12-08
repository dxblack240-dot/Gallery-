# Architecture Plan: Samsung Gallery Parity + Android Optimization

## 1. Navigation & Routes
Keep existing `GalleryRoute` type-safe Compose Navigation (`Home`, `AlbumDetail`, `Viewer`, `Editor`, `VideoEditor`, `CollageGif`, `SmartSearch`, `PhotoMap`, `Cleaner`, `Trash`, `Vault`, `CloudSync`, `Settings`).
- `Home`: 4-tab Samsung One UI bottom bar (`Foto`, `Album`, `Cerita`, `Menu`) with `FloatingCapsuleBottomBar` on compact screens and `NavigationRail` on >=600dp tablets/foldables.
- `Viewer`: Add `initialAutoEnhance: Boolean = false` or `initialEditorTab: Int = 0` route support on `GalleryRoute.Editor` (already has `initialTab`) so **Edit Suggestions** in Viewer can jump directly into Remaster, Object Eraser, or Background Bokeh!

## 2. Data Layer & Room Migration (v2 -> v3)
- **`AlbumEntity` (`GalleryEntities.kt`)**:
  - Add `val groupName: String? = null` (for **Album Groups**).
  - Add `val isEssential: Boolean = false` (for **Essential Albums**).
- **`GalleryDatabase` (`GalleryDatabase.kt`)**:
  - Bump `version = 3` and add `MIGRATION_2_3`:
    ```sql
    ALTER TABLE albums ADD COLUMN groupName TEXT;
    ALTER TABLE albums ADD COLUMN isEssential INTEGER NOT NULL DEFAULT 0;
    ```
- **`GalleryPreferences` (`GalleryPreferences.kt`)**:
  - Add `val autoPlayMotionPhotos: Boolean = true` and `val essentialAlbumsOnly: Boolean = false`.
- **In-Memory Edit Clipboard (`GalleryViewModel.kt`)**:
  - `copiedEditPreset: StateFlow<PhotoEditParams?>` storing transferable color/tone/filter/vignette/sharpness parameters (excluding crop, rotation, strokes, overlays, and eraser strokes) for **Copy & Paste Edits**, plus `applyCopiedEditsToSelection(ids)` for batch pasting!

## 3. New Media Engines (Clean Room)
- **`PdfExportEngine.kt`**:
  - Uses Android's native `android.graphics.pdf.PdfDocument` on `Dispatchers.IO`.
  - Streams each selected image with `BitmapFactory.Options.inSampleSize` downsampling (max 1600px on long edge) to prevent OOM on large photo batches, renders centered onto A4 (`595 x 842` pt) or photo-fitted pages, and writes directly to user-selected `Uri` via `ContentResolver.openOutputStream`.
- **`PhotoEditorEngine.kt` Object Eraser**:
  - Add `EraserStroke(id, points, radiusNorm)` to `PhotoEditParams`.
  - Implement `applyObjectEraserInpaint(bitmap, strokes)` using an iterative multi-ring outward-to-inward neighbor-diffusion / patch-blending pass in pure Kotlin on `Dispatchers.Default` (no external native libs needed, deterministic, memory-safe on `inMutable = true` bitmaps).

## 4. Android Performance & Release Optimization
- **R8 & Resource Shrinking (`app/build.gradle.kts` + `app/proguard-rules.pro`)**:
  - Set `isMinifyEnabled = true`, `isShrinkResources = true`, `isCrunchPngs = true` in `buildTypes.release` (leaving `signingConfigs` untouched).
  - Add ProGuard keep rules for `@Serializable` `GalleryRoute`, Room `@Entity`/`@Dao`, ML Kit, Media3, Coil, and Kotlin Coroutines.
- **Coil Memory & Disk Cache (`GalleryImageLoader.kt`)**:
  - Increase `MemoryCache.maxSizePercent` from `0.10` to `0.18` with `weakReferencesEnabled(true)` for smooth scrolling across large grids without GC thrash.
  - Increase `DiskCache.maxSizeBytes` from 35 MB to 80 MB.
  - Use `crossfade(150)` for snappier transitions.
- **Compose Recomposition Stability (`MediaComponents.kt`, `PicturesTabScreen.kt`, `AlbumsAndExploreScreens.kt`)**:
  - `remember` `RoundedCornerShape`, `ImageRequest`, and derived collections (`flatGridItems`, `extraDuplicateCount`) so scrolling 60/120fps never allocates per frame.
  - Maintain `key` and `contentType` on all `LazyVerticalGrid` / `LazyColumn` items.
