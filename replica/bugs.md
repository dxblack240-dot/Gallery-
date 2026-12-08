# Bug & Verification Log

Belum ada bug S1/S2 yang ditemukan secara statis.

## Daftar Pemeriksaan Manual (Belum Dijalankan di VM)
- Kompilasi Kotlin & Compose (`./gradlew assembleDebug testDebugUnitTest`) di GitHub Actions.
- Verifikasi R8 release shrink (`./gradlew assembleRelease`) memastikan semua route `@Serializable` dan entity Room tetap utuh.
- Uji performa scroll grid pada 500+ foto dan memori saat ekspor PDF 20+ foto beresolusi tinggi.
