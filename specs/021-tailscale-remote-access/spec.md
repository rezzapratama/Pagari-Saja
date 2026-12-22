# Feature Specification: Akses Jarak Jauh Tailscale

**Feature Branch**: `021-tailscale-remote-access`

**Created**: 2026-12-22

**Status**: Draft

**Input**: User description: "fitur tailscale tetap digunakan untuk jarak jauh diadopsi di dalam satu app pagari saja (cukup ponsel): node tailnet disematkan di agen Android, dashboard memakai Tailscale resmi di komputer."

## Clarifications

### Session 2026-12-22

- Q: Seberapa jauh "di dalam satu app Pagari" untuk Tailscale? → A: Cukup ponsel. Node tailnet disematkan di agen Android; dashboard memakai aplikasi Tailscale resmi.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Orang tua menyiapkan akses jarak jauh (Priority: P1)

Orang tua mengisi alamat dashboard di tailnet dan satu auth key Tailscale. Setelah itu ponsel anak dapat menyinkronkan aturan dan status walau di luar LAN.

**Why this priority**: Tanpa langkah ini jalur jarak jauh tidak pernah menyala. Ini satu-satunya bagian yang harus dikerjakan orang tua.

**Independent Test**: Isi host dan auth key di dashboard, lalu pastikan ponsel yang tidak berada di LAN tetap menerima aturan dan mengirim status.

**Acceptance Scenarios**:

1. **Given** akses jarak jauh belum dikonfigurasi, **When** orang tua mengisi host dan auth key, **Then** dashboard menyimpan konfigurasi dan menampilkan bahwa kunci tersimpan.
2. **Given** konfigurasi tersimpan, **When** orang tua membuka form lagi, **Then** host tampil dan auth key tidak pernah dikirim balik ke layar.
3. **Given** host dan kunci terisi, **When** orang tua memilih "Lupakan akses jarak jauh", **Then** konfigurasi dan status kunci di dashboard terhapus.

---

### User Story 2 - Ponsel memakai jalur jarak jauh saat LAN gagal (Priority: P2)

Agen Android menyalakan node tailnet hanya saat dibutuhkan: setelah dua kegagalan LAN berturut-turut atau saat ada pekerjaan mendesak (SOS, peringatan kata kunci, permintaan pengecualian). Node tidur lagi setelah lima menit tanpa kebutuhan.

**Why this priority**: Selalu menyalakan node akan menghabiskan baterai. Pemicu dan tidur adalah inti kebijakan pemakaian.

**Independent Test**: Matikan LAN di ponsel, picu dua kali gagal sinkronisasi, lalu periksa node menyala dan sinkronisasi dilanjutkan lewat jalur jarak jauh.

**Acceptance Scenarios**:

1. **Given** akses jarak jauh aktif dan ponsel online, **When** dua sinkronisasi LAN gagal, **Then** node tailnet dinyalakan.
2. **Given** node menyala dan jalur jarak jauh berhasil, **When** lima menit berlalu tanpa kebutuhan baru, **Then** node dimatikan.
3. **Given** ada SOS yang belum terkirim, **When** tick sinkronisasi berjalan, **Then** node dinyalakan tanpa menunggu kegagalan LAN.
4. **Given** ponsel offline, **When** tick berjalan, **Then** node tidak dinyalakan atau dimatikan bila sedang menyala.
5. **Given** node gagal dinyalakan, **When** tick berikutnya berjalan sebelum jeda habis, **Then** percobaan ditunda sesuai backoff (30 detik, 60 detik, lalu 300 detik).

---

### User Story 3 - Kunci dan state node tetap aman saat perangkat dipindahkan (Priority: P3)

Auth key disimpan terenkripsi oleh keystore perangkat. Setelah node pertama kali bergabung, kunci dibuang karena state node dapat mengautentikasi sendiri. Saat ponsel dilepas oleh orang tua, state node dan kunci dihapus.

**Why this priority**: Kebocoran auth key membuka seluruh tailnet. Pembuangan state juga mencegah ponsel lama tetap terhubung.

**Independent Test**: Periksa berkas kunci tidak terbaca tanpa keystore, lalu lepas pasangan dan pastikan direktori state node kosong.

**Acceptance Scenarios**:

1. **Given** auth key baru disimpan, **When** berkas kunci dibaca langsung, **Then** isinya terenkripsi dan tidak memuat kunci asli.
2. **Given** node berhasil bergabung, **When** join selesai, **Then** berkas auth key dihapus dan state node dipakai untuk koneksi berikutnya.
3. **Given** ponsel dilepas oleh orang tua, **When** proses pelepasan selesai, **Then** state node, kunci, dan konfigurasi jarak jauh dibersihkan.

---

### Edge Cases

- Auth key kedaluwarsa, sudah dipakai, atau ditolak: node gagal dinyalakan, dashboard tetap di LAN, dan kegagalan dicatat tanpa isi kunci.
- Keystore tidak terbaca setelah reset pabrik atau pendaftaran ulang: kunci dianggap tidak ada dan orang tua harus menyiapkan jalur jarak jauh lagi.
- Host tailnet berubah (alamat IP tailnet dashboard berganti): orang tua memperbarui host; kunci yang tersimpan dipertahankan bila kolom kunci dikosongkan.
- Sertifikat dashboard tidak di-pin: sinkronisasi ditolak di semua jalur, termasuk jalur jarak jauh.
- Ponsel berada di LAN tetapi dashboard tidak terjangkau: dua kegagalan memicu node; bila jalur jarak jauh juga gagal, backoff berlaku.
- Beberapa ponsel anak memakai kunci berbeda: satu auth key untuk satu ponsel; dashboard menyimpan konfigurasi per pasangan.
- Tailscale koordinasi tidak dapat dijangkau: node gagal start, tidak ada loop percobaan tanpa jeda.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Jalur jarak jauh MUST mati secara bawaan. Node tidak boleh dinyalakan tanpa host dan auth key atau state node tersimpan.
- **FR-002**: Dashboard MUST menerima host tailnet dan auth key dari orang tua, dan MUST menyimpan auth key sebagai nilai tulis-saja yang tidak pernah ditampilkan kembali.
- **FR-003**: Agen Android MUST menyimpan auth key terenkripsi dengan keystore platform dan MUST membuang kunci itu setelah node berhasil bergabung.
- **FR-004**: Node tailnet MUST berjalan di dalam proses aplikasi Pagari di ponsel, tanpa aplikasi Tailscale terpisah dan tanpa mengambil slot VPN sistem. Filter web MUST tetap berjalan bersamaan.
- **FR-005**: Agen MUST menyalakan node hanya bila terjadi dua kegagalan LAN berturut-turut atau ada pekerjaan mendesak (SOS, peringatan kata kunci, permintaan pengecualian).
- **FR-006**: Agen MUST mematikan node setelah lima menit tanpa kebutuhan, saat ponsel offline, atau saat jalur jarak jauh dinonaktifkan.
- **FR-007**: Agen MUST menunda percobaan berikutnya setelah start gagal, dengan jeda bertahap 30 detik, 60 detik, dan 300 detik.
- **FR-008**: Saat node menyala, agen MUST mengulang sinkronisasi HTTPS yang sama (tarik aturan lalu kirim status) ke host jarak jauh dengan sertifikat yang di-pin.
- **FR-009**: Semua koneksi MUST gagal-tertutup. Tanpa sertifikat dashboard yang di-pin, tidak ada sinkronisasi lewat jalur mana pun.
- **FR-010**: Dashboard MUST menampilkan host jarak jauh dan status apakah kunci tersimpan, serta MUST menyediakan cara melupakan konfigurasi.
- **FR-011**: Pelepasan pasangan oleh orang tua MUST menghapus state node, auth key, dan konfigurasi jarak jauh.
- **FR-012**: Auth key, state node, dan isi kunci MUST NOT muncul di log, pesan galat, atau berkas biasa.
- **FR-013**: Orang tua tetap menjadi pihak yang mengotorisasi; node tidak boleh membuka akses baru tanpa token perangkat yang sah.

### Key Entities *(include if feature involves data)*

- **Konfigurasi jarak jauh**: host tailnet dashboard dan auth key tulis-saja. Menempel pada satu dashboard.
- **Kunci auth tersimpan**: kunci terenkripsi di perangkat anak, berumur sampai join pertama berhasil.
- **State node tailnet**: identitas node hasil join. Menggantikan auth key setelah join.
- **Status supervisor**: hitungan kegagalan LAN, waktu kebutuhan terakhir, jeda backoff. Hanya di memori proses.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Orang tua dapat menyelesaikan penyiapan jalur jarak jauh dalam waktu kurang dari dua menit dengan satu kali tempel auth key.
- **SC-002**: Saat LAN tidak tersedia, ponsel melanjutkan sinkronisasi aturan dan status dalam satu tick setelah node siap, tanpa tindakan tambahan dari orang tua.
- **SC-003**: Node yang tidak lagi dibutuhkan berhenti dalam lima menit, sehingga pemakaian baterai kembali seperti mode LAN.
- **SC-004**: Nol kemunculan auth key asli di log, pesan galat, atau berkas yang tidak terenkripsi pada pemeriksaan otomatis.
- **SC-005**: 100 persen percobaan sinkronisasi tanpa pin sertifikat ditolak, termasuk lewat jalur jarak jauh.
- **SC-006**: Setelah pelepasan pasangan, tidak ada state node atau kunci jarak jauh yang tersisa.

## Assumptions

- Dashboard berjalan di komputer yang memiliki aplikasi Tailscale resmi, sesuai `docs/tailscale-acl.md`. Sisi ponsel yang disematkan.
- Android hanya. Agen iOS tetap LAN-only karena agen iOS masih awal dan belum punya jalur jarak jauh.
- Tailnet dan ACL dikelola pengguna. Port pairing tetap 48219 dan hanya dibuka untuk perangkat yang dipasangkan.
- Server koordinasi Tailscale adalah layanan pihak ketiga yang opsional; fitur inti tetap berjalan tanpa itu.
- Ponsel dan dashboard berada di tailnet yang sama, dan host yang diisi adalah alamat dashboard yang dapat dijangkau ponsel.
- Auth key dibuat pengguna di admin Tailscale dengan tag peran dari dokumentasi ACL.
