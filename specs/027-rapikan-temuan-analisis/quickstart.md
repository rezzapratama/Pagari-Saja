# Quickstart: Rapikan Temuan Analisis 022–026

Tidak ada aplikasi yang dijalankan. Verifikasi berupa pemeriksaan dokumen.

## 1. Status spec

```bash
grep -n "Status" specs/02[2-6]*/spec.md
```

Harapan: tidak ada `Draft`.

## 2. Glosarium

```bash
grep -nE "Focus Mode|PIN" docs/GLOSSARY.md
```

Harapan: dua istilah resmi dengan sinonim terlarang.

## 3. Binding

```bash
grep -n "uniffi/opg_core/opg_core.kt" specs/022-focus-mode-pengingat/tasks.md
```

Harapan: T025 merujuk salinan agen.

## 4. Keputusan tunda

```bash
grep -n "Temuan analisis 022" docs/decisions.md
```

Harapan: entri berisi alasan dan pemicu tinjau.

## 5. Analisis ulang

Jalankan `/speckit-analyze` menyeluruh. Harapan: 0 HIGH terbuka.

## 6. Batas

```bash
git diff --stat main...HEAD
```

Harapan: hanya `specs/` dan `docs/`.
