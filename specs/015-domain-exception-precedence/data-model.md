# Data Model: Presedensi Pengecualian Domain

**Feature**: `015-domain-exception-precedence`

Semua field baru bersifat aditif dan opsional. Data lama harus tetap terbaca.

## ExceptionEntry

Satu domain yang dikecualikan.

| Field | Type | Aturan |
|-------|------|--------|
| domain | String | Ternormalisasi: huruf kecil, tanpa skema, path, port, atau titik akhir. Tidak boleh kosong |
| source | id langganan | Diturunkan saat penggabungan, tidak disimpan |

**Validasi**: Memakai `normalize_domain` yang sama dengan blokir. Bentuk `@@` yang tidak valid tidak menjadi entri.

## FilterSubscription (ditambah)

| Field | Type | Aturan |
|-------|------|--------|
| exceptions | `Vec<String>` | `#[serde(default)]`. Unik, urutan dipertahankan |

## ImportReport (ditambah)

| Field | Type | Aturan |
|-------|------|--------|
| accepted_exception | `u32` | `#[serde(default)]`. Jumlah baris `@@` valid |

`SkippedCounts.exception` tetap untuk baris `@@` yang tidak valid.

## FamilyRules (ditambah)

| Field | Type | Aturan |
|-------|------|--------|
| excepted_domains | `Vec<String>` | `#[serde(default)]`. Kunci dikenal di `policy/parse.rs` |

## DomainDecision (tanpa perubahan bentuk)

| Field | Nilai saat pengecualian |
|-------|------------------------|
| blocked | false |
| host | host ternormalisasi |
| matched_domain | None |
| category | Some("exception") |

## RulesPayload (ditambah)

| Field | Type | Aturan |
|-------|------|--------|
| excepted_domains | `Vec<String>` | Opsional. Dihilangkan bila kosong |

## RulesStore (ditambah, Kotlin)

| Field | Type | Aturan |
|-------|------|--------|
| exceptedDomains | Set<String> | Kosong bila kunci tidak ada |

## Transisi Keputusan

```text
host
 ├─ daftar filter tidak tersedia? → DIBLOKIR (fail-closed)
 ├─ cocok pengecualian?           → DIBUKA (category "exception")
 ├─ cocok daftar blokir?          → DIBLOKIR
 └─ selain itu                    → DIBUKA normal
```

## Aturan Pencocokan

- Suffix pada batas label: `contoh.com` cocok dengan `contoh.com` dan `sub.contoh.com`.
- Tidak cocok dengan `bukancontoh.com` atau `contoh.com.evil.net`.
- Pengecualian subdomain hanya membuka host yang cocok, bukan domain induk.
