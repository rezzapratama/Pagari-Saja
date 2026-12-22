# Feature Specification: Menu Donasi di Tiga App

**Feature Branch**: `018-donation-menu`

**Created**: 2026-12-22

**Status**: Draft

**Input**: User description: "Tambahkan menu donasi di ketiga app (Android, iOS, dashboard). Tautan DANA: https://m.dana.id/n/link/minta?full_url=https://qr.dana.id/v1/281012012020070891395810. Tautan PayPal: https://www.paypal.com/ncp/payment/WRXSP6NTTDZX6."

## Clarifications

### Session 2026-12-22

- Q: Di mana menu donasi diletakkan? → A: Satu baris di grup Bantuan, di bawah Laporkan masalah.
- Q: Tautan mana tampil di app mana? → A: DANA dan PayPal tampil di ketiga app.
- Q: Tampil di build mana? → A: Semua build. Sembunyikan saat app masuk Play Store atau App Store.
- Q: Bagaimana tautan dibuka? → A: Browser luar, bukan tampilan web di dalam app.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Donasi dari Bantuan (Priority: P1)

Orang tua membuka grup Bantuan, memilih Donasi, lalu memilih penyedia. Browser membuka halaman penyedia.

**Why this priority**: Ini inti fitur. Tanpa jalur ini, donasi tidak mungkin dilakukan.

**Independent Test**: Buka Bantuan di tiap app, tekan Donasi, tekan DANA, dan periksa URL di browser.

**Acceptance Scenarios**:

1. **Given** grup Bantuan terbuka, **When** pengguna menekan Donasi, **Then** layar donasi tampil dengan pilihan DANA dan PayPal.
2. **Given** layar donasi terbuka, **When** pengguna menekan DANA, **Then** browser luar membuka tautan DANA persis.
3. **Given** layar donasi terbuka, **When** pengguna menekan PayPal, **Then** browser luar membuka tautan PayPal persis.
4. **Given** layar donasi terbuka, **Then** app tidak meminta data pembayaran, kartu, atau kredensial.

---

### User Story 2 - Donasi Sukarela dan Transparan (Priority: P2)

Pengguna membaca bahwa donasi sukarela dan tidak membuka fitur tambahan.

**Why this priority**: Pengguna harus percaya bahwa donasi tidak mengubah hak akses dan tidak dilacak.

**Independent Test**: Periksa teks layar donasi di tiap app dan pastikan tidak ada kode pelacakan baru.

**Acceptance Scenarios**:

1. **Given** layar donasi terbuka, **Then** teks menyatakan donasi sukarela.
2. **Given** layar donasi terbuka, **Then** teks menyatakan semua fitur tetap tersedia tanpa donasi.
3. **Given** pengguna menekan tautan, **Then** app tidak mengirim data pengguna ke penyedia selain permintaan browser biasa.

---

### User Story 3 - Tautan Tidak Dapat Dibuka (Priority: P3)

Perangkat tidak punya browser.

**Why this priority**: Kasus jarang, tetapi pengguna harus mendapat jalan keluar.

**Independent Test**: Simulasikan perangkat tanpa penangan tautan, tekan tautan, dan periksa pesan galat.

**Acceptance Scenarios**:

1. **Given** tidak ada browser, **When** pengguna menekan tautan, **Then** pesan galat tampil.
2. **Given** pesan galat tampil, **Then** opsi Salin tautan tersedia.

---

### Edge Cases

- Perangkat offline: browser menampilkan galat jaringan. App tetap tanpa galat sendiri.
- App DANA terpasang: tautan DANA dapat membuka app DANA. Perilaku ini milik penyedia.
- Layar sempit: teks tiga bahasa tetap terbaca tanpa terpotong.
- Tautan adalah konstanta. Input pengguna tidak boleh mengubah URL.
- Donasi tidak mengubah status pairing, kebijakan, atau data anak.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Grup Bantuan MUST menampilkan baris Donasi di Android, iOS, dan dashboard.
- **FR-002**: Baris Donasi MUST berada tepat di bawah Laporkan masalah.
- **FR-003**: Layar donasi MUST menampilkan pilihan DANA dan PayPal.
- **FR-004**: Menekan pilihan MUST membuka browser luar dengan URL tetap penyedia.
- **FR-005**: App MUST NOT mengumpulkan, menyimpan, atau mengirim data pembayaran.
- **FR-006**: Donasi MUST NOT mengunci atau membuka fitur apa pun.
- **FR-007**: App MUST NOT menambah layanan pelacakan, iklan, atau pemrosesan pembayaran pihak ketiga.
- **FR-008**: Teks tampilan MUST tersedia dalam bahasa Indonesia, Inggris, dan Melayu.
- **FR-009**: Bila tautan tidak dapat dibuka, app MUST menampilkan pesan galat dan opsi Salin tautan.
- **FR-010**: URL MUST tetap dan tidak berasal dari masukan pengguna.
- **FR-011**: Dashboard MUST membuka tautan di tab baru tanpa membuka akses ke jendela asal.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Pengguna mencapai halaman penyedia dalam maksimal tiga ketukan dari beranda di tiap app.
- **SC-002**: Ketiga app membuka dua URL yang identik karakter per karakter.
- **SC-003**: Tidak ada kolom pembayaran atau kredensial di ketiga app.
- **SC-004**: Layar donasi tampil utuh pada tiga bahasa tanpa teks terpotong.
- **SC-005**: App tidak membuat permintaan jaringan sendiri saat layar donasi dibuka.

## Assumptions

- Grup Bantuan dibangun oleh fitur 017. Dashboard belum punya grup ini, jadi fitur ini menambah blok donasi di dashboard.
- Tautan dibuka di browser luar. Webview dalam app tidak dipakai.
- DANA dan PayPal menangani seluruh proses pembayaran.
- URL adalah milik penyedia dan dapat berubah tanpa rilis app. Perubahan URL adalah tugas pemeliharaan.
- Teks mengikuti mekanisme tiga bahasa dari fitur 017.
- Menu tampil di semua build sekarang. Penghapusan dari build toko menjadi tugas terpisah saat app masuk toko.
- Donasi bersifat sukarela dan tidak memberi hak akses baru.
