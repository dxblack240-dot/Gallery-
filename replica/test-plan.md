# Test Plan (Samsung Gallery Parity & Android Optimization)

> **Catatan Lingkungan:** Android SDK & Gradle tidak tersedia di sandbox VM, sehingga kompilasi dan eksekusi unit test perlu dijalankan melalui GitHub Actions (`build.yml`) atau Android Studio.

| ID | Alur / Fitur | Langkah Uji | Hasil yang Diharapkan |
| --- | --- | --- | --- |
| F06-H1 | Simpan sebagai PDF | Pilih 2+ foto di tab Foto -> ketuk `Lainnya` -> `Simpan sebagai PDF` -> pilih lokasi simpan | File `.pdf` multi-halaman tersimpan dan dapat dibuka di PDF viewer |
| F09-H1 | Grup Album | Di tab Album ketuk ikon titik tiga album -> `Atur Grup Album...` -> isi "Liburan" -> ketuk chip grup "Liburan" | Album terfilter sesuai grup yang dipilih |
| F10-H1 | Album Penting | Ketuk `Tandai Album Penting` pada album -> aktifkan chip `Album Penting` | Hanya album penting & album pintar utama yang tampil |
| F14-H1 | Gestur Geser Atas & Saran Edit | Buka foto di Viewer -> geser jari ke atas -> ketuk `Remaster Foto` / `Hapus Objek` / `Efek Potret Bokeh` | Panel detail & saran edit terbuka, lalu langsung membuka Editor di tab terkait |
| F15-H1 | Putar Otomatis Motion Photo | Aktifkan `Putar Otomatis Motion Photo` di Pengaturan -> buka Motion Photo di Viewer | Klip gerak berputar otomatis saat dibuka |
| F19-H1 | Tahan Bandingkan (Before/After) | Edit foto (Filter/Auto) -> tekan & tahan tombol `Tahan Bandingkan` | Pratinjau menampilkan foto asli selama ditekan, kembali ke hasil edit saat dilepas |
| F20-H1 | Penghapus Objek | Buka Editor -> tab `Hapus Objek` -> usap area kecil -> `Simpan Salinan` | Area yang diusap terisi mulus dari piksel sekitar dan tersimpan sebagai salinan baru |
| F21-H1 | Salin & Tempel Edit | Edit foto A -> ketuk `Salin Edit` -> buka foto B -> ketuk `Tempel Edit` (atau via multi-pilih) | Pengaturan warna/filter/ketajaman foto A diterapkan ke foto B |
| F25-H1 | Build Rilis R8 (`minifyEnabled`) | Jalankan `./gradlew assembleRelease` di GitHub Actions / Android Studio | APK/AAB rilis terkompilasi tanpa error R8/Serialization/Room |
