# Research: Presedensi Pengecualian Domain

**Feature**: `015-domain-exception-precedence` | **Date**: 2026-12-20

Bukti kode: `filterlist.rs:186`, `policy/matcher.rs:43-121`, `policy/mod.rs:131`, `sync.rs:658`, `RulesStore.kt:206`, `WebFilterService.kt:147`, `AppMonitorAccessibilityService.kt:289`.

## D1: Parser menyimpan pengecualian

- **Decision**: Tambah `LineOutcome::Exception(String)`. `parse_line` memotong awalan `@@` lalu memproses sisa baris dengan aturan yang sama seperti blokir.
- **Rationale**: Bentuk yang didukung tetap satu sumber aturan. Baris `@@` yang tidak valid tetap mendapat `SkipReason` yang tepat.
- **Alternatives considered**:
  - Daftar pengecualian terpisah yang diparse ulang: duplikasi aturan.
  - Membuang `@@` seperti sekarang: tidak memenuhi FR-001.

## D2: Model langganan dan laporan

- **Decision**: `FilterSubscription` mendapat `exceptions: Vec<String>` dengan `#[serde(default)]`. `ImportReport` mendapat `accepted_exception: u32` dengan `#[serde(default)]`. `SkippedCounts.exception` tetap ada untuk baris `@@` tidak valid.
- **Rationale**: Berkas lama tetap terbaca. Hitungan diterima dan dilewati tetap terpisah (FR-006).
- **Alternatives considered**: Memakai ulang `skipped.exception` sebagai daftar diterima: menyesatkan.

## D3: Aturan keluarga

- **Decision**: `FamilyRules` mendapat `excepted_domains: Vec<String>` dengan `#[serde(default)]`. `policy/parse.rs` menambahkan kunci itu ke daftar kunci yang dikenal.
- **Rationale**: Payload lama tanpa kunci tetap valid (FR-010, Prinsip X).
- **Alternatives model**: Menyimpan pengecualian di luar `FamilyRules`: memecah snapshot yang seharusnya atomik.

## D4: Presedensi di matcher

- **Decision**: `DomainMatcher` menyimpan `excepted: HashSet<String>`. `PolicyEngine::check_domain_with_list` memeriksa `list_available` lebih dulu, lalu pengecualian, lalu blokir. Pengecualian dikembalikan sebagai `DomainDecision { blocked: false, matched_domain: None, category: Some("exception") }`.
- **Rationale**: Tidak menambah field pada record UniFFI, jadi binding Kotlin tidak berubah. Kategori menjelaskan alasan di riwayat (FR-008).
- **Alternatives considered**:
  - Field baru `excepted: bool`: mengubah record UniFFI dan semua binding.
  - Mengembalikan `matched_domain` berisi domain pengecualian: mencampur makna "cocok blokir".

## D5: Fail-closed

- **Decision**: Bila `list_available` false, pengecualian diabaikan dan hasilnya diblokir.
- **Rationale**: Mempertahankan invarian `!list_available || is_blocked` dan FR-011.

## D6: Payload ke perangkat

- **Decision**: `sync.rs` menambah `excepted_domains` pada payload aturan (struct di `sync.rs:2394`). Kunci dihilangkan bila kosong, dan `#[serde(default)]` dipakai saat membaca. `effective_exceptions()` menggabungkan pengecualian dari langganan yang aktif saja.
- **Rationale**: Satu sumber kebenaran dengan `blocked_domains`. Langganan nonaktif tidak boleh membuka domain.
- **Alternatives considered**: Mengirim pengecualian per langganan: payload lebih besar dan logika penggabungan pindah ke perangkat.

## D7: Jalur Android

- **Decision**: `RulesStore` menyimpan `exceptedDomains`. `WebFilterService` tidak berubah karena `PolicyEngine` sudah menerima aturan lengkap. `AppMonitorAccessibilityService` memeriksa pengecualian lewat fungsi UniFFI baru `domain_excepted(domain, excepted)`, sebelum daftar blokir.
- **Rationale**: Pencocokan suffix tetap di Rust, sesuai Prinsip I. Shim Kotlin tidak berisi keputusan bisnis.
- **Alternatives considered**: Mencocokkan suffix di Kotlin: duplikasi logika.

## D8: Kompatibilitas versi

- **Decision**: Tidak menaikkan versi protokol. Kunci `excepted_domains` opsional dan aditif.
- **Rationale**: Kode lama mengabaikan kunci tak dikenal pada payload JSON. Perlu dicek di `RulesStore` saat implementasi. Bila parser Kotlin ketat, naikkan versi dan tambahkan migrasi.
- **Alternatives considered**: Versi baru selalu: memaksa pembaruan semua perangkat.

## D9: Uji

- **Decision**: Tabel uji untuk parser (`@@` valid dan tidak valid), laporan impor, presedensi matcher (termasuk batas suffix dan subdomain), fail-closed, payload sync bolak-balik, dan uji JVM Kotlin untuk `RulesStore` serta aksesibilitas.
- **Rationale**: Memenuhi SC-001 sampai SC-005 dengan bukti otomatis tanpa perangkat fisik.
