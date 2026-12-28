# Quickstart: Tambah Ikon Menu dan Motion Android

**Tanggal**: 2026-12-28 | **Spec**: [spec.md](spec.md)

## Prasyarat

- JDK 17 (mis. Temurin 17): `export JAVA_HOME="$(/usr/libexec/java_home -v 17)"` atau path JDK 17 Anda. Android Studio JBR dapat memakai versi lain; bila `java -version` bukan 17, lint dicatat BLOCKED.
- Library native Android: siapkan Rust target Android, NDK r27c, dan `ANDROID_NDK_HOME`, lalu jalankan `./scripts/build-native.sh` dari `code/android-agent` sebelum Gradle (lihat `code/android-agent/README.md` bagian "Native core (opg-core)").
- Library native host untuk uji JVM: jalankan `(cd code/opg-core && cargo build --lib)` agar `libopg_core` host tersedia dan uji JVM tidak di-skip.
- Emulator atau perangkat Android terhubung: `adb devices -l`
- Emulator API 37 berjalan dengan `ANDROID_I_WANT_MY_TCG=yes`.
- Direktori kerja perintah Gradle: `code/android-agent`

## Gerbang Otomatis

```bash
# Contoh macOS; gunakan JDK 17 sesuai host Anda.
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
cd code/android-agent
(cd ../opg-core && cargo build --lib)
ANDROID_NDK_HOME=/path/ke/ndk/r27c ./scripts/build-native.sh
./gradlew testDebugUnitTest --console=plain
./gradlew assembleDebug --console=plain
bash ../scripts/check-strings-parity.sh

# Uji instrumentasi terarah setelah implementasi (nama kelas mengikuti tasks.md)
./gradlew connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=org.openparentalguard.agent.ui.MenuIconTest,org.openparentalguard.agent.ui.SkeletonScreenTest,org.openparentalguard.agent.permission.PermissionActivityTest,org.openparentalguard.agent.ui.ReportActivityTest,org.openparentalguard.agent.ui.BlockActivityAccessibilityTest,org.openparentalguard.agent.ui.PagariViewsHostTest,org.openparentalguard.agent.MainActivityStateTest \
  --console=plain
```

Catat status lint lokal sebagai PARTIAL atau BLOCKED jika perkakas host gagal. Jangan mengklaim lint lulus tanpa keluaran.

## Skenario 1: Ikon Menu

1. Buka layar utama, izin, dan tentang dalam mode terang dan gelap.
2. Periksa setiap baris menu menampilkan ikon 24 dp di sebelah kiri judul (FR-001 s.d. FR-004, SC-001).
3. Ubah ukuran font ke 1,3 dan lebih besar. Periksa ikon tetap proporsional dan tidak terpotong.
4. Buka layar pada emulator tablet atau layar lebar. Periksa ikon tidak terpotong (FR-020, SC-007).

## Skenario 2: Status Ikon dan TalkBack

1. Buka layar izin. Periksa ikon hijau untuk kapabilitas aktif, merah untuk nonaktif, dan abu-abu untuk tidak didukung (FR-005, SC-008).
2. Ubah status izin lalu kembali ke layar izin. Periksa warna ikon mengikuti status baru.
3. Aktifkan TalkBack. Fokus pada setiap ikon menu. Periksa TalkBack membaca deskripsi fungsi, bukan nama ikon (FR-006, SC-002).
4. Uji string kosong. Periksa ikon memakai deskripsi fallback yang bermakna.

## Skenario 3: Skeleton Screen

1. Buka layar laporan diagnostik dengan kondisi pemuatan lambat. Periksa skeleton tampil instan (FR-007, SC-003).
2. Periksa jumlah baris tetap (6 baris diagnostik, 2 baris ringkasan izin) dan posisi elemen skeleton sesuai area konten asli (FR-008, SC-004).
3. Tunggu konten siap. Periksa skeleton hilang maksimal 5 detik dan konten tampil (FR-009).
4. Paksa pemuatan gagal. Periksa skeleton berhenti dan pesan kesalahan tampil (FR-010).
5. Buka layar utama. Periksa skeleton ringkasan izin hanya tampil di bagian yang memuat.

## Skenario 4: Optimistic UI dan Conflict

1. Tekan tombol aksi utama (SOS, aktifkan berikutnya, atau minta pengecualian). Periksa perubahan visual tampil maksimal 100 ms (FR-011, FR-012, SC-005).
2. Tunggu konfirmasi sistem. Periksa visual tetap dan konten diperbarui.
3. Paksa aksi gagal. Periksa layar kembali ke state sebelumnya dengan pesan kesalahan jelas (FR-013).
4. Aktifkan optimistic state lalu ubah data di latar belakang. Periksa conflict ditangani tanpa kehilangan data (FR-014, SC-009).
5. Saat conflict meminta konfirmasi, pilih data yang dipertahankan. Periksa pilihan diterapkan.

## Skenario 5: Motion dan Kurangi Animasi

1. Pindah antar layar: utama, izin, laporan, tentang. Periksa transisi fade/slide halus dan konsisten (FR-017, SC-006).
2. Ukur durasi animasi. Periksa selesai maksimal 300 ms dengan easing ease-out.
3. Buka dan tutup layar izin. Periksa animasi masuk dan keluar tampil (FR-015, FR-016).
4. Aktifkan kurangi animasi di pengaturan sistem. Ulangi langkah 1 dan 3. Periksa tidak ada animasi (FR-018).
5. Tekan tombol navigasi cepat berulang. Periksa transisi tidak menumpuk tanpa kendali.

## Skenario 6: Loading Gabungan dan Tablet

1. Tekan tombol aksi yang memuat data. Periksa optimistic UI langsung tampil di tombol sementara skeleton mengisi area data (FR-019, SC-010).
2. Tunggu data siap. Periksa skeleton hilang dan konten asli tampil.
3. Ulangi skenario pada layar lebar atau tablet. Periksa ikon, skeleton, dan tombol tidak terpotong (FR-020, SC-007).

## Kriteria Lulus

- Semua uji JVM dan build debug lulus (SC-011).
- Uji instrumentasi terarah lulus pada emulator API 37 yang tercatat.
- Paritas string tiga locale lulus.
- Semua 21 FR memiliki bukti uji atau tangkapan layar.
- Bukti emulator API 37 tidak membuktikan perilaku API 26 atau 28.
- Perangkat fisik vivo, Tecno, tablet, dan TalkBack tetap PARTIAL atau BLOCKED sampai diuji.
- Jangan mencatat PASS tanpa keluaran nyata.
