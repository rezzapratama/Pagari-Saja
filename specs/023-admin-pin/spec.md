# Feature Specification: PIN Admin Dashboard

**Feature Branch**: `023-admin-pin`

**Created**: 2026-12-23

**Status**: Implemented

**Input**: User description: "Q4 admin PIN"

**Catatan penyelarasan**: Dashboard sudah memiliki frasa sandi (`lock.rs`): hash Argon2, layar kunci saat mulai, reauth 120 detik, jeda berlipat setelah lima kesalahan, dan kode pemulihan sekali pakai. Spec ini mendefinisikan perilaku itu sebagai kontrak. "PIN" berarti frasa sandi yang boleh berupa angka.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Orang tua memasang PIN pertama kali (Priority: P1)

Saat dashboard dibuka pertama kali, orang tua membuat PIN minimal enam karakter. Dashboard menyimpannya sebagai hash, lalu membuka sesi.

**Why this priority**: Tanpa PIN tersimpan, tidak ada tindakan yang dapat dilindungi.

**Independent Test**: Buka dashboard baru, buat PIN, tutup dan buka lagi. Dashboard harus meminta PIN.

**Acceptance Scenarios**:

1. **Given** belum ada PIN, **When** orang tua memasukkan PIN enam karakter dua kali dengan nilai sama, **Then** PIN tersimpan dan dashboard terbuka.
2. **Given** belum ada PIN, **When** PIN kurang dari enam karakter, **Then** dashboard menolak dengan pesan jelas.
3. **Given** PIN sudah ada, **When** dashboard dibuka lagi, **Then** layar kunci tampil sebelum data apa pun.

---

### User Story 2 - Tindakan sensitif meminta PIN lagi (Priority: P1)

Setelah dashboard terbuka, tindakan yang dapat melemahkan kontrol atau menghapus data meminta PIN lagi. Konfirmasi berlaku 120 detik.

**Why this priority**: Layar yang terbuka tidak boleh cukup untuk melepas pasangan atau menghapus data.

**Independent Test**: Lepas pasangan tanpa konfirmasi, lalu dengan PIN benar.

**Acceptance Scenarios**:

1. **Given** dashboard terbuka, **When** orang tua menekan "Lepas pasangan", **Then** PIN diminta dan tindakan dibatalkan bila PIN salah.
2. **Given** PIN baru dikonfirmasi, **When** orang tua menjalankan tindakan sensitif lain dalam 120 detik, **Then** PIN tidak diminta lagi.
3. **Given** konfirmasi berumur lebih dari 120 detik, **When** tindakan sensitif dijalankan, **Then** PIN diminta lagi.

---

### User Story 3 - PIN dapat diganti dan dipulihkan (Priority: P2)

Orang tua mengganti PIN dengan PIN lama. Bila PIN lupa, kode pemulihan sekali pakai mereset PIN.

**Why this priority**: PIN yang tidak dapat dipulihkan akan mengunci orang tua sendiri.

**Independent Test**: Buat kode pemulihan, lupakan PIN, pulihkan, lalu buat PIN baru.

**Acceptance Scenarios**:

1. **Given** dashboard terbuka, **When** orang tua mengganti PIN dengan PIN lama yang benar, **Then** PIN baru berlaku saat itu.
2. **Given** PIN lupa, **When** orang tua memakai kode pemulihan yang benar, **Then** dashboard membuka dan PIN dapat dibuat ulang.
3. **Given** kode pemulihan sudah dipakai, **When** kode yang sama dicoba lagi, **Then** ditolak.

---

### Edge Cases

- Lima PIN salah: jeda 30 detik. Setiap kesalahan berikutnya melipatgandakan jeda sampai maksimum satu jam.
- Dashboard ditutup saat jeda: jeda tetap berlaku setelah dibuka lagi.
- Berkas PIN rusak atau tidak terbaca: dashboard menolak membuat PIN baru atau membuka kunci. Pesan menyebut cara memulihkan.
- PIN sederhana (000000, 123456): diizinkan, tetapi dapat diperingatkan.
- Penyimpanan gagal saat membuat atau mengganti PIN: PIN lama tetap berlaku, tidak ada PIN setengah tersimpan.
- Dashboard dipindah perangkat: PIN tidak ikut. Kode pemulihan atau berkas data yang memindahkannya.
- Ponsel anak tidak terpengaruh: PIN hanya melindungi dashboard orang tua.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Dashboard MUST mulai terkunci pada setiap proses baru, dan MUST NOT menampilkan data sebelum dibuka.
- **FR-002**: PIN MUST minimal enam karakter. Angka saja diperbolehkan sebagai PIN, dan teks bebas juga diperbolehkan. Satuan: `chars().count()` (nilai skalar Unicode).
- **FR-003**: Dashboard MUST menyimpan hanya hash PIN (Argon2), dan MUST NOT menyimpan, menampilkan, atau mencatat PIN asli.
- **FR-004**: Setelah lima PIN salah, dashboard MUST memberi jeda 30 detik, lalu melipatgandakan jeda setiap kesalahan berikutnya sampai maksimum satu jam.
- **FR-005**: Selama terkunci, dashboard MUST hanya mengizinkan perintah layar kunci: status kunci, buat PIN, buka kunci, status pemulihan, dan pulihkan.
- **FR-006**: Tindakan sensitif MUST meminta PIN setelah dibuka, dan konfirmasi MUST berlaku paling lama 120 detik.
- **FR-007**: Daftar tindakan sensitif MUST mencakup: lepas pasangan, ubah aturan perangkat, blokir aplikasi, blokir domain, ubah jam blokir, ubah konfigurasi jarak jauh, mulai atau hentikan mode fokus, buat kode pemulihan, hapus semua data, dan impor state.

**Sumber kebenaran**: `SENSITIVE_COMMANDS` di `code/desktop-dashboard/src-tauri/src/lock.rs`. Perintah tambahan di luar daftar di atas (mis. `write_records`, `prune_records`, `dismiss_sos`) masuk karena mengubah state atau memicu aksi berbahaya. Bila daftar berubah, FR ini mengikuti `lock.rs`.
- **FR-008**: Ganti PIN MUST meminta PIN lama yang benar.
- **FR-009**: Kode pemulihan MUST dibuat sekali tampil, disimpan sebagai hash, dan MUST hanya dapat dipakai sekali untuk mereset PIN.
- **FR-010**: Berkas PIN yang rusak MUST NOT diperlakukan sebagai instalasi baru.
- **FR-011**: Penyimpanan PIN MUST atomik: kegagalan menyimpan tidak boleh menghapus PIN lama.
- **FR-012**: Dashboard MUST menampilkan status: PIN terpasang atau tidak, terkunci atau terbuka, dan sisa jeda.

### Key Entities

- **PIN**: rahasia pengguna minimal enam karakter.
- **Hash PIN**: hasil Argon2 yang disimpan.
- **Status kunci**: terpasang, terbuka, sisa jeda.
- **Kode pemulihan**: rahasia sekali pakai, disimpan sebagai hash.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Orang tua dapat memasang PIN dalam waktu kurang dari satu menit.
- **SC-002**: 100 persen proses dashboard baru mulai terkunci.
- **SC-003**: 0 kemunculan PIN asli di berkas tersimpan atau log pada pemeriksaan otomatis.
- **SC-004**: Setelah lima PIN salah, percobaan berikutnya tertunda minimal 30 detik.
- **SC-005**: Kode pemulihan mereset PIN tepat satu kali pada 100 persen percobaan.
- **SC-006**: 100 persen perintah sensitif di FR-007 meminta konfirmasi PIN bila konfirmasi terakhir lebih dari 120 detik.

## Assumptions

- PIN melindungi dashboard orang tua di komputer, bukan ponsel anak dan bukan isi folder data dari pengguna yang memegang disk.
- PIN tersimpan per dashboard, bukan per akun pusat.
- Pemulihan utama adalah kode pemulihan, bukan pasangan ulang. Pasangan ulang tidak mereset PIN dashboard.
- Pinjaman sertifikat TLS tetap terpisah dari PIN.
- Frasa sandi bebas teks tetap didukung; PIN angka hanyalah salah satu bentuknya.
