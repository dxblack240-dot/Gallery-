# Design Components Specification (Clean-Room One UI Inspired)

- **FloatingCapsuleBottomBar**: 4-item floating pill (`Foto`, `Album`, `Cerita`, `Menu`), auto-hides on downward scroll, GPU `graphicsLayer` sliding indicator pill.
- **AlbumGroupCard & EssentialFilterChip**: Collapsible or grouped album folder card showing up to 4 mini-thumbnails in a 2x2 mosaic, plus a top filter pill (`Semua Album` / `Album Penting`) matching Samsung Gallery's Essential Albums toggle.
- **ViewerSwipeUpSheet**: Vertical drag-up gesture on `MediaViewerScreen` (in addition to `Detail` button) revealing **Saran Edit (Edit Suggestions)** horizontal action pills (`Remaster Foto`, `Hapus Objek`, `Latar Bokeh`, `Potret AI`) above EXIF, AI labels, OCR text, and tags.
- **PhotoEditorCompareAndClipboardBar**: Top-bar **Bandingkan (Hold Before/After)** pill, **Salin Edit / Tempel Edit** buttons, and a dedicated **Hapus Objek** brush tab with adjustable brush radius slider and Undo/Reset.
- **MultiSelectPdfAction**: Compact `Simpan PDF` button in multi-select bar/overflow on `PicturesTabScreen` & `AlbumDetailScreen`.
