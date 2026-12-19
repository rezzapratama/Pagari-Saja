# Contract: Payload Aturan dan Laporan Impor

**Feature**: `015-domain-exception-precedence`

## 1. Rules Payload (`/rules` dan `replace_rules_json`)

Payload adalah JSON objek. Kunci lama tetap. Kunci baru opsional.

```json
{
  "blocked_domains": ["iklan.example"],
  "excepted_domains": ["sekolah.example"],
  "domain_categories": { "iklan.example": "ad" },
  "blocked_packages": [],
  "always_allowed": [],
  "downtime": [],
  "time_limits": {}
}
```

| Aturan | Kontrak |
|--------|---------|
| Kompatibilitas | Payload tanpa `excepted_domains` valid dan berarti kosong |
| Pengirim | Kunci dihilangkan bila daftar kosong |
| Penerima lama | Harus mengabaikan kunci tak dikenal. Bila tidak, versi protokol naik |
| Normalisasi | Setiap entri ternormalisasi sebelum dipakai |

## 2. Perilaku Keputusan

| Kondisi | Hasil |
|---------|-------|
| Daftar filter tidak tersedia | Diblokir, pengecualian diabaikan |
| Host cocok pengecualian | Dibuka, kategori `exception` |
| Host cocok blokir | Diblokir |
| Selain itu | Dibuka |

Pengecualian menang atas daftar impor, daftar blokir orang tua, dan kategori.

## 3. Import Report (`filter-<id>.json`)

```json
{
  "total_lines": 5,
  "accepted_block": 1,
  "accepted_exception": 1,
  "skipped": { "exception": 1, "cosmetic": 0 },
  "samples": []
}
```

| Aturan | Kontrak |
|--------|---------|
| Baris `@@` valid | Dihitung di `accepted_exception`, disimpan di `exceptions` |
| Baris `@@` tidak valid | Dihitung di `skipped.exception` dengan alasan |
| Laporan lama | Tetap terbaca karena `accepted_exception` punya nilai default 0 |

## 4. Perubahan yang Dilarang

- Menambah field wajib pada payload.
- Mengubah nama atau makna kunci lama.
- Menerapkan pengecualian saat daftar filter tidak tersedia.
