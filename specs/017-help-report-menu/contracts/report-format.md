# Kontrak: Format Laporan

**Fitur**: [spec.md](../spec.md) | **Modul**: `opg-core::report`

## Fungsi

```rust
pub fn build_report(input: ReportInput) -> Result<RenderedReport, ReportError>;
```

Subjek tetap `[Pagari] Laporan masalah` di semua bahasa. Alamat penerima diisi platform, bukan inti.

## Struktur body lengkap

Urutan bagian tetap. Label mengikuti `input.language`.

```text
[Pagari] Laporan masalah

Jenis: <Bug|Saran fitur|Data salah|Lainnya>
Dampak: <Tidak bisa dipakai|Mengganggu|Kecil>
Bahasa app: <Indonesia|Inggris|Melayu Malaysia>
Waktu: <YYYY-MM-DD HH:MM>

Apa terjadi:
<observed>

Apa diharapkan:
<expected>

Langkah reproduksi:
<steps atau "Tidak diisi">

Diagnostik:
- Versi app: <nilai>
- Platform: <nilai>
- Versi sistem: <nilai>
- Model perangkat: <nilai>
- Layanan aktif: <nilai>
- Izin: <nilai>
- Versi aturan: <nilai>
- Status pairing: <nilai>
- Galat terakhir: <nilai>
```

Aturan:

- Baris diagnostik hanya muncul bila item ada.
- Nilai kosong atau karakter kontrol dibersihkan di inti.
- Urutan diagnostik tetap sesuai allowlist, bukan urutan input.
- `body_full` memuat semua bagian.
- Batas `body_summary`: konstanta `MAX_BODY_CHARS` bernilai 1800 karakter. Di atasnya, body ringkas memuat header, jenis, dampak, waktu, ringkasan 10 baris pertama teks pengguna, dan catatan bahwa lampiran berisi versi lengkap.
- `attachment_name`: `laporan-pagari-<YYYYMMDD-HHMM>.txt`.
- Tidak ada PII di body. Nama perangkat tidak pernah masuk.

## Galat

| Varian | Kondisi | Pesan pengguna |
|---|---|---|
| `EmptyObserved` | `observed` kosong | Isi apa yang terjadi. |
| `EmptyExpected` | `expected` kosong | Isi apa yang diharapkan. |
| `TooLong` | Field melebihi 4000 karakter | Teks terlalu panjang. Maksimum 4000 karakter. |
| `TooManyDiagnostics` | Lebih dari 10 item | Terlalu banyak data diagnostik. |

Enum memakai `thiserror::Error` dan `uniffi::Error`.

## Jaminan Privasi

Tipe `ReportInput` tidak memiliki field untuk token, frasa sandi, nama anak, nama perangkat, domain, isi pesan, daftar aplikasi, atau lokasi. Pelanggaran tertangkap saat kompilasi, bukan saat runtime.

## Uji Wajib

1. `observed` kosong gagal dengan `EmptyObserved`.
2. Item diagnostik duplikat dibuang.
3. Nilai berisi `\n` atau karakter kontrol dibersihkan.
4. Body 100 baris menghasilkan `needs_attachment` benar.
5. Subjek sama untuk ketiga bahasa.
6. Label berubah sesuai bahasa.
7. Tidak ada nama perangkat di hasil (uji tipe, bukan string).
