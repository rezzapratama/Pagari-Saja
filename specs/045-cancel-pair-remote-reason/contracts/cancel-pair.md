# Kontrak: POST /cancel-pair (dashboard orang tua, port pairing 48219, TLS)

**Sifat**: aditif, kecuali D-04 (`/status` menjawab 500 saat penanda gagal disimpan). D-04 bukan aditif, disetujui Rezza opsi A (2026-12-29), dan dinaikkan dengan versi protokol status `2` (keputusan Rezza 2026-12-31). Asal keputusan body JSON dan urutan cek adalah keputusan agen yang disetujui koordinator (2026-12-30), bukan persetujuan maintainer.

## Kompatibilitas dua arah

- Perangkat anak lama dengan dashboard orang tua baru: perangkat anak lama tidak memanggil `/cancel-pair`. Pairing dan `/status` tetap bekerja seperti sebelumnya.
- Perangkat anak baru dengan dashboard orang tua lama: dashboard orang tua lama menjawab 404 untuk `/cancel-pair`. `doCancel` mengembalikan `false` dan mencatat `cancel_failed`. Pairing di perangkat anak tidak berubah.
- Dashboard orang tua baru dengan perangkat anak lama: tidak ada permintaan pembatalan. Pairing lama tanpa release code ditolak 401 bila perangkat anak tetap memanggil.
- Keamanan body: body tidak pernah dicatat. Galat parsing body mencatat kode tetap (`unauthorized`), bukan isi body.

## Permintaan

- Metode: `POST`
- Path: `/cancel-pair`
- Header: `Content-Type: application/json`
- Body: `{"token": "<token>", "code": "<release_code>"}`. Rahasia tidak di query string, sehingga tidak tercatat di log akses (Prinsip IV).
- Versi ini tidak membaca header Correlation ID dari perangkat anak. Dashboard orang tua membuat ID sendiri dan mengembalikannya di header respons `X-Correlation-Id`.

## Urutan cek

1. Kredensial (401 `unauthorized`): body tidak valid atau bukan UTF-8 (tidak dibedakan, agar tidak membocorkan keberadaan pairing), token tidak cocok dengan pairing mana pun, release code tidak cocok, atau release code kosong.
2. Aturan pairing (409 `too_old`): pairing lebih dari 600 detik, atau sudah menerima status (`status_seen` atau token ada di `statuses`).
2b. Izin orang tua (409 `parent_grant`): ada ParentGrant aktif (belum dicabut) dengan `parent_id` sama dengan `child_id` perangkat.
2c. Audit `cancel.requested` gagal dicatat (500 `cancel_not_saved`): daftar tidak diubah.
3. Penyimpanan (500 `cancel_not_saved`): daftar tidak diubah, karena penyimpanan adalah satu-satunya komit dan tidak ada rollback.
4. Audit `cancel.ok` dan penghapusan aturan terjadi setelah komit. Gagal di sana tidak mengubah jawaban 200.

Daftar pairing hanya diubah pada langkah 3 (komit). Langkah 2c hanya menulis audit percobaan dan tidak mengubah daftar. Langkah 1 dan 2 tidak mengubah apa pun.

Di luar kontrak ini: GET, body terlalu besar (413), dan panjang tidak diketahui (411) yang dijawab sebelum routing. Jawaban itu tidak punya Correlation ID dan tidak dicatat.

## Respons

Teks body di bawah adalah kode mesin tetap (bahasa Inggris). Pesan untuk orang tua di dashboard orang tua berbahasa Indonesia dan ada di sisi dashboard orang tua, bukan di respons ini.

| Status | Body | Arti |
|--------|------|------|
| 200 | `cancelled` | pairing dihapus |
| 401 | `unauthorized` | kredensial tidak cocok, release code kosong, atau pairing tidak ditemukan (termasuk pembatalan kedua) |
| 409 | `too_old` | pairing lebih dari 600 detik atau sudah menerima status |
| sama dengan `/pair` | `locked_try_later` | terkunci sementara oleh penghitung gagal (5 kegagalan per sumber, 60 detik), pairing tidak berubah. Hanya 401 yang dihitung; 409 dan 500 tidak. Kunci berakhir 60 detik setelah kegagalan kelima, lalu hitungan direset |
| 409 | `parent_grant` | pairing punya izin orang tua aktif; dilepas lewat aplikasi orang tua yang memegangnya |
| 500 | `cancel_not_saved` | penyimpanan gagal, daftar tidak diubah |

## Perubahan pada `/status` (FR-003)

| Status | Body | Arti |
|--------|------|------|
| 200 | sama seperti sebelumnya, ditambah field `"status_protocol": 2` | status diterima dan penanda tersimpan |
| 500 | `status_not_saved` | penanda tidak tersimpan. Memori tidak berubah. Perangkat anak mencoba lagi pada tick berikutnya (`pushStatus`) |

## Kontrak galat seragam

| Kode | Arti | Dicatat sebagai |
|------|------|------------------|
| `unauthorized` | kredensial tidak cocok, release code kosong, atau pairing tidak ada | `cancel.refused` |
| `too_old` | pairing lebih dari 600 detik atau sudah menerima status | `cancel.refused` |
| `parent_grant` | pairing punya izin orang tua | `cancel.refused` |
| `cancel_not_saved` | penyimpanan gagal, daftar tidak diubah | `cancel.error` |
| `rules_cleanup_failed` | pembatalan sah, penghapusan aturan gagal setelah komit | `cancel.error` |
| `status_not_saved` | penyimpanan penanda gagal | `status.error` |
| `cancelled` | pairing dihapus | `cancel.ok` |

Aturan log: tepat satu baris `eprintln!` per permintaan pembatalan, berisi Correlation ID, nama peristiwa di atas, dan kode hasil. Tidak ada token, release code, atau data anak (FR-010). Catatan audit `record_audit`: `cancel.requested` sebelum komit dan `cancel.ok` sesudah komit (FR-004).

Hasil satu baris akhir (prioritas): `cancelled` bila komit dan audit `cancel.ok` berhasil. Bila audit `cancel.ok` gagal, `result` tetap `cancelled` dan baris memuat `audit=failed`. Bila penghapusan aturan gagal, `result` = `rules_cleanup_failed` dan baris memuat `audit=failed` bila audit juga gagal.

Sisi perangkat anak: `PairingClient.doCancel` menangkap galat, mencatat kode tetap `cancel_failed` ke `LastErrorStore`, dan mengembalikan `false`.

Untuk iOS: pairing belum ada di `ios-agent`. Kontrak ini berlaku saat pairing iOS dibuat (di luar spec ini).

## Keamanan

- Hanya dipanggil lewat TLS yang dipin ke sertifikat pairing.
- Tidak ada perubahan pada `/pair`, `/rules`, `/release`, atau isi `/status` selain penanda di atas.

## Kompatibilitas

Permintaan pembatalan aditif. Jawaban sukses `/status` memuat `"status_protocol": 2`. Dashboard orang tua lama tidak mengirim field ini (versi 1). Perangkat anak versi lama tetap menerima 500 saat penyimpanan gagal, sesuai D-04. Rollback: hapus field dan jalur 500, lihat plan.
