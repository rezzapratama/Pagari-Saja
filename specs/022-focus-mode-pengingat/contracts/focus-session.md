# Contract: Sesi Focus

## 1. Tambahan JSON aturan per perangkat

`FamilyRules` menerima field aditif `focus`. Klien lama mengabaikannya karena `#[serde(default)]`.

```json
{
  "blocked_packages": [],
  "time_limits": {},
  "downtime": [],
  "always_allowed": ["com.android.settings"],
  "focus": {
    "started_at_ms": 1766400000000,
    "ends_at_ms": 1766401500000,
    "duration_ms": 1500000,
    "blocked_packages": ["com.instagram.android", "com.google.android.youtube"]
  }
}
```

Aturan:

- `focus` boleh `null` atau tidak ada: tidak ada sesi.
- Sesi tidak sah ditolak seluruh muatan aturan. Aturan lama tidak berubah.
- Sesi baru menggantikan sesi lama. Dashboard mencatat penggantian.
- Field ini tidak mengubah arti field lama.

## 2. Keputusan mesin kebijakan

Urutan `decide_app`:

1. `blocked_packages` orang tua.
2. Batas waktu harian.
3. Sesi focus (dengan pengecualian di bawah).
4. Downtime.
5. `always_allowed` dan bawaan.

Nilai baru:

```text
AppAction::Close
DecisionReason::Focus
```

Pengecualian yang selalu diizinkan selama sesi: `always_allowed`, paket telepon darurat sistem, Pengaturan, dan paket aksesibilitas.

## 3. Perintah dashboard (Tauri)

```text
get_focus_session(token: String) -> FocusStatus?

start_focus_session(token: String, minutes: u32, packages: Vec<String>) -> ()
    minutes  5..=120
    packages kosong -> paket bawaan: aplikasi berkategori `social`, `video`, dan `games` dari katalog aplikasi dashboard
    menulis focus ke aturan perangkat dan menyimpan riwayat

stop_focus_session(token: String) -> ()
    menghapus focus dari aturan perangkat
    menyimpan status "dihentikan"
```

`FocusStatus`:

```text
{
  active: bool,
  started_at_ms: u64,
  ends_at_ms: u64,
  remaining_ms: u64,
  blocked_packages: [string],
  status: "running" | "finished" | "stopped" | "replaced"
}
```

Jaminan:

- `start` dan `stop` memerlukan PIN/passphrase bila perlindungan dashboard aktif (masuk `SENSITIVE_COMMANDS`).
- Tidak ada token perangkat atau isi aturan lain yang berubah.
- Galat durasi tidak sah dikembalikan sebagai pesan galat, bukan panik.

## 4. Tampilan ponsel anak

```text
notifikasi tetap: "Mode fokus aktif. Sisa mm:ss."
notifikasi pengingat: "5 menit lagi mode fokus berakhir."
layar aplikasi diblokir: "Sedang mode fokus. Selesai pukul HH:mm."
```

- Pengingat dikirim tepat satu kali per sesi.
- Teks memakai sumber daya bahasa yang ada.
- Aplikasi yang diblokir tidak menampilkan isi sesi lain.

## 5. Uji yang diharapkan

- Rust: sesi sah dan tidak sah, sisa waktu dengan jam mundur, urutan keputusan, pengecualian.
- Kotlin JVM: penyimpanan sesi, `remaining_ms`, tanda pengingat.
- Dashboard Rust: perintah start/stop/get, validasi durasi, sesi menggantikan sesi lama.
- Node: form dan status.
- Perangkat: blokir nyata, notifikasi lima menit, restart, perubahan jam.
