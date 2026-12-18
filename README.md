# EchoUI 1.0.0

Mod **client-side** untuk **Minecraft Java Edition 1.21.1 (Fabric)** yang mengganti dan
memperkaya suara antarmuka (UI) Minecraft, lengkap dengan layar pengaturan dan dashboard bertema
**dark purple**.

> Hanya dipasang di sisi klien. Tidak perlu dipasang di server dan tidak mengubah gameplay.

## Fitur

### Sound System
| Suara | Kapan berbunyi |
|---|---|
| **UI Click** | Menekan tombol apa pun (vanilla maupun EchoUI) |
| **UI Hover** | Kursor masuk ke tombol/widget |
| **Menu Open / Menu Close** | Membuka/menutup Options, Pause, Inventory, Chat, dan layar lain (navigasi "kembali" otomatis dikenali sebagai Close) |
| **Slider** | Menggeser slider (nada naik/turun mengikuti nilai) |
| **Toggle** | Tombol ON/OFF dan checkbox (nada berbeda untuk ON dan OFF) |
| **Notification** | Toast (advancement, resep, dll) dan pesan chat dari pemain lain |
| **Sound Preview** | Layar khusus untuk mendengar tiap suara di profil mana pun + "Putar semua" |
| **Per-Menu Sound** | Setiap jenis menu punya: aktif/nonaktif, profil sendiri, dan volume sendiri |
| **Custom Volume** | Slider volume 0-100% (global dan per-menu) |

### Interface
- Modern UI dark purple, panel dengan sudut membulat, tanpa blur (ringan di FPS)
- Animasi tombol halus (hover, glow, efek tekan), saklar ON/OFF beranimasi, scroll halus
- **Fade In / Fade Out** dan **transisi menu** (slide + fade) antar layar EchoUI
- **Modern Settings Screen** dan **EchoUI Dashboard** (status, statistik suara, kontrol cepat)
- Bisa dimatikan lewat opsi *Smooth animations* untuk perangkat lemah

### Settings
- **Master Sound ON/OFF** (OFF = suara vanilla 100% kembali seperti biasa)
- Slider volume 0-100%
- Profil suara: **Modern**, **Soft**, **Futuristic**, **Vanilla**
- Toggle per jenis suara (7 toggle)
- **Reset Settings** (klik dua kali untuk konfirmasi)
- **Auto Save**: setiap perubahan tersimpan otomatis ke `config/echoui.json`

### Integrasi
- **Deteksi tombol otomatis**: semua tombol Minecraft terdeteksi tanpa konfigurasi
- Tombol pintasan **EchoUI** muncul di pojok kanan atas layar Title, Pause, Options, dan Music & Sounds
- Tombol keyboard **U** membuka Dashboard saat bermain (bisa diubah di Controls)
- **Tidak mengganggu suara vanilla**: hanya `ui.button.click` dan `ui.toast.in` yang diganti, dan hanya
  bila EchoUI aktif untuk jenis suara + menu itu. Musik, suara dunia, dan suara lain tidak disentuh.
- **Mencegah suara bertumpuk**: klik vanilla dibatalkan saat diganti suara EchoUI; satu suara aktif
  per channel; jeda minimum per jenis suara; hover/slider dibuang jika ada suara yang lebih penting;
  hover ditahan sesaat setelah menu berganti
- **Menjaga FPS**: tanpa thread tambahan, pelacak UI hanya 1x per tick, tanpa blur, event suara di-cache,
  config ditulis hanya 0,6 detik setelah perubahan terakhir

## Pemasangan
1. Pasang **Fabric Loader 0.16+** untuk Minecraft **1.21.1** dan **Fabric API**.
2. Letakkan `echoui-1.0.0.jar` di folder `mods/`.
3. Jalankan game. Tekan **U** atau klik tombol **EchoUI** di menu.

## Build
### Lewat GitHub Actions (disarankan)
Push project ini ke repo GitHub. Workflow `.github/workflows/build.yml` akan membuat JAR dan
mengunggahnya sebagai artifact **EchoUI-jar** (tab *Actions* -> pilih run -> *Artifacts*).
Membuat tag `v1.0.0` juga otomatis membuat GitHub Release berisi JAR.

Workflow memasang Gradle 8.8 langsung (`gradle/actions/setup-gradle`), jadi **tidak butuh
`gradle-wrapper.jar`** dan tidak terpengaruh masalah upload file wrapper.

### Build lokal
Butuh **JDK 21** dan **Gradle 8.8+** terpasang:

```bash
gradle build
# hasil: build/libs/echoui-1.0.0.jar   (abaikan echoui-1.0.0-sources.jar)
```

Ingin memakai `./gradlew`? Jalankan sekali `gradle wrapper --gradle-version 8.8`, lalu commit
folder `gradle/wrapper/` (termasuk `gradle-wrapper.jar`) dan file `gradlew`.

## File konfigurasi (`config/echoui.json`)
```json
{
  "masterEnabled": true,
  "volume": 80,
  "profile": "MODERN",
  "smoothAnimations": true,
  "chatNotifications": true,
  "soundClick": true,
  "menus": { "PAUSE": { "enabled": true, "volume": 100, "profile": "GLOBAL" } }
}
```
Nilai di luar rentang otomatis dikoreksi. File rusak otomatis diganti default.

## Suara
Semua suara **original**: disintesis dari nol (sinus, FM, saw + envelope) oleh
`tools/generate_sounds.py`, lalu dikodekan ke OGG Vorbis mono 44,1 kHz. Tidak ada sampel pihak ketiga.

- Lokasi: `src/main/resources/assets/echoui/sounds/<profil>/<jenis>.ogg`
- Daftar event: `assets/echoui/sounds.json` (`<profil>.<jenis>`, mis. `modern.click`)
- Membuat ulang: `python3 tools/generate_sounds.py` (butuh numpy, scipy, ffmpeg dengan libvorbis)
- Mengganti suara: timpa file OGG dengan nama yang sama (mono, 44,1 kHz disarankan)
- Profil **Vanilla** memakai suara bawaan Minecraft dengan pitch/volume berbeda sehingga seluruh
  jenis suara tetap terdengar tanpa file tambahan

## Struktur proyek
```
src/main/java/io/github/rehenww/echoui/
  EchoUIClient.java          entry point, keybind, event
  config/EchoConfig.java     konfigurasi + auto save
  sound/                     SoundType, SoundProfile, MenuCategory, EchoSounds (mesin anti-bertumpuk)
  client/UiTracker.java      pelacak menu / hover / slider
  mixin/                     ClickableWidgetMixin, SoundManagerMixin
  gui/                       EchoTheme, EchoDraw, EchoScreen + widget/ + screen/
src/main/resources/          fabric.mod.json, echoui.mixins.json, assets/echoui/ (lang, sounds, icon)
tools/generate_sounds.py     generator suara original
.github/workflows/build.yml  GitHub Actions
```

## Pemecahan masalah
- **Build gagal di langkah "Build mod" karena gradle-wrapper.jar**: gunakan workflow di repo ini
  (tidak memakai wrapper). Hapus workflow lama yang memanggil `./gradlew`.
- **Tidak ada suara**: pastikan Master Sound ON, volume > 0, dan *Master Volume* Minecraft tidak 0.
- **Dua klik terdengar**: pastikan hanya satu mod yang mengganti suara UI.

## Lisensi
MIT - lihat `LICENSE`.
