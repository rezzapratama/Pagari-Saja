# Data Model: Tambah Ikon Menu dan Motion Android

**Tanggal**: 2026-12-28 | **Spec**: [spec.md](spec.md)

Tidak ada model data persisten baru. Semua entitas berikut adalah state sementara di memori, `savedInstanceState`, atau resource tampilan.

## Entitas

| Entitas | Field | Sumber | Aturan |
|---|---|---|---|
| MenuItem | title, iconRes, contentDescription, action | Resource string, drawable XML, aksi layar | Setiap baris menu di layar utama, izin, dan tentang memiliki ikon 24 dp di sebelah kiri judul (FR-001 s.d. FR-004, FR-020). |
| StatusIcon | status, color, iconRes | Status izin atau kapabilitas aktual | `ACTIVE` hijau, `INACTIVE` merah, `UNSUPPORTED` abu-abu. Warna berubah saat status berubah (FR-005, FR-021). |
| AccessibleIcon | contentDescription, fallbackDescription | String resource per ikon | Setiap ikon memiliki deskripsi fungsi. Deskripsi fallback dipakai jika string kosong (FR-006). |
| SkeletonScreen | rowCount, layoutSlots, visible, errorMessage | Konfigurasi layar pemuatan | Tampil instan saat pemuatan mulai. Tata letak meniru konten asli (6 baris diagnostik, 2 baris ringkasan izin). Hilang saat konten siap atau gagal (FR-007 s.d. FR-010). |
| OptimisticUiState | actionId, previousState, pendingVisual, startedAt, status | Aksi tombol utama | Respons visual tampil maksimal 100 ms. `FAILED` memicu rollback dan pesan kesalahan (FR-011 s.d. FR-013). |
| ConflictHandler | localValue, incomingValue, resolution, pendingChoice | Data optimistic dan pembaruan latar belakang | Tidak boleh kehilangan data. `CONFIRM` menampilkan pilihan pengguna (FR-014). |
| MotionTransition | fromScreen, toScreen, kind, durationMs, easing, enabled | Navigasi antar layar | `kind` adalah `FADE`, `SLIDE`, atau `SCALE`. Durasi maksimal 300 ms. Easing `ease-out`. `enabled=false` saat kurangi animasi aktif (FR-017, FR-018). |
| EnterExitMotion | screen, enterKind, exitKind, durationMs, enabled | Siklus hidup layar | Animasi masuk saat layar tampil dan animasi keluar saat layar ditutup. `enabled=false` saat kurangi animasi aktif (FR-015, FR-016, FR-018). |
| CombinedLoadingState | skeletonRegions, optimisticAction | Layar dengan aksi dan pemuatan bersamaan | Skeleton mengisi area data yang memuat. Optimistic UI hanya mengubah area aksi. Keduanya tidak bentrok (FR-019). |

## Aturan Validasi

- Ikon menu berukuran 24 dp dan tidak terpotong pada layar lebar atau tablet (FR-004, FR-020).
- Icon yang tidak tersedia memakai ikon generik placeholder.
- Warna ikon kontras pada mode terang dan gelap (FR-021).
- Skeleton screen tampil dalam 0 detik. Skeleton hilang maksimal 5 detik setelah konten siap (SC-003).
- Jumlah baris tetap per layar (6 baris diagnostik, 2 baris ringkasan izin) dan urutan elemen skeleton sama dengan konten asli (SC-004).
- Respons visual optimistic UI tampil maksimal 100 ms setelah tombol ditekan (SC-005).
- Durasi animasi transisi maksimal 300 ms (SC-006).
- Pengaturan kurangi animasi mematikan semua animasi dan transisi.
- Conflict tanpa pilihan pengguna memakai data terbaru. Conflict dengan pilihan pengguna menunggu keputusan.

## State Transisi

```text
Optimistic: IDLE -> PENDING (<=100 ms) -> CONFIRMED -> IDLE
Optimistic: PENDING -> FAILED -> ROLLED_BACK -> IDLE (pesan kesalahan)
Optimistic: PENDING -> CONFLICT -> LATEST_WINS -> IDLE
Optimistic: CONFLICT -> CONFIRM -> RESOLVED -> IDLE

Skeleton: IDLE -> LOADING (skeleton tampil) -> READY (konten asli)
Skeleton: LOADING -> FAILED (pesan kesalahan, skeleton berhenti)

StatusIcon: ACTIVE | INACTIVE | UNSUPPORTED -> refresh -> status baru

Motion: VISIBLE -> EXITING -> HIDDEN
Motion: kurangi animasi aktif -> langsung VISIBLE / HIDDEN
```

## Perubahan Persisten

Tidak ada. Preferensi, kebijakan, diagnostik, pairing, dan data pengguna yang sudah ada tidak berubah formatnya. Inti Rust dan protokol sinkronisasi tidak berubah.
