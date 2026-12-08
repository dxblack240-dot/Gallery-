# Samsung Gallery (One UI) Clean-Room Recon

Target: **Samsung Gallery (One UI)** — documented from public Samsung support guides and feature overviews (clean room; zero decompilation or proprietary asset copying).

## Public Reference Sources
- Samsung Support: *Use the Gallery app on your Galaxy phone or tablet* (`https://www.samsung.com/us/support/answer/ANS10002535/`)
- Samsung One UI Gallery feature guides (`Pictures`, `Albums`, `Stories`, `Menu`, `Collections`, `Remaster`, `Object Eraser`, `Copy & Paste Edits`, `Save as PDF`, `Essential Albums`, `Album Groups`, `Auto-play Motion Photos`, `Swipe-up Details & Edit Suggestions`)

## Core Screens (S01–S10)
- **S01 Pictures (Foto):** Timeline grid grouped by Day/Month/Year, pinch-to-zoom columns (2–6), fast scroller with date bubble, multi-select action bar (Favorite, Album, Vault, Share, Delete, Save as PDF, Paste Edits).
- **S02 Albums (Album):** Smart/virtual albums + user albums, Album Groups (folder grouping multiple albums), Essential Albums filter ("Album Penting"), Pin, Hide, Rename, Merge Albums, Create Album.
- **S03 Stories (Cerita):** Auto-curated memory collections by date/place/event with slideshow playback and highlight reel.
- **S04 Menu (Menu):** Quick-access grid sheet/panel: Videos, Favorites, Locations (Photo Map), Trash, Cleaner (Duplicates & Blurry), Private Vault, Cloud Sync, Studio shortcuts, Settings.
- **S05 Media Viewer (Penampil Media):** Fullscreen pager, pinch-zoom, Motion Photo auto-play & toggle, Video player + frame capture, **Swipe-up Details & Edit Suggestions** (EXIF, AI labels, OCR, Remaster/Bokeh/Object Eraser quick actions), Share with/without GPS, Favorite, Edit, Delete.
- **S06 Photo Editor (Editor Foto):** Filter presets, Tone Adjustments, Crop/Rotate/Straighten/Flip, Draw & Mosaic, Text & Stickers, Motion Blur, Background Replace, **Auto Remaster**, **Object Eraser (Penghapus Objek)**, **Copy & Paste Edits (Salin/Tempel Edit)**, **Before/After Hold-to-Compare**.
- **S07 Video Editor (Editor Video):** Trim, speed, rotate, merge, audio conversion (`.m4a`).
- **S08 Collage & GIF (Kolase & GIF):** Multi-photo collage layouts & animated GIF/stitch export.
- **S09 Smart Search & Photo Map (Pencarian AI & Peta):** On-device ML Kit search (faces, objects, OCR text, tags) + GPS map clustering.
- **S10 Utilities (Sampah, Brankas, Pembersih, Cloud, Pengaturan):** 30-day Trash, AES-256 + Biometric Vault, Duplicate/Blurry Cleaner, Encrypted Cloud Backup, Theme/Layout/Motion Photo settings.

## Key User Flows (F01–F08)
- **F01 Browse & Zoom Timeline:** Open Pictures -> pinch-to-zoom columns -> drag fast scroller -> tap photo to open Viewer.
- **F02 Multi-Select & Save as PDF:** Long-press or select multiple photos -> tap Save as PDF -> choose destination -> generate multi-page PDF.
- **F03 Album Groups & Essential Albums:** Open Albums -> create/assign Album Group -> toggle Essential Albums filter -> merge/pin/hide albums.
- **F04 Viewer Swipe-Up & Edit Suggestions:** Open photo in Viewer -> swipe up (or tap Detail) -> inspect EXIF/AI metadata -> tap Edit Suggestion (Remaster / Portrait Bokeh / Object Eraser).
- **F05 Photo Remaster & Before/After:** Open Photo Editor -> tap Remaster -> hold Before/After button to compare -> Save Copy.
- **F06 Object Eraser:** Open Photo Editor -> select Penghapus Objek -> brush over unwanted spot -> apply neighbor-diffusion inpaint -> Save Copy.
- **F07 Copy & Paste Edits:** Edit photo A -> tap Salin Edit -> open photo B (or multi-select) -> tap Tempel Edit.
- **F08 Motion Photo Auto-Play:** Open Motion Photo in Viewer with Auto-Play enabled -> plays embedded clip automatically -> tap to pause/replay.
