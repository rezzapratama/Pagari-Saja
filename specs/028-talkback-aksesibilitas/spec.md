# Feature Specification: Dukungan TalkBack

**Feature Branch**: `028-talkback-aksesibilitas`

**Created**: 2026-12-23

**Status**: Implemented

**Input**: User description: "Sebelumnya TalkBack yang masih terhambat. Bagaimana kalau gunakan bawaan dari Google saja https://github.com/google/talkback."

**Konteks**: Audit UI Android mencatat TalkBack belum diuji runtime dan ditunda. Catatan ada di `local/design/android-ui-ux-package.md`. TalkBack adalah pembaca layar Android. Repo `google/talkback` adalah sumber terbuka versi TalkBack dengan lisensi Apache-2.0.

## Overview

Fitur ini membuat aplikasi Android Pagari dapat dipakai dengan TalkBack. TalkBack yang dipakai adalah TalkBack bawaan Google di perangkat atau emulator. Proyek tidak membundel, mem-fork, atau memodifikasi TalkBack.

Fitur ini juga menutup uji runtime yang sebelumnya ditunda. Uji dilakukan pada lima layar utama.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Pengguna TalkBack dapat mengoperasikan layar utama (Priority: P1)

Pengguna tunanetra membuka aplikasi. TalkBack membacakan setiap kontrol dengan label yang jelas. Fokus mengikuti urutan visual. Setiap aksi dapat dijalankan.

**Why this priority**: Tanpa ini, aplikasi tidak dapat dipakai sama sekali dengan pembaca layar.

**Independent Test**: Aktifkan TalkBack, lalu selesaikan alur pasangkan, beranda, blokir, laporan, dan Tentang hanya dengan TalkBack.

**Acceptance Scenarios**:

1. **Given** TalkBack aktif, **When** layar beranda dibuka, **Then** setiap tombol dibacakan dengan label dan perannya.
2. **Given** TalkBack aktif, **When** pengguna menggeser fokus, **Then** urutan fokus cocok dengan urutan visual.
3. **Given** TalkBack aktif, **When** dialog blokir tampil, **Then** judul, alasan, dan tombol dibacakan, dan dialog dapat ditutup.

---

### User Story 2 - Status dinamis diumumkan (Priority: P2)

Saat status berubah, TalkBack mengumumkan perubahan. Contoh: sisa waktu fokus, sesi kamera aktif, atau sinkronisasi selesai.

**Why this priority**: Tanpa pengumuman, pengguna tidak tahu perubahan state.

**Independent Test**: Mulai sesi fokus, lalu periksa TalkBack membacakan sisa waktu dan perubahan status.

**Acceptance Scenarios**:

1. **Given** layar fokus terbuka, **When** sisa waktu berubah, **Then** perubahan penting diumumkan tanpa spam.
2. **Given** sinkronisasi selesai, **When** status berubah, **Then** TalkBack mengumumkan hasilnya.

---

### User Story 3 - Uji runtime tercatat (Priority: P3)

Peninjau menjalankan walkthrough TalkBack pada lima layar. Hasil dicatat. Temuan dibuat task.

**Why this priority**: Bukti runtime menutup status DEFERRED lama.

**Independent Test**: Ikuti panduan uji, lalu periksa catatan hasil berisi layar, langkah, dan temuan.

**Acceptance Scenarios**:

1. **Given** emulator atau perangkat menyala dengan TalkBack bawaan, **When** walkthrough dijalankan, **Then** hasil per layar dicatat.
2. **Given** satu layar gagal, **When** walkthrough selesai, **Then** kegagalan menjadi task baru dengan severity.

---

### Edge Cases

- TalkBack tidak terpasang: aplikasi tetap berjalan normal, dan uji dicatat gagal lingkungan, bukan gagal produk.
- TalkBack dan layanan aksesibilitas Pagari aktif bersamaan: kedua layanan tetap menerima event. Pagari tidak mematikan TalkBack.
- Fokus berpindah saat data dimuat ulang: fokus kembali ke elemen yang wajar, bukan ke awal layar.
- Dialog muncul di atas layar: fokus pindah ke dialog, lalu kembali ke pemicu saat ditutup.
- Bahasa aplikasi berbeda dari bahasa perangkat: label mengikuti bahasa aplikasi.
- Tombol khusus perangkat anak (mis. hentikan fokus) tidak boleh dapat diaktifkan lewat TalkBack di ponsel anak.
- Layar blokir tidak diekspor: walkthrough runtime memakai tinjauan kode. Pemicu blokir nyata diuji terpisah.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Aplikasi MUST bekerja dengan TalkBack bawaan sistem. Varian Google atau AOSP yang terpasang diterima. Proyek MUST NOT membundel, mem-fork, atau memodifikasi TalkBack.
- **FR-002**: Setiap elemen interaktif MUST punya label aksesibilitas yang bermakna dan menyebut perannya.
- **FR-003**: Urutan fokus MUST mengikuti urutan visual pada setiap layar.
- **FR-004**: Gambar dekoratif MUST ditandai tidak penting bagi TalkBack.
- **FR-005**: Status dinamis yang penting MUST diumumkan lewat kanal aksesibilitas, tanpa pengumuman berulang yang mengganggu. Aturan: pengumuman hanya saat nilai berubah.
- **FR-006**: Dialog dan bottom sheet MUST memindahkan fokus ke isinya saat terbuka, dan MUST mengembalikan fokus ke pemicu saat ditutup.
- **FR-007**: MUST NOT ada jebakan fokus. Aksi kembali MUST berfungsi dengan TalkBack.
- **FR-008**: Kontrol yang menghentikan atau memperpendek pengawasan MUST tetap tidak tersedia di ponsel anak, termasuk lewat TalkBack.
- **FR-009**: Label MUST mengikuti bahasa aplikasi yang aktif.
- **FR-010**: Layanan aksesibilitas Pagari MUST tetap berjalan saat TalkBack aktif. Pagari MUST NOT mematikan layanan lain.
- **FR-011**: Walkthrough runtime MUST mencakup lima layar utama: alur pasangkan (Pemindai QR dan Izin), beranda, blokir, laporan, dan Tentang. Bottom sheet diuji sebagai bagian alur. Hasil MUST dicatat dengan langkah, hasil, dan severity.
- **FR-012**: Fitur MUST NOT mengirim data ke TalkBack, Google, atau pihak ketiga di luar perangkat.

### Key Entities

- **Layar uji**: nama, langkah, hasil (lulus, gagal, terblokir), severity.
- **Label aksesibilitas**: teks, peran, elemen pemilik.
- **Catatan walkthrough**: tanggal, perangkat atau emulator, versi TalkBack, temuan.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100 persen elemen interaktif di lima layar utama punya label.
- **SC-002**: 0 jebakan fokus pada walkthrough.
- **SC-003**: Lima layar utama selesai dioperasikan hanya dengan TalkBack, tanpa bantuan visual. Layar utama: alur pasangkan, beranda, blokir, laporan, dan Tentang.
- **SC-004**: 0 salinan TalkBack dibundel di APK.
- **SC-005**: Hasil walkthrough tercatat untuk 100 persen layar uji.
- **SC-006**: Dimensi Adaptivitas audit UI naik dari 2/4 menjadi minimal 3/4.

## Assumptions

- TalkBack bawaan (Google) tersedia di emulator atau perangkat uji.
- Repo `google/talkback` (Apache-2.0) dipakai sebagai rujukan perilaku, bukan sebagai dependensi.
- Uji runtime membutuhkan emulator atau perangkat Android.
- Perubahan utama ada di aplikasi Android. Dashboard tidak termasuk.
- Tidak ada layanan atau server baru.
