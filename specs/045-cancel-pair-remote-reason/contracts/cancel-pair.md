# Kontrak: POST /cancel-pair (dashboard orang tua, port pairing 48219, TLS)

**Sifat**: aditif, kecuali perubahan status 500 (`/status` menjawab 500 saat penanda gagal disimpan). Perubahan ini bukan aditif, disetujui maintainer opsi A (2026-12-29), dan dinaikkan dengan versi protokol status `2` (keputusan maintainer 2026-12-31). Asal keputusan body JSON dan urutan cek adalah keputusan agen yang disetujui koordinator (2026-12-30), bukan persetujuan maintainer.

## Kompatibilitas dua arah

- Perangkat anak lama dengan dashboard orang tua baru: perangkat anak lama tidak memanggil `/cancel-pair`. Pairing dan `/status` tetap bekerja seperti sebelumnya.
- Perangkat anak baru dengan dashboard orang tua lama: dashboard orang tua lama menjawab 404 untuk `/cancel-pair`. `doCancel` mengembalikan `false` dan mencatat `cancel_failed`. Pairing di perangkat anak tidak berubah.
- Dashboard orang tua baru dengan perangkat anak lama: tidak ada permintaan pembatalan. Pairing lama tanpa kode pembatalan ditolak 401 bila perangkat anak tetap memanggil.
- Keamanan body: body tidak pernah dicatat. Galat parsing body mencatat kode tetap (`unauthorized`), bukan isi body.

## Permintaan

- Metode: `POST`
- Path: `/cancel-pair`
- Header: `Content-Type: application/json`
- Body: `{"token": "<token>", "code": "<release_code>"}`. Rahasia tidak di query string, sehingga tidak tercatat di log akses (Prinsip IV).
- Versi ini tidak membaca header tanda pengenal permintaan dari perangkat anak. Dashboard orang tua membuat ID sendiri dan mengembalikannya di header respons `X-Correlation-Id`.

## Urutan cek

0. Terkunci (kode terkunci sementara, sama dengan `/pair`, lihat pairing.rs baris 631): bila penghitung kegagalan untuk sumber ini sedang terkunci, jawab dan berhenti. Dicek lebih dulu, sebelum kredensial (A1, koordinator 2026-12-31).
1. Kredensial (401 `unauthorized`): body tidak valid atau bukan UTF-8 (tidak dibedakan, agar tidak membocorkan keberadaan pairing), token tidak cocok dengan pairing mana pun, kode pembatalan tidak cocok, atau kode pembatalan kosong.
2. Aturan pairing (409 `too_old`): pairing lebih dari 600 detik, atau sudah menerima status (`status_seen` bernilai `true` atau `None`, atau token ada di `statuses`). `None` berarti berkas tanpa penanda, diperlakukan sudah pernah melapor (H1).
2b. Izin orang tua (409 `parent_grant`): ada ParentGrant aktif (belum dicabut) dengan `parent_id` sama dengan `child_id` perangkat.
3. Penyimpanan (500 `cancel_not_saved`): daftar tidak diubah, karena penyimpanan adalah satu-satunya komit dan tidak ada rollback.
4. Audit `cancel.ok` ditulis hanya setelah komit berhasil. Gagal di sana tidak mengubah jawaban 200 dan dicatat satu baris dengan audit=gagal.
5. Penghapusan aturan per perangkat dengan simpan terpisah. Gagal di sana tidak mengubah jawaban 200.

Daftar pairing hanya diubah pada langkah 3 (komit). Langkah 1 dan 2 tidak mengubah apa pun. Tidak ada catatan audit untuk percobaan yang gagal sebelum komit.

Di luar kontrak ini: GET, body terlalu besar (413), dan panjang tidak diketahui (411) yang dijawab sebelum routing. Jawaban itu tidak punya tanda pengenal permintaan dan tidak dicatat. Keputusan A2 (koordinator 2026-12-31): body di atas 1 MiB dijawab 413 seperti HTTP yang ada, tanpa tanda pengenal dan tanpa baris log.

## Respons

Body galat `/cancel-pair` berbentuk JSON `{"code": <kode mesin>, "message": <teks Indonesia>}` untuk semua jawaban galat di tabel. `/status` 500 `status_not_saved` (baru, 045) memakai JSON dengan pesan Indonesia (D2, 2027-01-01). `/pair` 500 `pairing_not_saved` tetap teks polos, tanpa perubahan wire (C2-pair opsi B, 2027-01-01; revisi C-01 opsi B). Jawaban `/status` selain 500 dan jawaban `/pair` lainnya tetap teks polos (kode saja), seperti sebelumnya (pengecualian IX kedua; keputusan agen 2027-01-01, H-1). Kode mesin tetap sebagai pengenal API. Pesan hanya untuk ditampilkan dan tidak pernah dibaca sebagai kode (C4, koordinator 2026-12-31). Jawaban `locked_try_later` memakai HTTP 429 dengan body ini (U1, koordinator 2026-12-31). HP menganggap 429 sebagai gagal (T046).

Kode mesin di body tetap bahasa Inggris. Teks `message` di body berbahasa Indonesia. Kontrak ini sumber teks Indonesia ada di `values/strings.xml` (T026b); tabel di kontrak adalah acuan isinya untuk body galat. Perangkat anak memakai teks tampilan dari berkas string (T026b) per kode (D6, 2027-01-01).

| Status | Body | Arti |
|--------|------|------|
| 200 | `cancelled` | pairing dihapus |
| 401 | `{"code": "unauthorized", "message": "Pembatalan belum berhasil. Pairing tidak diubah."}` | kredensial tidak cocok, kode pembatalan kosong, atau pairing tidak ditemukan (termasuk pembatalan kedua) |
| 409 | `{"code": "too_old", "message": "Pairing ini sudah terlalu lama atau sudah menerima status. Lepas pairing lewat aplikasi orang tua yang memegangnya."}` | pairing lebih dari 600 detik atau sudah menerima status |
| 429 | `{"code": "locked_try_later", "message": "Terlalu banyak percobaan pembatalan. Coba lagi sekitar 60 detik lagi."}` | terkunci sementara oleh penghitung pembatalan: 5 kegagalan 401 per sumber, kunci 60 detik sejak kegagalan kelima. Penghitung pembatalan terpisah dari penghitung `/pair`. Hanya 401 yang dihitung; 429, 409, dan 500 tidak (A3 dan A4, 2027-01-01). Setelah kunci berakhir, penghitung dihapus. Pembatalan yang sukses tidak menghapus penghitung. Pairing tidak berubah. Jawaban `/pair` tidak diubah (U1, U12, koordinator 2026-12-31) |
| 409 | `{"code": "parent_grant", "message": "Pairing ini punya izin orang tua. Lepas lewat aplikasi orang tua yang memegangnya."}` | pairing punya izin orang tua aktif; dilepas lewat aplikasi orang tua yang memegangnya |
| 500 | `{"code": "cancel_not_saved", "message": "Pembatalan belum tersimpan. Pairing masih ada. Coba lagi."}` | penyimpanan gagal, daftar tidak diubah |

## Perubahan pada `/status` (FR-003)

| Status | Body | Arti |
|--------|------|------|
| 200 | body JSON `{"status_protocol": 2}` (I3). Perangkat lama hanya membaca kode status dan tidak mengurai isi body (`SyncClient.kt`) | status diterima dan penanda tersimpan |
| 500 | `{"code": "status_not_saved", "message": "Status belum tersimpan. Coba lagi pada sinkronisasi berikutnya."}` | penanda tidak tersimpan. Memori tidak berubah. Perangkat anak mencoba lagi pada tick berikutnya (`pushStatus`) |

## Kontrak galat seragam

| Kode | Arti | Dicatat sebagai |
|------|------|------------------|
| `unauthorized` | kredensial tidak cocok, kode pembatalan kosong, atau pairing tidak ada | `cancel.refused` |
| `locked_try_later` | penghitung pembatalan terkunci 60 detik, HTTP 429 (M4, 2027-01-01) | `cancel.refused` |
| `too_old` | pairing lebih dari 600 detik atau sudah menerima status | `cancel.refused` |
| `parent_grant` | pairing punya izin orang tua | `cancel.refused` |
| `cancel_not_saved` | penyimpanan gagal, daftar tidak diubah | `cancel.error` |
| `rules_cleanup_failed` (hanya log, bukan kode jawaban) | pembatalan sah, penghapusan aturan gagal setelah komit | jawaban 200, log saja (H4, koordinator 2026-12-31) |
| `status_not_saved` | penyimpanan penanda gagal | `status.error` |
| `cancelled` | pairing dihapus | `cancel.ok` |
| `pairing_not_saved` | penyimpanan pairing gagal di `/pair`; body teks biasa `pairing_not_saved`, tidak berubah (C2-pair opsi B) | sesuai perilaku `/pair` yang ada, tanpa perubahan wire |

Aturan log: tepat satu baris `eprintln!` per permintaan pembatalan, berisi tanda pengenal permintaan, nama peristiwa di atas, dan kode hasil. Tidak ada token, kode pembatalan, atau data anak (FR-010). Catatan audit `record_audit`: hanya `cancel.ok`, ditulis setelah komit berhasil (FR-004).

Bila komit gagal, `result` = `cancel_not_saved` dan tidak ada catatan audit. Hasil satu baris akhir (prioritas): `cancelled` bila komit dan audit `cancel.ok` berhasil. Bila audit `cancel.ok` gagal, `result` tetap `cancelled` dan baris memuat `audit=gagal`. Bila penghapusan aturan gagal, `result` = `rules_cleanup_failed` dan baris memuat `audit=gagal` bila audit juga gagal.

Setelah pembatalan berhasil, token itu tidak dikenal: `/status` dan `/rules` dengan token itu dijawab 401, seperti token tidak dikenal lainnya (L-4).

Sisi perangkat anak: `PairingClient.doCancel` menangkap galat, mencatat kode tetap `cancel_failed` ke `LastErrorStore`, dan mengembalikan `false`.

Untuk iOS: pairing belum ada di `ios-agent`. Kontrak ini berlaku saat pairing iOS dibuat (di luar spec ini).

## Pemetaan hasil ke kode (dari spec 045)

Setiap hasil yang terlihat pengguna di spec punya tepat satu pasangan di sini. Teks pesan untuk tiap kode ada di tabel Respons di atas.

| Hasil di spec | Kode di kontrak |
|---|---|
| Pembatalan berhasil | 200 `cancelled` |
| Kredensial salah, kode pembatalan kosong, pairing tidak ada, pembatalan kedua | 401 `unauthorized` |
| Lewat 600 detik atau sudah menerima status | 409 `too_old` |
| Pairing punya izin orang tua aktif | 409 `parent_grant` |
| Terkunci sementara | 429 `locked_try_later` |
| Penyimpanan pembatalan gagal | 500 `cancel_not_saved` |
| Penyimpanan penanda status gagal | 500 `status_not_saved` (`/status`) |
| Penulisan catatan audit gagal setelah komit | 200 `cancelled`, log dengan `audit=gagal` |
| Penghapusan aturan gagal setelah komit | 200 `cancelled`, hanya log (`rules_cleanup_failed`) |
| Body terlalu besar, panjang tidak diketahui | 413 dan 411, di luar kontrak |

## Keamanan

- Hanya dipanggil lewat TLS yang dipin ke sertifikat pairing.
- Tidak ada perubahan pada `/rules`, `/release`, atau isi `/status` selain penanda di atas.
- `/pair`: jawaban sukses tidak berubah. 500 `pairing_not_saved` tetap berbody teks biasa seperti sebelumnya (C2-pair opsi B, 2027-01-01; revisi C-01 opsi B). Perangkat lama tetap membacanya sebagai gagal. Perubahan internal (T036, T043, T044) tidak mengubah jawaban. Satu perubahan perilaku internal tidak terlihat di jawaban: kode lama tetap berlaku bila simpan gagal (T043, C1 2027-01-01); rincian di spec.md Clarifications 2027-01-01.

## Kompatibilitas

Permintaan pembatalan aditif. Jawaban sukses `/status` memuat `"status_protocol": 2`. Dashboard orang tua lama tidak mengirim field ini (versi 1). Perangkat anak versi lama tetap menerima 500 saat penyimpanan gagal, sesuai keputusan status 500. Rollback: satu jalur, lihat plan (Rencana rollback). Jawaban `/status` kembali seperti semula. Perangkat anak lama membaca 500 sebagai gagal tanpa membaca body (`pushStatus`), sehingga body JSON baru aman (D2; tes T008a).

## Teks galat Android (pembatalan gagal)

Teks Indonesia satu-satunya, dipakai T025c dan T026b:

> Pembatalan belum berhasil. Pairing masih ada di dashboard orang tua. Coba lagi, atau lepaskan pairing lewat aplikasi orang tua yang memegangnya.

## Daftar nama baris log

Semua nama di bawah adalah pengenal mesin (Prinsip IX, pengecualian tidak diperlukan). Tidak ada nama lain di 045.

- `cancel.ok`: pembatalan berhasil di dashboard (satu baris per permintaan, FR-010).
- `cancel.refused`: permintaan ditolak (401, 409, atau 429), tanpa token atau kode.
- `cancel.error`: galat simpan saat pembatalan; jawaban tetap sesuai tabel galat.
- `status.error`: penanda status gagal disimpan; `last_error` = `status_not_saved` (T013i).
- `cancel_failed`: perangkat anak mencatat kegagalan `doCancel` ke `LastErrorStore` (sisi perangkat anak).
- `rules_cleanup_failed`: kode hasil di baris log bila pembersihan aturan gagal (FR-004).

"Pairing masih aktif" merujuk pairing di dashboard orang tua, bukan status di HP anak.

Untuk `DISMISSED` (dialog ditutup paksa): "Pairing masih ada di dashboard orang tua. Lepas lewat aplikasi orang tua bila tidak diinginkan."

`CancelError` hanya dipetakan ke kode tetap; teks untuk pengguna hanya dari tabel di atas.

## Permukaan UniFFI (D1 opsi A)

Android tidak menyusun body dan tidak mengurai jawaban `/cancel-pair`. Keduanya dari inti Rust:

- `cancel_pair_body(token: String, code: String) -> String`: body JSON `{"token": ..., "code": ...}`.
- `parse_cancel_response(status: u16, body: String) -> CancelOutcome`: memetakan jawaban 200, 401, 409, 429, dan 500 ke hasil.
- `CancelOutcome` (`uniffi::Record`, bentuk untuk Android; bentuk internal inti bernama `CancelResult`): `succeeded: bool`, `code: String` (kode mesin tetap), `message: String` (teks Indonesia dari tabel di atas, kosong bila tidak ada).
- `dialog_allows_cancel(choice: DialogChoice) -> bool` dan `DialogChoice` (C1 opsi A, sudah ada).

`CancelError` tetap di dalam inti dan tidak diekspor. Sumber: Kartu D1 cmsg_016kTmogb9rJ9QiMZT9oyoNKBe8pVejnvHL8LA9mc6foHF (maintainer memilih A "Pindahkan ke inti Rust", 2027-01-02 04:56 UTC).

## Penanda `None` dan /status (A2, 2027-01-02)

- `/status` pada pairing dengan penanda `None`: 200 setelah status tersimpan (penanda menjadi sudah melapor), 500 `status_not_saved` bila simpan gagal. Tanpa 409.
- `/cancel-pair` pada penanda `None`: ditolak 409 `too_old`. `None` dianggap sudah pernah melapor, sehingga HP tidak bisa membatalkan sendiri.

## Pemetaan istilah (I11, 2027-01-02)

- "tanda pengenal permintaan" (spec) = header `X-Correlation-Id` (kontrak) = parameter internal `cid` (kode dan tasks).
