# Requirements Quality Checklist: Rantai Fitur 022–026

**Purpose**: Menguji mutu penulisan requirement dari analisis menyeluruh 022–026: konflik, celah cakupan, ambiguitas, dan ketertelusuran.
**Created**: 2026-12-23
**Feature**: Lintas fitur. Sumber per fitur: `specs/022-focus-mode-pengingat/` sampai `specs/026-batas-fitur-lanjutan/`.

**Note**: Checklist ini dibuat oleh `/speckit-checklist` dari konteks fitur dan temuan analisis.
**Review Ownership**: Checklist ini milik peninjau untuk menilai mutu requirement. Tandai item `[x]` hanya bila peninjau menyatakan kriteria mutu terpenuhi.
**Marker Semantics**: `[x]` berarti kriteria telah ditinjau dan terpenuhi. Ini bukan tanda pekerjaan implementasi selesai.

## Konflik dan Batas Perilaku (022)

- [ ] CHK001 Apakah hubungan FR-009 dan FR-012 dinyatakan eksplisit untuk kasus jam dimajukan saat offline? [Conflict, Spec 022 §FR-009/FR-012]
- [ ] CHK002 Apakah rumus waktu tambat saat sesi diterima terlambat dinyatakan memakai waktu berakhir terkecil? [Clarity, Spec 022 §FR-009]
- [ ] CHK003 Apakah pemberitahuan penggantian sesi punya kriteria penerimaan yang terukur? [Measurability, Spec 022 §FR-011]
- [ ] CHK004 Apakah jendela 30 detik untuk pengingat dinyatakan sebagai bagian dari uji perangkat? [Measurability, Spec 022 §SC-002]

## Sumber Kebenaran Teknis (022)

- [ ] CHK005 Apakah lokasi binding Kotlin yang dipakai build dinyatakan di plan atau tasks? [Consistency, Spec 022 §T025]
- [ ] CHK006 Apakah setiap task merujuk path yang benar-benar ada di repo? [Consistency, Spec 022 §Tasks]
- [ ] CHK007 Apakah istilah "aplikasi yang dipilih" dan "kategori bawaan" dinyatakan hubungannya? [Ambiguity, Spec 022 §FR-002 vs Assumptions]

## Identitas dan Status (022–026)

- [ ] CHK008 Apakah "Focus Mode" dan "mode fokus" dinyatakan sebagai satu istilah resmi? [Ambiguity, Spec 022 §Judul vs 023 §FR-007]
- [ ] CHK009 Apakah status spec menyatakan kondisi sebenarnya setelah fitur selesai? [Consistency, semua spec §Status]
- [ ] CHK010 Apakah "PIN" dan "frasa sandi" dinyatakan sebagai sinonim di semua dokumen? [Clarity, Spec 023 §Catatan penyelarasan]

## Cakupan Perilaku (023)

- [ ] CHK011 Apakah FR-007 dinyatakan sebagai daftar tertutup atau rujukan ke sumber kebenaran `lock.rs`? [Ambiguity, Spec 023 §FR-007]
- [ ] CHK012 Apakah setiap item FR-007 punya minimal satu task? [Coverage, Spec 023 §FR-007]
- [ ] CHK013 Apakah perilaku saat berkas PIN rusak punya kriteria yang dapat diuji? [Coverage, Spec 023 §FR-010]
- [ ] CHK014 Apakah "enam karakter" dinyatakan dalam satuan yang jelas? [Clarity, Spec 023 §FR-002]
- [ ] CHK015 Apakah status kunci dan sisa jeda dinyatakan sebagai elemen antarmuka yang terukur? [Completeness, Spec 023 §FR-012]
- [ ] CHK016 Apakah jeda berlipat punya batas atas dan cara uji yang dinyatakan? [Measurability, Spec 023 §FR-004/SC-004]

## Cakupan dan Konsistensi Tautan (024)

- [ ] CHK017 Apakah satu alamat kebijakan ditetapkan untuk tiga permukaan? [Consistency, Spec 024 §SC-001]
- [ ] CHK018 Apakah fallback tanpa browser dinyatakan untuk tiap platform? [Completeness, Spec 024 §FR-008]
- [ ] CHK019 Apakah perilaku tautan Android dinyatakan sebagai dialog lokal atau halaman browser? [Conflict, Spec 024 §US1 vs plan.md]
- [ ] CHK020 Apakah aturan salinan lokal dinyatakan berlaku hanya untuk Android? [Clarity, Spec 024 §Edge Cases]
- [ ] CHK021 Apakah cara membuktikan "pernyataan kebijakan cocok" dinyatakan? [Measurability, Spec 024 §SC-002]

## Cakupan Bahasa (025)

- [ ] CHK022 Apakah arti "satu daftar bahasa dan satu berkas terjemahan" dinyatakan per platform? [Ambiguity, Spec 025 §SC-004]
- [ ] CHK023 Apakah format tanggal dan angka punya contoh yang dapat diuji? [Measurability, Spec 025 §FR-007]
- [ ] CHK024 Apakah judul fitur sesuai cakupan yang dinyatakan, yaitu tanpa bahasa baru? [Consistency, Spec 025 §Judul vs plan.md]
- [ ] CHK025 Apakah kriteria tata letak untuk teks panjang dan RTL dinyatakan? [Coverage, Spec 025 §FR-009]
- [ ] CHK026 Apakah daftar bahasa Android dan dashboard dinyatakan sama atau bedanya dijelaskan? [Consistency, Spec 025 §FR-010]

## Cakupan dan Ambang (026)

- [ ] CHK027 Apakah ambang klasifikasi gambar punya nilai atau rujukan yang jelas? [Ambiguity, Spec 026 §FR-005]
- [ ] CHK028 Apakah larangan menjanjikan fitur ditunda punya kriteria pemeriksaan yang dapat diuji? [Measurability, Spec 026 §FR-010/SC-006]
- [ ] CHK029 Apakah tempat mencatat bukti verifikasi ditentukan? [Traceability, Spec 026 §T003–T005]
- [ ] CHK030 Apakah kasus tepi domain IP literal punya rujukan aturan atau uji? [Coverage, Spec 026 §Edge Cases]
- [ ] CHK031 Apakah pernyataan "tanpa server developer dan pihak ketiga" punya cara verifikasi? [Measurability, Spec 026 §FR-011]

## Pengukuran dan Bukti (semua)

- [ ] CHK032 Apakah setiap SC punya cara verifikasi yang disebut? [Measurability]
- [ ] CHK033 Apakah kriteria "100 persen" dinyatakan cara mengukurnya? [Measurability]
- [ ] CHK034 Apakah uji perangkat yang tertunda ditandai sebagai bukti yang belum ada? [Traceability, Spec 022 §T017/T022]
- [ ] CHK035 Apakah setiap task yang selesai punya bukti yang dapat ditunjuk? [Traceability]
- [ ] CHK036 Apakah ketergantungan antarfitur 022–026 dinyatakan bila ada? [Dependency, Gap]

## Asumsi dan Ketergantungan (semua)

- [ ] CHK037 Apakah asumsi "kemampuan sudah ada dan diuji" punya daftar uji rujukan? [Assumption, Spec 026 §Assumptions]
- [ ] CHK038 Apakah keputusan yang ditunda punya syarat untuk ditinjau kembali? [Gap]
- [ ] CHK039 Apakah alamat kebijakan privasi di repo dinyatakan sebagai alamat resmi sementara? [Assumption, Spec 024]

## Ambiguitas dan Konflik Lintas Fitur

- [ ] CHK040 Apakah "orang tua" dinyatakan sebagai pengguna layar Tentang Android? [Ambiguity, Spec 024 §US1]
- [ ] CHK041 Apakah kata "blocker", "blokir", dan "penangguhan" dinyatakan sebagai tiga konsep atau sinonim? [Ambiguity, 022/023/026]
- [ ] CHK042 Apakah istilah "sesi" dibedakan antara sesi kamera, sesi fokus, dan sesi dashboard? [Ambiguity, 022/023/026]

## Notes

- Tandai `[x]` hanya setelah peninjau memastikan kriteria mutu requirement terpenuhi.
- Biarkan tidak bertanda bila masih perlu klarifikasi, koreksi, atau penilaian peninjau.
- `/speckit-implement` membaca status tanda sebagai gerbang dan tidak boleh mengubahnya.
- `checklists/requirements.md` punya siklus bawaan sendiri dari `/speckit-specify` dan `/speckit-clarify`.
- Item mengacu pada temuan analisis terakhir: 2 HIGH, 15 MEDIUM, 14 LOW.
