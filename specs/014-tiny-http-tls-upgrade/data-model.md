# Data Model: Upgrade TLS Dashboard

**Feature**: `014-tiny-http-tls-upgrade`

Tidak ada skema database baru. Data di bawah adalah entitas yang dilihat oleh lapisan TLS.

## ServerCertificate

Sertifikat dan kunci yang dipakai `tiny_http::Server::https`.

| Field | Type | Aturan |
|-------|------|--------|
| chain | `Vec<CertificateDer<'static>>` | Tidak boleh kosong (FR-002) |
| private_key | `PrivateKeyDer<'static>` | Harus cocok dengan sertifikat (FR-003) |
| source | berkas PEM di direktori aplikasi | Tidak berubah setelah pairing pertama |

**Validasi**: Rantai kosong atau kunci tidak valid → server tidak start, galat dicatat (FR-004). Tidak ada panic.

## TlsSession

Satu koneksi masuk.

| Field | Type | Aturan |
|-------|------|--------|
| peer_addr | `SocketAddr` | Dari TCP, bukan dari header |
| protocol_version | TLS 1.2 atau 1.3 | Tidak berubah dari sekarang |
| state | handshake / aktif / ditutup | Ditutup pada timeout atau galat |

**Transisi**: handshake → aktif → ditutup. Handshake gagal → ditutup. Tidak ada sesi yang tersimpan.

## DevicePin

Tersimpan di sisi perangkat, bukan di dashboard.

| Field | Type | Aturan |
|-------|------|--------|
| device_id | string | Identitas perangkat |
| cert_fingerprint | 32 byte | Fingerprint sertifikat server dashboard |
| paired_at | timestamp | Waktu pairing |

**Validasi**: Dashboard tidak boleh mengubah sertifikat yang disajikan, jika tidak pin lama gagal (FR-002, SC-006).

## RequestLimits

Konstanta yang dipertahankan.

| Batas | Sumber |
|-------|--------|
| Ukuran body maksimum | `vendor/tiny_http` `MAX_BODY` |
| Jumlah header maksimum | `vendor/tiny_http` `MAX_HEADERS` |
| Panjang baris maksimum | `vendor/tiny_http` `MAX_LINE` |
| Waktu baca/tulis | konfigurasi crate desktop |

Tidak ada field yang berubah pada spec ini.
