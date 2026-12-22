# Research: PIN Admin Dashboard

## 1. PIN atau frasa sandi

**Decision:** Pakai mekanisme kunci yang ada. PIN adalah frasa sandi minimal enam karakter; angka saja diperbolehkan.

**Rationale:** Kode dan uji sudah ada. Menambah mode angka terpisah menambah cabang tanpa nilai keamanan tambahan.

**Alternatives from earlier discussion:** PIN angka wajib enam digit. Ditolak karena frasa sandi lebih kuat dan pengguna boleh memilih angka sendiri.

## 2. Daftar perintah sensitif

**Decision:** `SENSITIVE_COMMANDS` di `lock.rs` menjadi satu sumber. Tambahkan perintah yang mengubah kebijakan, kredensial, atau menghapus data: `set_remote_config`, `set_downtime`, `set_time_limits`, `set_always_allowed`, `set_capability`, `set_keywords`, `set_call_rules`, `grant_app_exception`, `clear_app_exceptions`, `delete_all_records`, `import_state`, `set_zones`, `set_emergency_contact`, `set_retention_days`, `set_silent_mode`, `set_chat_evidence`, `wipe_chat_evidence`, `set_message_content_consent`, `set_remote_session_consent`, `dismiss_sos`, `write_records`, `prune_records`, `delete_domain_entry`, `clear_domain_history`.

**Rationale:** Spec FR-007 menuntut semua tindakan yang dapat melemahkan kontrol atau menghapus data. Daftar sekarang hanya berisi sebagian.

**Alternatives considered:** Membiarkan daftar pendek agar tidak sering meminta PIN. Ditolak karena tindakan berbahaya justru yang paling perlu.

## 3. Jeda

**Decision:** Pertahankan perilaku ada: lima kesalahan pertama gratis, lalu 30 detik berlipat ganda sampai satu jam. Jeda tersimpan.

**Rationale:** Sudah diuji (`wrong_passphrases_lead_to_growing_waits`). Spec diselaraskan ke nilai ini.

**Alternatives considered:** Jeda tetap 30/60/300. Ditolak karena berhenti bertumbuh setelah tiga kesalahan.

## 4. Pemulihan

**Decision:** Kode pemulihan sekali pakai adalah jalur reset. Pasangan ulang tidak mereset PIN.

**Rationale:** PIN adalah state lokal dashboard, bukan state pasangan. Kode pemulihan sudah ada dan diuji (`a_recovery_code_resets_the_passphrase_once`).

**Alternatives considered:** Reset lewat pasangan ulang. Ditolak karena tidak benar secara teknis dan memberi jalan pintas ke siapa pun yang memegang ponsel anak.

## 5. Reauth

**Decision:** Konfirmasi PIN berlaku 120 detik untuk tindakan sensitif. Ini perilaku ada.

**Rationale:** Menyeimbangkan keamanan dan pemakaian. Diuji di `reauth_needs_an_unlocked_dashboard`.

## 6. Uji kontrak

**Decision:** Tambah uji yang memeriksa setiap perintah di FR-007 ada di `SENSITIVE_COMMANDS` atau ada di daftar pengecualian dengan alasan.

**Rationale:** Mencegah daftar menyusut diam-diam saat perintah baru ditambah.
