import type { LanguageCode } from "./i18n.ts";

/**
 * Terjemahan dashboard berbasis teks sumber Indonesia.
 *
 * Kunci adalah teks yang tampil, bukan id semantik. Cara ini menutup teks
 * statis di index.html dan potongan teks yang dirender main.ts tanpa mengubah
 * setiap elemen. Teks tanpa terjemahan tetap Indonesia, sesuai FR-018.
 * Nama bahasa ("Indonesia", "English", "Bahasa Melayu") sengaja tidak diterjemahkan.
 */
type Table = Record<string, string>;

const en: Table = {
  "Pagari Saja: Dasbor": "Pagari Saja: Dashboard",
  "Lewati ke konten": "Skip to content",
  "Tampilkan": "Show",
  "Buka kunci": "Unlock",
  "Buat frasa sandi": "Create passphrase",
  "Huruf besar aktif.": "Uppercase is on.",
  "Lupa? Frasa sandi tidak bisa dipulihkan tanpa kode pemulihan. Tanpa keduanya, data anak tidak bisa dibuka.":
    "Forgot it? The passphrase cannot be recovered without a recovery code. Without either, child data cannot be opened.",
  "Pulihkan dengan kode pemulihan": "Recover with a recovery code",
  "Pulihkan": "Recover",
  "SOS dari ponsel anak": "SOS from the child phone",
  "Tutup semua": "Close all",
  "Local-first: data anak diproses di perangkat Anda, bukan di server developer. Kunci E2E tidak pernah meninggalkan perangkat.":
    "Local-first: child data is processed on your device, not on a developer server. E2E keys never leave the device.",
  "Perangkat": "Devices",
  "Waktu layar hari ini": "Screen time today",
  "Permintaan pengecualian": "Exception requests",
  "Kesehatan agen": "Agent health",
  "Koneksi": "Connection",
  "Permintaan": "Requests",
  "Aturan": "Rules",
  "Aktivitas": "Activity",
  "Pengaturan": "Settings",
  "Bantuan": "Help",
  "Status anak": "Child status",
  "Perangkat terpasang dan kesehatan agen.": "Paired devices and agent health.",
  "Permintaan pengecualian yang menunggu persetujuan.": "Exception requests awaiting approval.",
  "Aturan, aktivitas, dan laporan.": "Rules, activity, and reports.",
  "Pusat Bantuan": "Help center",
  "Saring perangkat": "Filter devices",
  "Kebijakan privasi": "Privacy policy",
  "Menunggu pindai dari ponsel anak.": "Waiting for a scan from the child phone.",
  "Panduan langkah memasangkan": "Step-by-step pairing guide",
  "Panduan Device Owner": "Device Owner guide",
  "Langkah 1 dari 4": "Step 1 of 4",
  "Langkah 2 dari 4": "Step 2 of 4",
  "Langkah 3 dari 4": "Step 3 of 4",
  "Langkah 4 dari 4": "Step 4 of 4",
  "Reset pabrik": "Factory reset",
  "USB debugging": "USB debugging",
  "Device Owner": "Device Owner",
  "Pasangkan": "Pair",
  "Pasang agen": "Install agent",
  "Pindai QR": "Scan QR",
  "Setujui": "Approve",
  "Terhubung": "Connected",
  "Pasang aplikasi agen": "Install the agent app",
  "Pasang aplikasi Pagari Saja di ponsel anak. Aplikasi agen berjalan di ponsel anak, bukan di komputer ini.":
    "Install Pagari Saja on the child phone. The agent app runs on the child phone, not on this computer.",
  "Pindai kode QR": "Scan the QR code",
  "Buka aplikasi agen di ponsel anak. Pindai kode QR di atas, atau masukkan alamat dan kode pairing.":
    "Open the agent app on the child phone. Scan the QR code above, or enter the address and pairing code.",
  "Setujui pemasangan": "Approve the pairing",
  "Setujui permintaan pemasangan di ponsel anak. Aplikasi mem-pin sertifikat dasbor ini saat pairing pertama.":
    "Approve the pairing request on the child phone. The app pins this dashboard's certificate on first pairing.",
  "Perangkat terhubung": "Device connected",
  "Perangkat tampil di daftar Perangkat terpasang. Sinkronisasi berjalan sekitar 30 detik. Atur izin di aplikasi agen.":
    "The device appears in the Paired devices list. Sync runs about every 30 seconds. Grant permissions in the agent app.",
  "Kembali": "Back",
  "Lanjut": "Next",
  "Reset pabrik ponsel anak": "Factory-reset the child phone",
  "Device Owner hanya bisa dipasang di ponsel tanpa akun. Lewati penambahan akun Google saat penyiapan awal.":
    "Device Owner can only be set on a phone without accounts. Skip adding a Google account in initial setup.",
  "Aktifkan USB debugging": "Turn on USB debugging",
  "Aktifkan Opsi pengembang dan USB debugging. Hubungkan ponsel ke komputer dengan kabel USB.":
    "Enable Developer options and USB debugging. Connect the phone to the computer with a USB cable.",
  "Jadikan Device Owner": "Make it Device Owner",
  "Pasang agen di ponsel, lalu jalankan perintah adb ini di komputer:":
    "Install the agent on the phone, then run these adb commands on the computer:",
  "Pasangkan dan siap": "Pair and finish",
  "Pasangkan ponsel dengan dasbor, beri izin di aplikasi agen, lalu tambahkan akun Google dan matikan USB debugging.":
    "Pair the phone with the dashboard, grant permissions in the agent app, then add the Google account and turn off USB debugging.",
  "Coba lagi": "Try again",
  "Tutup": "Close",
  "Muat ulang": "Reload",
  "Kunci": "Lock",
  "Semua perangkat": "All devices",
  "Perangkat & koneksi": "Devices & connection",
  "Perangkat terpasang": "Paired devices",
  "Mode Device Owner opsional membuat agen tidak bisa dicopot atau dihentikan paksa di ponsel anak. Mode ini butuh ponsel yang baru di-reset pabrik dan penyiapan lewat adb. Melepas pasangan ponsel akan membebaskannya.":
    "Optional Device Owner mode keeps the agent from being removed or force-stopped on the child phone. It needs a freshly factory-reset phone and adb setup. Unpairing the phone frees it.",
  "Fitur pemantauan": "Monitoring features",
  "Lokasi, log panggilan & SMS, dan peringatan kata kunci tetap mati sampai Anda menyalakannya di sini. Ponsel anak selalu menampilkan pemberitahuan yang mencantumkan fitur yang aktif.":
    "Location, call & SMS log, and keyword alerts stay off until you turn them on here. The child phone always shows a notice listing the active features.",
  "Yang dikumpulkan:": "What is collected:",
  "Yang dilihat anak:": "What the child sees:",
  "Batal": "Cancel",
  "Nyalakan": "Turn on",
  "Lepas pasangan": "Unpair",
  "Alamat dan kode untuk memasangkan ponsel anak. Path jarak jauh hanya perlu bila dasbor dihubungkan lewat Tailscale.":
    "Address and code for pairing the child phone. A remote path is only needed when the dashboard is reached over Tailscale.",
  "Pasangkan perangkat": "Pair device",
  "Alamat:": "Address:",
  "Salin": "Copy",
  "Kode:": "Code:",
  "Kedaluwarsa dalam 10:00": "Expires in 10:00",
  "Kedaluwarsa dalam {x}": "Expires in {x}",
  "Kode QR pairing kedaluwarsa": "Pairing QR code expired",
  "Kode kedaluwarsa. Tekan Kode baru.": "Code expired. Press New code.",
  "Kode baru": "New code",
  "Undang orang tua lain": "Invite another parent",
  "Pilih perangkat anak dan peran. QR memakai tiket di atas, jadi hanya berlaku selama tiket itu berlaku.":
    "Pick the child device and a role. The QR uses the ticket above, so it is valid only as long as that ticket is.",
  "Penonton": "Viewer",
  "Pemilik": "Owner",
  "Tampilkan QR undangan": "Show invite QR",
  "Perangkat orang tua": "Parent device",
  "Terima undangan": "Accept invite",
  "Terima URI": "Accept URI",
  "Terima manual": "Accept manually",
  "Hubungkan ke dashboard pemilik": "Connect to the owner dashboard",
  "Path jarak jauh (opsional)": "Remote path (optional)",
  "Simpan": "Save",
  "Permintaan dari ponsel anak. Menyetujui butuh dasbor ini terbuka.":
    "Requests from the child phone. Approving needs this dashboard open.",
  "Permintaan untuk paket yang diblokir total tidak dapat disetujui.":
    "Requests for fully blocked packages cannot be approved.",
  "Aplikasi ini diblokir total dan tidak dapat dikecualikan.":
    "This app is fully blocked and cannot be excluded.",
  "Aplikasi di daftar ini diblokir total dan tidak dapat diberi pengecualian sementara.":
    "Apps in this list are fully blocked and cannot receive a temporary exception.",
  "Aturan per perangkat": "Per-device rules",
  "Pilih perangkat, lalu sunting payload aturannya. Aturan ini hanya berlaku untuk perangkat itu. Perangkat tanpa aturan khusus mengikuti aturan bawaan di bawah.":
    "Pick a device, then edit its rules payload. These rules apply only to that device. A device without custom rules follows the default rules below.",
  "Muat": "Load",
  "Terapkan": "Apply",
  "Kirim ulang": "Resend",
  "Aturan bawaan berlaku untuk perangkat yang belum punya aturan khusus.":
    "Default rules apply to devices without custom rules.",
  "Tiga sumber aturan: daftar langsung (package/domain spesifik), katalog aplikasi (domain aplikasi), dan daftar filter (domain eksternal). Periksa ketiganya sebelum menambah aturan ganda.":
    "Three rule sources: the direct list (specific packages/domains), the app catalog (app domains), and the filter list (external domains). Check all three before adding duplicate rules.",
  "Peringatan kata kunci": "Keyword alerts",
  "Dapatkan peringatan saat salah satu kata atau frasa ini diketik, tampil di layar, atau ada di SMS di ponsel anak. Dicocokkan di ponsel: hanya kata, aplikasi atau nomor SMS, dan waktu yang datang ke sini, bukan teksnya. Hanya kata utuh; huruf besar-kecil dan aksen diabaikan. SMS butuh izin SMS dari agen.":
    "Get an alert when one of these words or phrases is typed, shown on screen, or present in an SMS on the child phone. Matching happens on the phone: only the word, app or SMS number, and time reach this dashboard, never the text. Whole words only; case and accents are ignored. SMS needs the agent's SMS permission.",
  "Pantau": "Monitor",
  "Peringatan terbaru": "Latest alerts",
  "Panggilan masuk": "Incoming calls",
  "Tolak panggilan dari nomor tertentu, atau biarkan hanya nomor terdaftar yang berdering. Diterapkan di ponsel setelah aplikasi agen diizinkan menyaring panggilan (tombol di aplikasi agen). Panggilan yang ditolak tampil sebagai \"diblokir\" di log panggilan. Panggilan keluar, termasuk darurat, tidak pernah disentuh.":
    "Reject calls from chosen numbers, or let only listed numbers ring. Applied on the phone after the agent app is allowed to screen calls (button in the agent app). Rejected calls show as \"blocked\" in the call log. Outgoing calls, including emergency calls, are never touched.",
  "Blokir": "Block",
  "Mode panggilan masuk": "Incoming call mode",
  "Blokir nomor di daftar": "Block numbers in the list",
  "Hanya izinkan nomor di daftar": "Only allow numbers in the list",
  "Izinkan": "Allow",
  "Belum ada nomor yang diizinkan: semua panggilan masuk ditolak.":
    "No allowed numbers yet: all incoming calls are rejected.",
  "Aplikasi diblokir": "Blocked apps",
  "Situs web diblokir": "Blocked websites",
  "Katalog aplikasi": "App catalog",
  "Blokir satu aplikasi atau kategori utuh. Domainnya ditambahkan ke daftar blokir ponsel saat aturan disinkronkan. Aplikasi kustom hanya tersimpan di dasbor ini sampai Anda mengekspornya.":
    "Block one app or a whole category. Its domains are added to the phone block list when rules sync. Custom apps stay only on this dashboard until you export them.",
  "Simpan aplikasi": "Save app",
  "JSON lanjutan": "Advanced JSON",
  "Ekspor katalog": "Export catalog",
  "Impor katalog": "Import catalog",
  "Daftar filter": "Filter list",
  "Impor daftar domain lokal bergaya hosts atau AdGuard. Hanya aturan domain pemblokiran yang disimpan; baris yang tidak didukung dihitung di pratinjau.":
    "Import a local domain list in hosts or AdGuard style. Only blocking domain rules are kept; unsupported lines are counted in the preview.",
  "Pratinjau": "Preview",
  "Impor": "Import",
  "Jam blokir": "Block hours",
  "Blokir sebagian besar aplikasi selama jam ini. Aplikasi yang selalu diizinkan tetap berjalan. Waktu memakai jam ponsel anak; rentang yang melewati tengah malam berakhir besoknya.":
    "Block most apps during these hours. Always-allowed apps keep running. Uses the child phone clock; a range crossing midnight ends the next day.",
  "sampai": "to",
  "Aktif": "Active",
  "Sen": "Mon",
  "Sel": "Tue",
  "Rab": "Wed",
  "Kam": "Thu",
  "Jum": "Fri",
  "Sab": "Sat",
  "Min": "Sun",
  "Tambah jam blokir": "Add block hours",
  "Mode fokus": "Focus mode",
  "Sesi sementara: aplikasi yang dipilih diblokir sampai waktu habis. Ponsel menampilkan sisa waktu dan satu pengingat lima menit sebelum selesai.":
    "Temporary session: selected apps are blocked until time runs out. The phone shows the remaining time and one reminder five minutes before it ends.",
  "menit": "minutes",
  "Mulai fokus": "Start focus",
  "Selalu izinkan": "Always allow",
  "Batas waktu harian": "Daily time limits",
  "Atur batas": "Set limits",
  "Zona lokasi": "Location zones",
  "Isi dari lokasi terakhir": "Fill from the last location",
  "Tambah zona": "Add zone",
  "Bagian dengan pemilih perangkat berlaku untuk perangkat itu; sisanya menggabungkan semua perangkat.":
    "Sections with a device picker apply to that device; the rest merge all devices.",
  "Peristiwa zona": "Zone events",
  "Riwayat web": "Web history",
  "Hapus semua riwayat web": "Delete all web history",
  "Laporan": "Reports",
  "Pemakaian aplikasi minggu ini": "App usage this week",
  "Pemakaian data hari ini": "Data usage today",
  "Blokir per kategori": "Block by category",
  "Peringatan": "Alerts",
  "Peta lokasi": "Location map",
  "Hapus riwayat": "Delete history",
  "Lokasi terakhir": "Last location",
  "Sampel riwayat": "History sample",
  "Tidak tepercaya": "Untrusted",
  "Zona aman": "Safe zones",
  "Pilih titik di peta untuk melihat detailnya.": "Pick a point on the map to see its details.",
  "Skema posisi relatif, bukan peta jalan.": "Relative position sketch, not a road map.",
  "Log audit": "Audit log",
  "Notifikasi": "Notifications",
  "Aktivitas mingguan": "Weekly activity",
  "Panggilan, SMS, dan kontak": "Calls, SMS, and contacts",
  "Hanya siapa dan kapan. Isi pesan tidak pernah meninggalkan ponsel.":
    "Only who and when. Message content never leaves the phone.",
  "Hanya siapa dan kapan. Isi pesan hanya dikirim saat Anda memintanya lewat Akses isi pesan.":
    "Only who and when. Message content is sent only when you request it through Message content access.",
  "Cadangan": "Backup",
  "Ekspor": "Export",
  "Mode senyap": "Silent mode",
  "Menyembunyikan indikator Pagari Saja. Indikator sistem Android tetap terlihat.":
    "Hides the Pagari Saja indicator. Android system indicators stay visible.",
  "Bukti chat AI": "AI chat evidence",
  "Tangkapan layar hanya disimpan saat kata yang dipantau muncul di aplikasi chat AI, dan hanya dengan persetujuan.":
    "Screenshots are saved only when a monitored word appears in an AI chat app, and only with consent.",
  "Akses isi pesan": "Message content access",
  "Opsional. Satu pesan per permintaan, maksimum 5 menit. Isi pesan tidak disimpan setelah ditutup.":
    "Optional. One message per request, 5 minutes maximum. Message content is not stored after it closes.",
  "Isi pesan": "Message content",
  "Sesi jarak jauh": "Remote session",
  "Opsional. Satu potret kamera per permintaan, maksimum 5 menit. Anak melihat pemberitahuan saat sesi aktif.":
    "Optional. One camera snapshot per request, 5 minutes maximum. The child sees a notice while the session is active.",
  "Kamera depan": "Front camera",
  "Kamera belakang": "Back camera",
  "Mikrofon (3 detik)": "Microphone (3 seconds)",
  "Layar (satu potret)": "Screen (one snapshot)",
  "Mulai sesi": "Start session",
  "Hentikan": "Stop",
  "Retensi data": "Data retention",
  "Peristiwa": "Events",
  "Riwayat situs web": "Website history",
  "Kecocokan kata kunci": "Keyword matches",
  "Riwayat lokasi": "Location history",
  "Metadata notifikasi": "Notification metadata",
  "Pemakaian data": "Data usage",
  "Pangkas sekarang": "Trim now",
  "Zona bahaya": "Danger zone",
  "Menghapus semua data anak tidak bisa dibatalkan.": "Deleting all child data cannot be undone.",
  "Hapus semua data anak": "Delete all child data",
  "Nomor SMS darurat": "Emergency SMS number",
  "Ponsel anak mengirim SMS ke nomor ini saat SOS tidak bisa menjangkau dasbor.":
    "The child phone texts this number when SOS cannot reach the dashboard.",
  "Frasa sandi dasbor": "Dashboard passphrase",
  "Ditanyakan setiap kali dasbor dibuka dan setelah 5 menit tanpa penggunaan.":
    "Asked every time the dashboard opens and after 5 minutes of no use.",
  "Ubah": "Change",
  "Buat kode pemulihan": "Create recovery code",
  "Kode pemulihan dipakai sekali jika frasa sandi lupa. Simpan di tempat aman.":
    "The recovery code works once if the passphrase is forgotten. Keep it somewhere safe.",
  "Bahasa": "Language",
    "Laporkan masalah": "Report a problem",
  "Saran fitur": "Feature request",
  "Data salah": "Wrong data",
  "Lainnya": "Other",
  "Mengganggu": "Annoying",
  "Tidak bisa dipakai": "Cannot be used",
  "Kecil": "Minor",
  "Apa terjadi": "What happened",
  "Apa diharapkan": "What was expected",
  "Langkah reproduksi (opsional)": "Steps to reproduce (optional)",
  "Kirim": "Send",
  "Salin laporan": "Copy report",
  "Unduh laporan": "Download report",
  "Email dikirim dari akun email Anda sendiri. Periksa isi sebelum kirim.":
    "The email is sent from your own email account. Check the content before sending.",
  "Diagnostik": "Diagnostics",
  "Donasi": "Donations",
  "Sukarela. Semua fitur tetap tersedia tanpa donasi.":
    "Optional. All features stay available without a donation.",
  "Tentang": "About",
  "Versi": "Version",
  "Email dukungan": "Support email",
  "({x} pengecualian)": "({x} exceptions)",
  " Ini juga keluar dari mode Device Owner, dan {x}": " This also exits Device Owner mode, and {x}",
  " Jika dalam mode Device Owner, ini juga keluar darinya, dan {x}": " If in Device Owner mode, this also exits it, and {x}",
  "Cabut perangkat orang tua \"{x}\"? Perangkat itu langsung kehilangan akses.":
    "Revoke parent device \"{x}\"? That device loses access immediately.",
  "Diperbarui {x}": "Updated {x}",
  "Gagal membuat undangan: {x}": "Failed to create invite: {x}",
  "Gagal memuat: {x}": "Failed to load: {x}",
  "Gagal mencabut: {x}": "Failed to revoke: {x}",
  "Gagal menerima undangan: {x}": "Failed to accept invite: {x}",
  "Gagal menyimpan: {x}": "Failed to save: {x}",
  "Gagal terhubung: {x}": "Failed to connect: {x}",
  "Hapus aplikasi kustom {x}?": "Delete custom app {x}?",
  "Hapus batas waktu {x}?": "Delete time limit {x}?",
  "Hapus daftar filter {x}?": "Delete filter list {x}?",
  "Hapus kata kunci {x}?": "Delete keyword {x}?",
  "Hapus nomor {x}?": "Delete number {x}?",
  "Hapus riwayat {x}?": "Delete history {x}?",
  "Hapus zona {x}?": "Delete zone {x}?",
  "Hapus {x} dari daftar selalu diizinkan?": "Remove {x} from the always-allowed list?",
  "ID aplikasi tidak dikenal: {x}": "Unknown app ID: {x}",
  "Ketik {x} untuk konfirmasi": "Type {x} to confirm",
  "Lepas pasangan {x}?": "Unpair {x}?",
  "Lokasi terakhir{x}: {x}, {x} ±{x} m": "Last location{x}: {x}, {x} ±{x} m",
  "Masukkan menit bulat per hari, 0 sampai {x} (0 memblokir aplikasi sepanjang hari)":
    "Enter whole minutes per day, 0 to {x} (0 blocks the app all day)",
  "Matikan {x}? Setelah ini, fitur ini tidak lagi mengumpulkan data.":
    "Turn off {x}? After this, the feature stops collecting data.",
  "Memuat {x}": "Loading {x}",
  "Nyalakan {x}?": "Turn on {x}?",
  "Operasi gagal: {x}": "Operation failed: {x}",
  "Perangkat {x} dicabut.": "Device {x} revoked.",
  "Pilih semua {x}": "Select all {x}",
  "Sudah diimpor sebagai {x}. Ganti?": "Already imported as {x}. Replace?",
  "Sudah diimpor sebagai {x}. Impor akan menanyakan penggantian.":
    "Already imported as {x}. Import will ask about replacing.",
  "Terhubung. Sertifikat dashboard dipin: {x}…": "Connected. Dashboard certificate pinned: {x}…",
  "Terlalu banyak frasa sandi salah. Coba lagi dalam {x} detik.":
    "Too many wrong passphrases. Try again in {x} seconds.",
  "Tersimpan: {x} disimpan {x} hari.": "Saved: {x} kept for {x} days.",
  "Tutup SOS dari {x} pada {x}": "Close SOS from {x} at {x}",
  "Ukuran aturan {x} MiB.": "Rules size {x} MiB.",
  "Undangan dari {x}:{x} diterima. Tekan Hubungkan.": "Invite from {x}:{x} accepted. Press Connect.",
  "Versi terakhir perangkat: {x}. Payload yang disunting: {x}. Muat ulang, atau kirim ulang dengan versi terbaru.":
    "Latest device version: {x}. Edited payload: {x}. Reload, or resend with the latest version.",
  "Zona aman {x} ({x} m)": "Safe zone {x} ({x} m)",
  "Zona aman: {x}": "Safe zone: {x}",
  "diimpor: {x}": "imported: {x}",
  "diperbarui {x} detik lalu": "updated {x} seconds ago",
  "menerima SMS dengan {x} dari {x}": "received SMS with {x} from {x}",
  "mengirim SMS dengan {x} ke {x}": "sent SMS with {x} to {x}",
  "{x} (diizinkan sampai {x})": "{x} (allowed until {x})",
  "{x} ({x}) diimpor.": "{x} ({x}) imported.",
  "{x} aplikasi diimpor.": "{x} apps imported.",
  "{x} catatan dihapus.": "{x} records deleted.",
  "{x} catatan lama dipangkas.": "{x} old records trimmed.",
  "{x} dtk": "{x} s",
  "{x} jam": "{x} h",
  "{x} masalah": "{x} problems",
  "{x} mnt dipakai hari ini": "{x} min used today",
  "{x} mnt": "{x} min",
  "{x} sampel tersimpan": "{x} samples saved",
  "{x} terpasang": "{x} paired",
  "{x} · {x} domain unik · {x} byte": "{x} · {x} unique domains · {x} bytes",
  "{x}: {x} mnt/hari": "{x}: {x} min/day",
  "{x}: {x}, {x}, radius {x} m": "{x}: {x}, {x}, radius {x} m",
  "{x}, dan log panggilan, peringatan, lokasi, serta riwayat pemakaiannya dihapus dari komputer ini.{x}":
    "{x}, and its call log, alerts, location, and usage history are deleted from this computer.{x}",
  "{x}: {x} seluler, {x} Wi-Fi": "{x}: {x} mobile, {x} Wi-Fi",
  "dijeda: {x}": "paused: {x}",
  "SOS aktif ({x})": "SOS active ({x})",
  "offline, sinkronisasi terakhir {x} lalu": "offline, last sync {x} ago",
  "{x} SOS dari ponsel anak menunggu. Buka kunci untuk menindaklanjuti.":
    "{x} SOS from the child phone pending. Unlock to follow up.",
  "tersimpan (kosongkan untuk mempertahankan)": "kept (leave empty to keep)",
  "Kode QR berisi alamat, kode, dan tujuan pairing": "QR contains the address, code, and pairing purpose",
  "Konfirmasi frasa sandi": "Confirm passphrase",
  "Masukkan frasa sandi dasbor.": "Enter the dashboard passphrase.",
  "Buat frasa sandi untuk dasbor ini. Frasa ini ditanyakan setiap kali dasbor dibuka.":
    "Create a passphrase for this dashboard. It is asked every time the dashboard opens.",
  "Lokasi": "Location",
  "aktif": "on",
  "mati": "off",
  "Kedua frasa sandi berbeda.": "The two passphrases differ.",
  "Membuka kunci": "Unlocking",
  "Membuat frasa sandi": "Creating passphrase",
  "izin lokasi ditolak": "location permission denied",
  "lokasi mati": "location off",
  "Belum ada.": "None yet.",
  "Belum ada sampel lokasi": "No location samples yet",
  "Belum ada perangkat anak terpasang.": "No child device paired yet.",
  "Belum ada perangkat terpasang.": "No device paired yet.",
  "Belum ada perangkat": "No device yet",
  "Jenis": "Kind",
  "Dampak": "Impact",
  "Kategori": "Category",
  "Kunci auth": "Auth key",
  "Aturan dimuat.": "Rules loaded.",
  "JSON tidak valid atau tanpa policy_version.": "Invalid JSON or no policy_version.",
  "Tersimpan untuk perangkat ini.": "Saved for this device.",
  "Lepas pasangan (gagal, coba lagi)": "Unpair (failed, try again)",
  "Aktif, persetujuan tercatat.": "On, consent recorded.",
  "Mati.": "Off.",
  "Mati. Isi pesan tidak dapat diminta.": "Off. Message content cannot be requested.",
  "Meminta isi pesan": "Requesting message content",
  "Mati. Tidak ada sesi kamera.": "Off. No camera session.",
  "Pilih perangkat dulu.": "Pick a device first.",
  "Menunggu potret dari perangkat...": "Waiting for a snapshot from the device...",
  "Memulai sesi": "Starting session",
  "Menghentikan sesi": "Stopping session",
  "Mikrofon": "Microphone",
  "Layar": "Screen",
  "Perangkat menolak atau gagal menangkap.": "The device refused or failed to capture.",
  "Media diterima. Sesi selesai.": "Media received. Session finished.",
  "Media gagal.": "Media failed.",
  "Tidak ada permintaan tertunda.": "No pending requests.",
  "Hapus": "Delete",
  "Menyimpan pilihan aplikasi": "Saving app choices",
  "Menghapus aplikasi kustom": "Deleting custom app",
  "Pilih semua": "Select all",
  "Mengubah daftar filter": "Changing filter list",
  "Menghapus daftar filter": "Deleting filter list",
  "Semua panggilan masuk akan ditolak.": "All incoming calls will be rejected.",
  "Hanya nomor di daftar izinkan yang boleh menelepon.": "Only numbers on the allow list may call.",
  "Nomor di daftar blokir ditolak; nomor lain boleh menelepon.":
    "Numbers on the block list are rejected; others may call.",
  "Hapus jadwal jam blokir ini?": "Delete this block-hours schedule?",
  "Tanpa hari": "No days",
  "Belum ada peringatan kata kunci": "No keyword alerts yet",
  "Belum ada peristiwa zona": "No zone events yet",
  "Tutup semua peringatan SOS? Peringatan tidak muncul lagi.":
    "Close all SOS alerts? They will not appear again.",
  "Tidak ada": "None",
  "lokasi": "location",
  "Belum ada": "None yet",
  "tidak tersedia": "unavailable",
  "Mengimpor data": "Importing data",
  "Mengekspor data": "Exporting data",
  "nomor tak dikenal": "unknown number",
  "dari": "from",
  "(nomor diblokir)": "(blocked number)",
  "Panggilan": "Calls",
  "Kontak": "Contacts",
  "tidak dapat diblokir": "cannot be blocked",
  "Hapus semua data anak tersimpan? Ekspor cadangan dulu. Tindakan ini tidak bisa dibatalkan.":
    "Delete all stored child data? Export a backup first. This cannot be undone.",
  "HAPUS": "DELETE",
  "Menyimpan aplikasi kustom": "Saving custom app",
  "Mengimpor daftar filter": "Importing filter list",
  "Masukkan nomor telepon: hanya angka, spasi, +, (, ), dan -":
    "Enter a phone number: digits, spaces, +, (, ), and - only",
  "Pilih waktu mulai dan selesai.": "Pick a start and end time.",
  "Waktu mulai dan selesai harus berbeda.": "Start and end time must differ.",
  "Pilih minimal satu hari.": "Pick at least one day.",
  "Masukkan nama package aplikasi, mis. com.instagram.android":
    "Enter the app package name, e.g. com.instagram.android",
  "Navigasi dasbor": "Dashboard navigation",
  "Bagian dasbor": "Dashboard sections",
  "Saring tampilan per perangkat": "Filter view by device",
  "Preferensi": "Preferences",
  "Buka preferensi": "Open preferences",
  "Preferensi dan tentang": "Preferences and about",
  "Tutup dialog": "Close dialog",
  "Bahasa antarmuka": "Interface language",
  "Langkah Device Owner": "Device Owner steps",
  "Langkah pemasangan": "Pairing steps",
  "Langkah 1: Reset pabrik ponsel anak": "Step 1: Factory-reset the child phone",
  "Langkah 2: Aktifkan USB debugging": "Step 2: Turn on USB debugging",
  "Langkah 3: Jadikan Device Owner": "Step 3: Make it Device Owner",
  "Langkah 4: Pasangkan dan siap": "Step 4: Pair and finish",
  "Langkah 1: Pasang aplikasi agen": "Step 1: Install the agent app",
  "Langkah 2: Pindai kode QR": "Step 2: Scan the QR code",
  "Langkah 3: Setujui pemasangan": "Step 3: Approve the pairing",
  "Langkah 4: Perangkat terhubung": "Step 4: Device connected",
  "Kode QR undangan perangkat orang tua": "Parent device invite QR code",
  "PIN atau frasa sandi": "PIN or passphrase",
  "Ulangi frasa sandi": "Repeat passphrase",
  "Ulangi frasa sandi baru": "Repeat new passphrase",
  "Kode pemulihan": "Recovery code",
  "Frasa sandi baru": "New passphrase",
  "Frasa sandi": "Passphrase",
  "frasa sandi baru": "new passphrase",
  "kode pemulihan": "recovery code",
  "ulangi frasa sandi": "repeat passphrase",
  "ulangi frasa sandi baru": "repeat new passphrase",
  "Perangkat anak": "Child device",
  "Peran perangkat orang tua": "Parent device role",
  "URI undangan": "Invite URI",
  "Tempel URI undangan": "Paste invite URI",
  "Host dashboard": "Dashboard host",
  "Kode pairing": "Pairing code",
  "kode 6 digit": "6-digit code",
  "Host jarak jauh": "Remote host",
  "Kunci auth jarak jauh": "Remote auth key",
  "alamat dasbor (LAN atau Tailscale)": "dashboard address (LAN or Tailscale)",
  "kunci auth": "auth key",
  "Aplikasi yang diblokir saat mode fokus": "Apps blocked during focus mode",
  "Batas menit harian": "Daily minute limit",
  "Bujur zona": "Zone longitude",
  "Cari aplikasi": "Search apps",
  "Cari aplikasi di katalog": "Search apps in catalog",
  "Domain aplikasi kustom": "Custom app domains",
  "Domain yang diblokir": "Blocked domains",
  "Durasi mode fokus (menit)": "Focus mode duration (minutes)",
  "Frasa sandi cadangan": "Backup passphrase",
  "Frasa sandi saat ini": "Current passphrase",
  "Hari retensi": "Retention days",
  "ID aplikasi kustom": "Custom app ID",
  "JSON katalog": "Catalog JSON",
  "JSON katalog untuk ekspor atau impor": "Catalog JSON for export or import",
  "Jenis catatan": "Record type",
  "Jenis sesi": "Session type",
  "Kata kunci atau frasa yang dipantau": "Monitored keyword or phrase",
  "Kategori (mis. adult)": "Category (e.g. adult)",
  "Kategori aplikasi": "App category",
  "Kategori daftar filter": "Filter list category",
  "Lintang zona": "Zone latitude",
  "Nama": "Name",
  "Nama aplikasi kustom": "Custom app name",
  "Nama daftar filter": "Filter list name",
  "Nama zona": "Zone name",
  "Nomor telepon yang diblokir": "Blocked phone numbers",
  "Nomor telepon yang diizinkan": "Allowed phone numbers",
  "Package aplikasi untuk batas waktu": "App packages for time limits",
  "Package aplikasi yang diblokir": "Blocked app packages",
  "Package aplikasi yang selalu diizinkan": "Always-allowed app packages",
  "Path file daftar filter": "Filter list file path",
  "Payload aturan JSON perangkat": "Device rules JSON payload",
  "Perangkat untuk laporan": "Device for reports",
  "Perangkat untuk mode fokus": "Device for focus mode",
  "Perangkat untuk sesi": "Device for session",
  "Peta lokasi terakhir anak dan zona aman": "Map of child's last location and safe zones",
  "Radius zona dalam meter": "Zone radius in meters",
  "Saring log audit": "Filter audit log",
  "Waktu mulai jam blokir": "Block hours start time",
  "Waktu selesai jam blokir": "Block hours end time",
  "frasa sandi cadangan": "backup passphrase",
  "frasa sandi saat ini": "current passphrase",
  "id (mis. aplikasi-saya)": "id (e.g. my-app)",
  "menit/hari": "minutes/day",
  "mis. +62 812 3456 7890": "e.g. +62 812 3456 7890",
  "mis. -6.2000": "e.g. -6.2000",
  "mis. 106.8167": "e.g. 106.8167",
  "mis. com.android.dialer": "e.g. com.android.dialer",
  "mis. com.example.app": "e.g. com.example.app",
  "mis. com.instagram.android": "e.g. com.instagram.android",
  "mis. com.instagram.android, com.google.android.youtube":
    "e.g. com.instagram.android, com.google.android.youtube",
  "mis. example.com": "e.g. example.com",
  "mis. judi online": "e.g. online gambling",
  "nama (mis. Sekolah)": "name (e.g. School)",
  "/path/ke/daftar.txt": "/path/to/list.txt",
};

const ms: Table = {
  "Pagari Saja: Dasbor": "Pagari Saja: Papan Pemuka",
  "Lewati ke konten": "Langkau ke kandungan",
  "Tampilkan": "Tunjuk",
  "Buka kunci": "Buka kunci",
  "Buat frasa sandi": "Cipta frasa laluan",
  "Huruf besar aktif.": "Huruf besar aktif.",
  "Lupa? Frasa sandi tidak bisa dipulihkan tanpa kode pemulihan. Tanpa keduanya, data anak tidak bisa dibuka.":
    "Lupa? Frasa laluan tidak boleh dipulihkan tanpa kod pemulihan. Tanpa kedua-duanya, data anak tidak boleh dibuka.",
  "Pulihkan dengan kode pemulihan": "Pulihkan dengan kod pemulihan",
  "Pulihkan": "Pulihkan",
  "SOS dari ponsel anak": "SOS dari telefon anak",
  "Tutup semua": "Tutup semua",
  "Local-first: data anak diproses di perangkat Anda, bukan di server developer. Kunci E2E tidak pernah meninggalkan perangkat.":
    "Local-first: data anak diproses pada peranti anda, bukan pada pelayan pembangun. Kunci E2E tidak pernah meninggalkan peranti.",
  "Perangkat": "Peranti",
  "Waktu layar hari ini": "Masa skrin hari ini",
  "Permintaan pengecualian": "Permintaan pengecualian",
  "Kesehatan agen": "Kesihatan agen",
  "Koneksi": "Sambungan",
  "Permintaan": "Permintaan",
  "Aturan": "Peraturan",
  "Aktivitas": "Aktiviti",
  "Pengaturan": "Tetapan",
  "Bantuan": "Bantuan",
  "Status anak": "Status anak",
  "Perangkat terpasang dan kesehatan agen.": "Peranti dipasang dan kesihatan ejen.",
  "Permintaan pengecualian yang menunggu persetujuan.": "Permintaan pengecualian yang menunggu kelulusan.",
  "Aturan, aktivitas, dan laporan.": "Peraturan, aktiviti, dan laporan.",
  "Pusat Bantuan": "Pusat Bantuan",
  "Saring perangkat": "Tapis peranti",
  "Kebijakan privasi": "Dasar privasi",
  "Menunggu pindai dari ponsel anak.": "Menunggu imbasan dari telefon anak.",
  "Panduan langkah memasangkan": "Panduan langkah memasangkan",
  "Panduan Device Owner": "Panduan Device Owner",
  "Langkah 1 dari 4": "Langkah 1 daripada 4",
  "Langkah 2 dari 4": "Langkah 2 daripada 4",
  "Langkah 3 dari 4": "Langkah 3 daripada 4",
  "Langkah 4 dari 4": "Langkah 4 daripada 4",
  "Reset pabrik": "Set semula kilang",
  "USB debugging": "USB debugging",
  "Device Owner": "Device Owner",
  "Pasangkan": "Pasangkan",
  "Pasang agen": "Pasang ejen",
  "Pindai QR": "Imbas QR",
  "Setujui": "Luluskan",
  "Terhubung": "Disambungkan",
  "Pasang aplikasi agen": "Pasang aplikasi ejen",
  "Pasang aplikasi Pagari Saja di ponsel anak. Aplikasi agen berjalan di ponsel anak, bukan di komputer ini.":
    "Pasang aplikasi Pagari Saja pada telefon anak. Aplikasi ejen berjalan pada telefon anak, bukan pada komputer ini.",
  "Pindai kode QR": "Imbas kod QR",
  "Buka aplikasi agen di ponsel anak. Pindai kode QR di atas, atau masukkan alamat dan kode pairing.":
    "Buka aplikasi ejen pada telefon anak. Imbas kod QR di atas, atau masukkan alamat dan kod pasangan.",
  "Setujui pemasangan": "Luluskan pemasangan",
  "Setujui permintaan pemasangan di ponsel anak. Aplikasi mem-pin sertifikat dasbor ini saat pairing pertama.":
    "Luluskan permintaan pemasangan pada telefon anak. Aplikasi menyematkan sijil papan pemuka ini semasa pasangan pertama.",
  "Perangkat terhubung": "Peranti disambungkan",
  "Perangkat tampil di daftar Perangkat terpasang. Sinkronisasi berjalan sekitar 30 detik. Atur izin di aplikasi agen.":
    "Peranti muncul dalam senarai Peranti dipasangkan. Penyegerakan berjalan kira-kira setiap 30 saat. Tetapkan kebenaran dalam aplikasi ejen.",
  "Kembali": "Kembali",
  "Lanjut": "Seterusnya",
  "Reset pabrik ponsel anak": "Set semula kilang telefon anak",
  "Device Owner hanya bisa dipasang di ponsel tanpa akun. Lewati penambahan akun Google saat penyiapan awal.":
    "Device Owner hanya boleh dipasang pada telefon tanpa akaun. Langkau penambahan akaun Google semasa persediaan awal.",
  "Aktifkan USB debugging": "Aktifkan USB debugging",
  "Aktifkan Opsi pengembang dan USB debugging. Hubungkan ponsel ke komputer dengan kabel USB.":
    "Aktifkan Pilihan pembangun dan USB debugging. Sambungkan telefon ke komputer dengan kabel USB.",
  "Jadikan Device Owner": "Jadikan Device Owner",
  "Pasang agen di ponsel, lalu jalankan perintah adb ini di komputer:":
    "Pasang ejen pada telefon, kemudian jalankan perintah adb ini pada komputer:",
  "Pasangkan dan siap": "Pasangkan dan siap",
  "Pasangkan ponsel dengan dasbor, beri izin di aplikasi agen, lalu tambahkan akun Google dan matikan USB debugging.":
    "Pasangkan telefon dengan papan pemuka, beri kebenaran dalam aplikasi ejen, kemudian tambah akaun Google dan matikan USB debugging.",
  "Coba lagi": "Cuba lagi",
  "Tutup": "Tutup",
  "Muat ulang": "Muat semula",
  "Kunci": "Kunci",
  "Semua perangkat": "Semua peranti",
  "Perangkat & koneksi": "Peranti & sambungan",
  "Perangkat terpasang": "Peranti dipasangkan",
  "Mode Device Owner opsional membuat agen tidak bisa dicopot atau dihentikan paksa di ponsel anak. Mode ini butuh ponsel yang baru di-reset pabrik dan penyiapan lewat adb. Melepas pasangan ponsel akan membebaskannya.":
    "Mod Device Owner pilihan menjadikan agen tidak boleh ditanggalkan atau dihentikan paksa pada telefon anak. Mod ini memerlukan telefon yang baru direset kilang dan persediaan melalui adb. Melepaskan pasangan telefon akan membebaskannya.",
  "Fitur pemantauan": "Ciri pemantauan",
  "Lokasi, log panggilan & SMS, dan peringatan kata kunci tetap mati sampai Anda menyalakannya di sini. Ponsel anak selalu menampilkan pemberitahuan yang mencantumkan fitur yang aktif.":
    "Lokasi, log panggilan & SMS, dan amaran kata kunci kekal mati sehingga anda menghidupkannya di sini. Telefon anak sentiasa memaparkan pemberitahuan yang menyenaraikan ciri yang aktif.",
  "Yang dikumpulkan:": "Apa yang dikumpul:",
  "Yang dilihat anak:": "Apa yang dilihat anak:",
  "Batal": "Batal",
  "Nyalakan": "Hidupkan",
  "Lepas pasangan": "Lepas pasangan",
  "Alamat dan kode untuk memasangkan ponsel anak. Path jarak jauh hanya perlu bila dasbor dihubungkan lewat Tailscale.":
    "Alamat dan kod untuk memasangkan telefon anak. Laluan jauh hanya perlu apabila papan pemuka dihubungkan melalui Tailscale.",
  "Pasangkan perangkat": "Pasangkan peranti",
  "Alamat:": "Alamat:",
  "Salin": "Salin",
  "Kode:": "Kod:",
  "Kedaluwarsa dalam 10:00": "Tamat dalam 10:00",
  "Kedaluwarsa dalam {x}": "Tamat dalam {x}",
  "Kode QR pairing kedaluwarsa": "Kod QR pasangan tamat tempoh",
  "Kode kedaluwarsa. Tekan Kode baru.": "Kod tamat tempoh. Tekan Kod baharu.",
  "Kode baru": "Kod baharu",
  "Undang orang tua lain": "Jemput ibu bapa lain",
  "Pilih perangkat anak dan peran. QR memakai tiket di atas, jadi hanya berlaku selama tiket itu berlaku.":
    "Pilih peranti anak dan peranan. QR menggunakan tiket di atas, jadi ia sah selagi tiket itu sah.",
  "Penonton": "Penonton",
  "Pemilik": "Pemilik",
  "Tampilkan QR undangan": "Tunjuk QR jemputan",
  "Perangkat orang tua": "Peranti ibu bapa",
  "Terima undangan": "Terima jemputan",
  "Terima URI": "Terima URI",
  "Terima manual": "Terima secara manual",
  "Hubungkan ke dashboard pemilik": "Sambung ke papan pemuka pemilik",
  "Path jarak jauh (opsional)": "Laluan jauh (pilihan)",
  "Simpan": "Simpan",
  "Permintaan dari ponsel anak. Menyetujui butuh dasbor ini terbuka.":
    "Permintaan dari telefon anak. Kelulusan memerlukan papan pemuka ini terbuka.",
  "Permintaan untuk paket yang diblokir total tidak dapat disetujui.":
    "Permintaan untuk pakej yang disekat sepenuhnya tidak boleh diluluskan.",
  "Aplikasi ini diblokir total dan tidak dapat dikecualikan.":
    "App ini disekat sepenuhnya dan tidak boleh dikecualikan.",
  "Aplikasi di daftar ini diblokir total dan tidak dapat diberi pengecualian sementara.":
    "App dalam senarai ini disekat sepenuhnya dan tidak boleh diberi pengecualian sementara.",
  "Aturan per perangkat": "Peraturan setiap peranti",
  "Pilih perangkat, lalu sunting payload aturannya. Aturan ini hanya berlaku untuk perangkat itu. Perangkat tanpa aturan khusus mengikuti aturan bawaan di bawah.":
    "Pilih peranti, kemudian sunting muatan peraturannya. Peraturan ini hanya terpakai pada peranti itu. Peranti tanpa peraturan khas mengikut peraturan lalai di bawah.",
  "Muat": "Muat",
  "Terapkan": "Terapkan",
  "Kirim ulang": "Hantar semula",
  "Aturan bawaan berlaku untuk perangkat yang belum punya aturan khusus.":
    "Peraturan lalai terpakai pada peranti yang belum mempunyai peraturan khas.",
  "Tiga sumber aturan: daftar langsung (package/domain spesifik), katalog aplikasi (domain aplikasi), dan daftar filter (domain eksternal). Periksa ketiganya sebelum menambah aturan ganda.":
    "Tiga sumber peraturan: senarai langsung (pakej/domain khusus), katalog app (domain app), dan senarai penapis (domain luaran). Periksa ketiga-tiganya sebelum menambah peraturan berganda.",
  "Peringatan kata kunci": "Amaran kata kunci",
  "Dapatkan peringatan saat salah satu kata atau frasa ini diketik, tampil di layar, atau ada di SMS di ponsel anak. Dicocokkan di ponsel: hanya kata, aplikasi atau nomor SMS, dan waktu yang datang ke sini, bukan teksnya. Hanya kata utuh; huruf besar-kecil dan aksen diabaikan. SMS butuh izin SMS dari agen.":
    "Dapatkan amaran apabila salah satu perkataan atau frasa ini ditaip, dipaparkan pada skrin, atau ada dalam SMS pada telefon anak. Padanan dibuat pada telefon: hanya perkataan, app atau nombor SMS, dan masa yang sampai ke sini, bukan teksnya. Hanya perkataan penuh; huruf besar-kecil dan aksen diabaikan. SMS memerlukan kebenaran SMS daripada agen.",
  "Pantau": "Pantau",
  "Peringatan terbaru": "Amaran terkini",
  "Panggilan masuk": "Panggilan masuk",
  "Tolak panggilan dari nomor tertentu, atau biarkan hanya nomor terdaftar yang berdering. Diterapkan di ponsel setelah aplikasi agen diizinkan menyaring panggilan (tombol di aplikasi agen). Panggilan yang ditolak tampil sebagai \"diblokir\" di log panggilan. Panggilan keluar, termasuk darurat, tidak pernah disentuh.":
    "Tolak panggilan daripada nombor tertentu, atau biarkan hanya nombor tersenarai yang berdering. Diterapkan pada telefon selepas app agen dibenarkan menyaring panggilan (butang dalam app agen). Panggilan yang ditolak dipaparkan sebagai \"disekat\" dalam log panggilan. Panggilan keluar, termasuk kecemasan, tidak pernah disentuh.",
  "Blokir": "Sekat",
  "Mode panggilan masuk": "Mod panggilan masuk",
  "Blokir nomor di daftar": "Sekat nombor dalam senarai",
  "Hanya izinkan nomor di daftar": "Hanya benarkan nombor dalam senarai",
  "Izinkan": "Benarkan",
  "Belum ada nomor yang diizinkan: semua panggilan masuk ditolak.":
    "Belum ada nombor dibenarkan: semua panggilan masuk ditolak.",
  "Aplikasi diblokir": "App disekat",
  "Situs web diblokir": "Laman web disekat",
  "Katalog aplikasi": "Katalog app",
  "Blokir satu aplikasi atau kategori utuh. Domainnya ditambahkan ke daftar blokir ponsel saat aturan disinkronkan. Aplikasi kustom hanya tersimpan di dasbor ini sampai Anda mengekspornya.":
    "Sekat satu app atau kategori penuh. Domainnya ditambah ke senarai sekatan telefon apabila peraturan disegerakkan. App tersuai hanya tersimpan pada papan pemuka ini sehingga anda mengeksportnya.",
  "Simpan aplikasi": "Simpan app",
  "JSON lanjutan": "JSON lanjutan",
  "Ekspor katalog": "Eksport katalog",
  "Impor katalog": "Import katalog",
  "Daftar filter": "Senarai penapis",
  "Impor daftar domain lokal bergaya hosts atau AdGuard. Hanya aturan domain pemblokiran yang disimpan; baris yang tidak didukung dihitung di pratinjau.":
    "Import senarai domain setempat gaya hosts atau AdGuard. Hanya peraturan domain sekatan disimpan; baris tidak disokong dikira dalam pratonton.",
  "Pratinjau": "Pratonton",
  "Impor": "Import",
  "Jam blokir": "Jam sekatan",
  "Blokir sebagian besar aplikasi selama jam ini. Aplikasi yang selalu diizinkan tetap berjalan. Waktu memakai jam ponsel anak; rentang yang melewati tengah malam berakhir besoknya.":
    "Sekat kebanyakan app sepanjang jam ini. App yang sentiasa dibenarkan terus berjalan. Masa menggunakan jam telefon anak; julat yang melepasi tengah malam tamat keesokan harinya.",
  "sampai": "hingga",
  "Aktif": "Aktif",
  "Sen": "Isn",
  "Sel": "Sel",
  "Rab": "Rab",
  "Kam": "Kha",
  "Jum": "Jum",
  "Sab": "Sab",
  "Min": "Ahd",
  "Tambah jam blokir": "Tambah jam sekatan",
  "Mode fokus": "Mod fokus",
  "Sesi sementara: aplikasi yang dipilih diblokir sampai waktu habis. Ponsel menampilkan sisa waktu dan satu pengingat lima menit sebelum selesai.":
    "Sesi sementara: app yang dipilih disekat sehingga masa tamat. Telefon memaparkan baki masa dan satu peringatan lima minit sebelum tamat.",
  "menit": "minit",
  "Mulai fokus": "Mula fokus",
  "Selalu izinkan": "Sentiasa benarkan",
  "Batas waktu harian": "Had masa harian",
  "Atur batas": "Tetapkan had",
  "Zona lokasi": "Zon lokasi",
  "Isi dari lokasi terakhir": "Isi dari lokasi terakhir",
  "Tambah zona": "Tambah zon",
  "Bagian dengan pemilih perangkat berlaku untuk perangkat itu; sisanya menggabungkan semua perangkat.":
    "Bahagian dengan pemilih peranti terpakai pada peranti itu; selebihnya menggabungkan semua peranti.",
  "Peristiwa zona": "Peristiwa zon",
  "Riwayat web": "Sejarah web",
  "Hapus semua riwayat web": "Hapus semua sejarah web",
  "Laporan": "Laporan",
  "Pemakaian aplikasi minggu ini": "Penggunaan app minggu ini",
  "Pemakaian data hari ini": "Penggunaan data hari ini",
  "Blokir per kategori": "Sekat mengikut kategori",
  "Peringatan": "Amaran",
  "Peta lokasi": "Peta lokasi",
  "Hapus riwayat": "Hapus sejarah",
  "Lokasi terakhir": "Lokasi terakhir",
  "Sampel riwayat": "Sampel sejarah",
  "Tidak tepercaya": "Tidak dipercayai",
  "Zona aman": "Zon selamat",
  "Pilih titik di peta untuk melihat detailnya.": "Pilih titik pada peta untuk melihat butirannya.",
  "Skema posisi relatif, bukan peta jalan.": "Skema kedudukan relatif, bukan peta jalan.",
  "Log audit": "Log audit",
  "Notifikasi": "Pemberitahuan",
  "Aktivitas mingguan": "Aktiviti mingguan",
  "Panggilan, SMS, dan kontak": "Panggilan, SMS, dan kenalan",
  "Hanya siapa dan kapan. Isi pesan tidak pernah meninggalkan ponsel.":
    "Hanya siapa dan bila. Kandungan mesej tidak pernah meninggalkan telefon.",
  "Hanya siapa dan kapan. Isi pesan hanya dikirim saat Anda memintanya lewat Akses isi pesan.":
    "Hanya siapa dan bila. Kandungan mesej dihantar hanya apabila anda memintanya melalui Akses kandungan mesej.",
  "Cadangan": "Sandaran",
  "Ekspor": "Eksport",
  "Mode senyap": "Mod senyap",
  "Menyembunyikan indikator Pagari Saja. Indikator sistem Android tetap terlihat.":
    "Menyembunyikan penunjuk Pagari Saja. Penunjuk sistem Android kekal kelihatan.",
  "Bukti chat AI": "Bukti chat AI",
  "Tangkapan layar hanya disimpan saat kata yang dipantau muncul di aplikasi chat AI, dan hanya dengan persetujuan.":
    "Tangkapan skrin hanya disimpan apabila perkataan dipantau muncul dalam app chat AI, dan hanya dengan persetujuan.",
  "Akses isi pesan": "Akses kandungan mesej",
  "Opsional. Satu pesan per permintaan, maksimum 5 menit. Isi pesan tidak disimpan setelah ditutup.":
    "Pilihan. Satu mesej setiap permintaan, maksimum 5 minit. Kandungan mesej tidak disimpan selepas ditutup.",
  "Isi pesan": "Kandungan mesej",
  "Sesi jarak jauh": "Sesi jauh",
  "Opsional. Satu potret kamera per permintaan, maksimum 5 menit. Anak melihat pemberitahuan saat sesi aktif.":
    "Pilihan. Satu tangkapan kamera setiap permintaan, maksimum 5 minit. Anak melihat pemberitahuan semasa sesi aktif.",
  "Kamera depan": "Kamera hadapan",
  "Kamera belakang": "Kamera belakang",
  "Mikrofon (3 detik)": "Mikrofon (3 saat)",
  "Layar (satu potret)": "Skrin (satu tangkapan)",
  "Mulai sesi": "Mula sesi",
  "Hentikan": "Hentikan",
  "Retensi data": "Pengekalan data",
  "Peristiwa": "Peristiwa",
  "Riwayat situs web": "Sejarah laman web",
  "Kecocokan kata kunci": "Padanan kata kunci",
  "Riwayat lokasi": "Sejarah lokasi",
  "Metadata notifikasi": "Metadata pemberitahuan",
  "Pemakaian data": "Penggunaan data",
  "Pangkas sekarang": "Pangkas sekarang",
  "Zona bahaya": "Zon bahaya",
  "Menghapus semua data anak tidak bisa dibatalkan.": "Menghapus semua data anak tidak boleh dibatalkan.",
  "Hapus semua data anak": "Hapus semua data anak",
  "Nomor SMS darurat": "Nombor SMS kecemasan",
  "Ponsel anak mengirim SMS ke nomor ini saat SOS tidak bisa menjangkau dasbor.":
    "Telefon anak menghantar SMS ke nombor ini apabila SOS tidak dapat sampai ke papan pemuka.",
  "Frasa sandi dasbor": "Frasa laluan papan pemuka",
  "Ditanyakan setiap kali dasbor dibuka dan setelah 5 menit tanpa penggunaan.":
    "Ditanya setiap kali papan pemuka dibuka dan selepas 5 minit tanpa penggunaan.",
  "Ubah": "Ubah",
  "Buat kode pemulihan": "Buat kod pemulihan",
  "Kode pemulihan dipakai sekali jika frasa sandi lupa. Simpan di tempat aman.":
    "Kod pemulihan digunakan sekali jika frasa laluan dilupakan. Simpan di tempat selamat.",
  "Bahasa": "Bahasa",
    "Laporkan masalah": "Laporkan masalah",
  "Saran fitur": "Cadangan ciri",
  "Data salah": "Data salah",
  "Lainnya": "Lain-lain",
  "Mengganggu": "Mengganggu",
  "Tidak bisa dipakai": "Tidak boleh digunakan",
  "Kecil": "Kecil",
  "Apa terjadi": "Apa yang berlaku",
  "Apa diharapkan": "Apa yang dijangka",
  "Langkah reproduksi (opsional)": "Langkah menghasilkan semula (pilihan)",
  "Kirim": "Hantar",
  "Salin laporan": "Salin laporan",
  "Unduh laporan": "Muat turun laporan",
  "Email dikirim dari akun email Anda sendiri. Periksa isi sebelum kirim.":
    "E-mel dihantar dari akaun e-mel anda sendiri. Periksa kandungan sebelum hantar.",
  "Diagnostik": "Diagnostik",
  "Donasi": "Derma",
  "Sukarela. Semua fitur tetap tersedia tanpa donasi.":
    "Sukarela. Semua ciri kekal tersedia tanpa derma.",
  "Tentang": "Tentang",
  "Versi": "Versi",
  "Email dukungan": "E-mel sokongan",
  "({x} pengecualian)": "({x} pengecualian)",
  " Ini juga keluar dari mode Device Owner, dan {x}": " Ini juga keluar dari mod Device Owner, dan {x}",
  " Jika dalam mode Device Owner, ini juga keluar darinya, dan {x}": " Jika dalam mod Device Owner, ini juga keluar daripadanya, dan {x}",
  "Cabut perangkat orang tua \"{x}\"? Perangkat itu langsung kehilangan akses.":
    "Cabut peranti ibu bapa \"{x}\"? Peranti itu terus kehilangan akses.",
  "Diperbarui {x}": "Dikemas kini {x}",
  "Gagal membuat undangan: {x}": "Gagal membuat jemputan: {x}",
  "Gagal memuat: {x}": "Gagal memuat: {x}",
  "Gagal mencabut: {x}": "Gagal mencabut: {x}",
  "Gagal menerima undangan: {x}": "Gagal menerima jemputan: {x}",
  "Gagal menyimpan: {x}": "Gagal menyimpan: {x}",
  "Gagal terhubung: {x}": "Gagal menyambung: {x}",
  "Hapus aplikasi kustom {x}?": "Hapus app tersuai {x}?",
  "Hapus batas waktu {x}?": "Hapus had masa {x}?",
  "Hapus daftar filter {x}?": "Hapus senarai penapis {x}?",
  "Hapus kata kunci {x}?": "Hapus kata kunci {x}?",
  "Hapus nomor {x}?": "Hapus nombor {x}?",
  "Hapus riwayat {x}?": "Hapus sejarah {x}?",
  "Hapus zona {x}?": "Hapus zon {x}?",
  "Hapus {x} dari daftar selalu diizinkan?": "Buang {x} dari senarai sentiasa dibenarkan?",
  "ID aplikasi tidak dikenal: {x}": "ID app tidak dikenali: {x}",
  "Ketik {x} untuk konfirmasi": "Taip {x} untuk mengesahkan",
  "Lepas pasangan {x}?": "Lepas pasangan {x}?",
  "Lokasi terakhir{x}: {x}, {x} ±{x} m": "Lokasi terakhir{x}: {x}, {x} ±{x} m",
  "Masukkan menit bulat per hari, 0 sampai {x} (0 memblokir aplikasi sepanjang hari)":
    "Masukkan minit bulat sehari, 0 hingga {x} (0 menyekat app sepanjang hari)",
  "Matikan {x}? Setelah ini, fitur ini tidak lagi mengumpulkan data.":
    "Matikan {x}? Selepas ini, ciri ini tidak lagi mengumpul data.",
  "Memuat {x}": "Memuatkan {x}",
  "Nyalakan {x}?": "Hidupkan {x}?",
  "Operasi gagal: {x}": "Operasi gagal: {x}",
  "Perangkat {x} dicabut.": "Peranti {x} dicabut.",
  "Pilih semua {x}": "Pilih semua {x}",
  "Sudah diimpor sebagai {x}. Ganti?": "Sudah diimport sebagai {x}. Ganti?",
  "Sudah diimpor sebagai {x}. Impor akan menanyakan penggantian.":
    "Sudah diimport sebagai {x}. Import akan menanya penggantian.",
  "Terhubung. Sertifikat dashboard dipin: {x}…": "Bersambung. Sijil papan pemuka dipin: {x}…",
  "Terlalu banyak frasa sandi salah. Coba lagi dalam {x} detik.":
    "Terlalu banyak frasa laluan salah. Cuba lagi dalam {x} saat.",
  "Tersimpan: {x} disimpan {x} hari.": "Tersimpan: {x} disimpan {x} hari.",
  "Tutup SOS dari {x} pada {x}": "Tutup SOS dari {x} pada {x}",
  "Ukuran aturan {x} MiB.": "Saiz peraturan {x} MiB.",
  "Undangan dari {x}:{x} diterima. Tekan Hubungkan.": "Jemputan dari {x}:{x} diterima. Tekan Sambung.",
  "Versi terakhir perangkat: {x}. Payload yang disunting: {x}. Muat ulang, atau kirim ulang dengan versi terbaru.":
    "Versi terakhir peranti: {x}. Muatan yang disunting: {x}. Muat semula, atau hantar semula dengan versi terkini.",
  "Zona aman {x} ({x} m)": "Zon selamat {x} ({x} m)",
  "Zona aman: {x}": "Zon selamat: {x}",
  "diimpor: {x}": "diimport: {x}",
  "diperbarui {x} detik lalu": "dikemas kini {x} saat lalu",
  "menerima SMS dengan {x} dari {x}": "menerima SMS dengan {x} daripada {x}",
  "mengirim SMS dengan {x} ke {x}": "menghantar SMS dengan {x} ke {x}",
  "{x} (diizinkan sampai {x})": "{x} (dibenarkan hingga {x})",
  "{x} ({x}) diimpor.": "{x} ({x}) diimport.",
  "{x} aplikasi diimpor.": "{x} app diimport.",
  "{x} catatan dihapus.": "{x} rekod dihapus.",
  "{x} catatan lama dipangkas.": "{x} rekod lama dipangkas.",
  "{x} dtk": "{x} saat",
  "{x} jam": "{x} jam",
  "{x} masalah": "{x} masalah",
  "{x} mnt dipakai hari ini": "{x} minit digunakan hari ini",
  "{x} mnt": "{x} minit",
  "{x} sampel tersimpan": "{x} sampel disimpan",
  "{x} terpasang": "{x} dipasangkan",
  "{x} · {x} domain unik · {x} byte": "{x} · {x} domain unik · {x} bait",
  "{x}: {x} mnt/hari": "{x}: {x} minit/hari",
  "{x}: {x}, {x}, radius {x} m": "{x}: {x}, {x}, jejari {x} m",
  "{x}, dan log panggilan, peringatan, lokasi, serta riwayat pemakaiannya dihapus dari komputer ini.{x}":
    "{x}, dan log panggilan, amaran, lokasi, serta sejarah penggunaannya dihapus dari komputer ini.{x}",
  "{x}: {x} seluler, {x} Wi-Fi": "{x}: {x} mudah alih, {x} Wi-Fi",
  "dijeda: {x}": "dijeda: {x}",
  "SOS aktif ({x})": "SOS aktif ({x})",
  "offline, sinkronisasi terakhir {x} lalu": "luar talian, penyegerakan terakhir {x} lalu",
  "{x} SOS dari ponsel anak menunggu. Buka kunci untuk menindaklanjuti.":
    "{x} SOS dari telefon anak menunggu. Buka kunci untuk tindakan.",
  "tersimpan (kosongkan untuk mempertahankan)": "tersimpan (kosongkan untuk mengekalkan)",
  "Kode QR berisi alamat, kode, dan tujuan pairing": "Kod QR mengandungi alamat, kod, dan tujuan pairing",
  "Konfirmasi frasa sandi": "Sahkan frasa laluan",
  "Masukkan frasa sandi dasbor.": "Masukkan frasa laluan papan pemuka.",
  "Buat frasa sandi untuk dasbor ini. Frasa ini ditanyakan setiap kali dasbor dibuka.":
    "Buat frasa laluan untuk papan pemuka ini. Ia ditanya setiap kali papan pemuka dibuka.",
  "Lokasi": "Lokasi",
  "aktif": "aktif",
  "mati": "mati",
  "Kedua frasa sandi berbeda.": "Kedua-dua frasa laluan berbeza.",
  "Membuka kunci": "Membuka kunci",
  "Membuat frasa sandi": "Membuat frasa laluan",
  "izin lokasi ditolak": "kebenaran lokasi ditolak",
  "lokasi mati": "lokasi mati",
  "Belum ada.": "Belum ada.",
  "Belum ada sampel lokasi": "Belum ada sampel lokasi",
  "Belum ada perangkat anak terpasang.": "Belum ada peranti anak dipasangkan.",
  "Belum ada perangkat terpasang.": "Belum ada peranti dipasangkan.",
  "Belum ada perangkat": "Belum ada peranti",
  "Jenis": "Jenis",
  "Dampak": "Kesan",
  "Kategori": "Kategori",
  "Kunci auth": "Kunci auth",
  "Aturan dimuat.": "Peraturan dimuat.",
  "JSON tidak valid atau tanpa policy_version.": "JSON tidak sah atau tanpa policy_version.",
  "Tersimpan untuk perangkat ini.": "Tersimpan untuk peranti ini.",
  "Lepas pasangan (gagal, coba lagi)": "Lepas pasangan (gagal, cuba lagi)",
  "Aktif, persetujuan tercatat.": "Aktif, persetujuan direkodkan.",
  "Mati.": "Mati.",
  "Mati. Isi pesan tidak dapat diminta.": "Mati. Kandungan mesej tidak boleh diminta.",
  "Meminta isi pesan": "Meminta kandungan mesej",
  "Mati. Tidak ada sesi kamera.": "Mati. Tiada sesi kamera.",
  "Pilih perangkat dulu.": "Pilih peranti dahulu.",
  "Menunggu potret dari perangkat...": "Menunggu tangkapan dari peranti...",
  "Memulai sesi": "Memulakan sesi",
  "Menghentikan sesi": "Menghentikan sesi",
  "Mikrofon": "Mikrofon",
  "Layar": "Skrin",
  "Perangkat menolak atau gagal menangkap.": "Peranti menolak atau gagal menangkap.",
  "Media diterima. Sesi selesai.": "Media diterima. Sesi tamat.",
  "Media gagal.": "Media gagal.",
  "Tidak ada permintaan tertunda.": "Tiada permintaan tertunda.",
  "Hapus": "Hapus",
  "Menyimpan pilihan aplikasi": "Menyimpan pilihan app",
  "Menghapus aplikasi kustom": "Menghapus app tersuai",
  "Pilih semua": "Pilih semua",
  "Mengubah daftar filter": "Mengubah senarai penapis",
  "Menghapus daftar filter": "Menghapus senarai penapis",
  "Semua panggilan masuk akan ditolak.": "Semua panggilan masuk akan ditolak.",
  "Hanya nomor di daftar izinkan yang boleh menelepon.": "Hanya nombor dalam senarai benarkan boleh menelefon.",
  "Nomor di daftar blokir ditolak; nomor lain boleh menelepon.":
    "Nombor dalam senarai sekatan ditolak; nombor lain boleh menelefon.",
  "Hapus jadwal jam blokir ini?": "Hapus jadual jam sekatan ini?",
  "Tanpa hari": "Tanpa hari",
  "Belum ada peringatan kata kunci": "Belum ada amaran kata kunci",
  "Belum ada peristiwa zona": "Belum ada peristiwa zon",
  "Tutup semua peringatan SOS? Peringatan tidak muncul lagi.":
    "Tutup semua amaran SOS? Amaran tidak muncul lagi.",
  "Tidak ada": "Tiada",
  "lokasi": "lokasi",
  "Belum ada": "Belum ada",
  "tidak tersedia": "tidak tersedia",
  "Mengimpor data": "Mengimport data",
  "Mengekspor data": "Mengeksport data",
  "nomor tak dikenal": "nombor tidak dikenali",
  "dari": "daripada",
  "(nomor diblokir)": "(nombor disekat)",
  "Panggilan": "Panggilan",
  "Kontak": "Kenalan",
  "tidak dapat diblokir": "tidak boleh disekat",
  "Hapus semua data anak tersimpan? Ekspor cadangan dulu. Tindakan ini tidak bisa dibatalkan.":
    "Hapus semua data anak tersimpan? Eksport sandaran dahulu. Tindakan ini tidak boleh dibatalkan.",
  "HAPUS": "HAPUS",
  "Menyimpan aplikasi kustom": "Menyimpan app tersuai",
  "Mengimpor daftar filter": "Mengimport senarai penapis",
  "Masukkan nomor telepon: hanya angka, spasi, +, (, ), dan -":
    "Masukkan nombor telefon: angka, ruang, +, (, ), dan -",
  "Pilih waktu mulai dan selesai.": "Pilih masa mula dan tamat.",
  "Waktu mulai dan selesai harus berbeda.": "Masa mula dan tamat mesti berbeza.",
  "Pilih minimal satu hari.": "Pilih sekurang-kurangnya satu hari.",
  "Masukkan nama package aplikasi, mis. com.instagram.android":
    "Masukkan nama pakej app, cth. com.instagram.android",
  "Navigasi dasbor": "Navigasi papan pemuka",
  "Bagian dasbor": "Bahagian papan pemuka",
  "Saring tampilan per perangkat": "Tapis paparan mengikut peranti",
  "Preferensi": "Pilihan",
  "Buka preferensi": "Buka pilihan",
  "Preferensi dan tentang": "Pilihan dan tentang",
  "Tutup dialog": "Tutup dialog",
  "Bahasa antarmuka": "Bahasa antara muka",
  "Langkah Device Owner": "Langkah Device Owner",
  "Langkah pemasangan": "Langkah pemasangan",
  "Langkah 1: Reset pabrik ponsel anak": "Langkah 1: Set semula kilang telefon anak",
  "Langkah 2: Aktifkan USB debugging": "Langkah 2: Aktifkan USB debugging",
  "Langkah 3: Jadikan Device Owner": "Langkah 3: Jadikan Device Owner",
  "Langkah 4: Pasangkan dan siap": "Langkah 4: Pasangkan dan siap",
  "Langkah 1: Pasang aplikasi agen": "Langkah 1: Pasang aplikasi ejen",
  "Langkah 2: Pindai kode QR": "Langkah 2: Imbas kod QR",
  "Langkah 3: Setujui pemasangan": "Langkah 3: Luluskan pemasangan",
  "Langkah 4: Perangkat terhubung": "Langkah 4: Peranti disambungkan",
  "Kode QR undangan perangkat orang tua": "Kod QR jemputan peranti ibu bapa",
  "PIN atau frasa sandi": "PIN atau frasa laluan",
  "Ulangi frasa sandi": "Ulangi frasa laluan",
  "Ulangi frasa sandi baru": "Ulangi frasa laluan baharu",
  "Kode pemulihan": "Kod pemulihan",
  "Frasa sandi baru": "Frasa laluan baharu",
  "Frasa sandi": "Frasa laluan",
  "frasa sandi baru": "frasa laluan baharu",
  "kode pemulihan": "kod pemulihan",
  "ulangi frasa sandi": "ulangi frasa laluan",
  "ulangi frasa sandi baru": "ulangi frasa laluan baharu",
  "Perangkat anak": "Peranti anak",
  "Peran perangkat orang tua": "Peranan peranti ibu bapa",
  "URI undangan": "URI jemputan",
  "Tempel URI undangan": "Tampal URI jemputan",
  "Host dashboard": "Hos papan pemuka",
  "Kode pairing": "Kod pasangan",
  "kode 6 digit": "kod 6 digit",
  "Host jarak jauh": "Hos jauh",
  "Kunci auth jarak jauh": "Kunci auth jauh",
  "alamat dasbor (LAN atau Tailscale)": "alamat papan pemuka (LAN atau Tailscale)",
  "kunci auth": "kunci auth",
  "Aplikasi yang diblokir saat mode fokus": "App yang disekat semasa mod fokus",
  "Batas menit harian": "Had minit harian",
  "Bujur zona": "Longitud zon",
  "Cari aplikasi": "Cari app",
  "Cari aplikasi di katalog": "Cari app dalam katalog",
  "Domain aplikasi kustom": "Domain app tersuai",
  "Domain yang diblokir": "Domain yang disekat",
  "Durasi mode fokus (menit)": "Tempoh mod fokus (minit)",
  "Frasa sandi cadangan": "Frasa laluan sandaran",
  "Frasa sandi saat ini": "Frasa laluan semasa",
  "Hari retensi": "Hari pengekalan",
  "ID aplikasi kustom": "ID app tersuai",
  "JSON katalog": "JSON katalog",
  "JSON katalog untuk ekspor atau impor": "JSON katalog untuk eksport atau import",
  "Jenis catatan": "Jenis catatan",
  "Jenis sesi": "Jenis sesi",
  "Kata kunci atau frasa yang dipantau": "Kata kunci atau frasa yang dipantau",
  "Kategori (mis. adult)": "Kategori (cth. adult)",
  "Kategori aplikasi": "Kategori app",
  "Kategori daftar filter": "Kategori senarai penapis",
  "Lintang zona": "Latitud zon",
  "Nama": "Nama",
  "Nama aplikasi kustom": "Nama app tersuai",
  "Nama daftar filter": "Nama senarai penapis",
  "Nama zona": "Nama zon",
  "Nomor telepon yang diblokir": "Nombor telefon yang disekat",
  "Nomor telepon yang diizinkan": "Nombor telefon yang dibenarkan",
  "Package aplikasi untuk batas waktu": "Pakej app untuk had masa",
  "Package aplikasi yang diblokir": "Pakej app yang disekat",
  "Package aplikasi yang selalu diizinkan": "Pakej app yang sentiasa dibenarkan",
  "Path file daftar filter": "Laluan fail senarai penapis",
  "Payload aturan JSON perangkat": "Muatan peraturan JSON peranti",
  "Perangkat untuk laporan": "Peranti untuk laporan",
  "Perangkat untuk mode fokus": "Peranti untuk mod fokus",
  "Perangkat untuk sesi": "Peranti untuk sesi",
  "Peta lokasi terakhir anak dan zona aman": "Peta lokasi terakhir anak dan zon selamat",
  "Radius zona dalam meter": "Radius zon dalam meter",
  "Saring log audit": "Tapis log audit",
  "Waktu mulai jam blokir": "Masa mula jam sekatan",
  "Waktu selesai jam blokir": "Masa tamat jam sekatan",
  "frasa sandi cadangan": "frasa laluan sandaran",
  "frasa sandi saat ini": "frasa laluan semasa",
  "id (mis. aplikasi-saya)": "id (cth. app-saya)",
  "menit/hari": "minit/hari",
  "mis. +62 812 3456 7890": "cth. +62 812 3456 7890",
  "mis. -6.2000": "cth. -6.2000",
  "mis. 106.8167": "cth. 106.8167",
  "mis. com.android.dialer": "cth. com.android.dialer",
  "mis. com.example.app": "cth. com.example.app",
  "mis. com.instagram.android": "cth. com.instagram.android",
  "mis. com.instagram.android, com.google.android.youtube":
    "cth. com.instagram.android, com.google.android.youtube",
  "mis. example.com": "cth. example.com",
  "mis. judi online": "cth. judi online",
  "nama (mis. Sekolah)": "nama (cth. Sekolah)",
  "/path/ke/daftar.txt": "/laluan/ke/senarai.txt",
};

const table: Record<Exclude<LanguageCode, "id">, Table> = { en, "ms-MY": ms };

interface PatternEntry {
  regex: RegExp;
  template: string;
}

const patternCache = new Map<LanguageCode, PatternEntry[]>();

function escapeRegExp(value: string): string {
  return value.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

/** Pola `{x}` untuk teks dinamis, mis. "{x} menit tersisa". */
function patternsFor(language: LanguageCode): PatternEntry[] {
  if (language === "id") return [];
  const cached = patternCache.get(language);
  if (cached) return cached;
  const entries = Object.entries(table[language])
    .filter(([key]) => key.includes("{x}"))
    .map(([key, template]) => ({
      regex: new RegExp(`^${key.split("{x}").map(escapeRegExp).join("(.+?)")}$`),
      template,
    }));
  patternCache.set(language, entries);
  return entries;
}

interface TextEntry {
  original: string;
  applied: string;
}

const textEntries = new WeakMap<Text, TextEntry>();
const attrEntries = new WeakMap<Element, Map<string, TextEntry>>();
const TRANSLATED_ATTRS = ["aria-label", "placeholder", "title"];
const skipped = new Set(["SCRIPT", "STYLE", "TEXTAREA", "INPUT", "PRE", "CODE"]);
let current: LanguageCode = "id";

export function normalizeText(value: string): string {
  return value.replace(/\s+/g, " ").trim();
}

/** Terjemahan untuk teks sumber Indonesia, atau null bila tidak ada. */
export function translateText(value: string, language: LanguageCode): string | null {
  if (language === "id") return null;
  const text = normalizeText(value);
  const exact = table[language][text];
  if (exact) return exact;
  for (const { regex, template } of patternsFor(language)) {
    const match = regex.exec(text);
    if (!match) continue;
    let index = 0;
    return template.replace(/\{x\}/g, () => match[++index] ?? "");
  }
  return null;
}

function translateEntry(entry: TextEntry, value: string): string {
  if (entry.applied !== value) {
    entry.original = value;
    entry.applied = value;
  }
  return current === "id" ? entry.original : translateText(entry.original, current) ?? entry.original;
}

function visitText(text: Text): void {
  const parent = text.parentElement;
  if (!parent || skipped.has(parent.tagName) || isUntranslated(parent)) return;
  const value = text.nodeValue ?? "";
  let entry = textEntries.get(text);
  if (!entry) {
    entry = { original: value, applied: value };
    textEntries.set(text, entry);
  }
  const next = translateEntry(entry, value);
  if (value !== next) {
    text.nodeValue = next;
    entry.applied = next;
  }
}

/** Teks data pengguna (mis. nama perangkat) diberi translate="no" agar tidak diterjemahkan. */
export function isUntranslated(element: Element | null): boolean {
  return element?.closest('[translate="no"]') != null;
}

function visitAttributes(element: Element): void {
  let entries = attrEntries.get(element);
  for (const name of TRANSLATED_ATTRS) {
    const value = element.getAttribute(name);
    if (value === null) continue;
    if (!entries) {
      entries = new Map();
      attrEntries.set(element, entries);
    }
    let entry = entries.get(name);
    if (!entry) {
      entry = { original: value, applied: value };
      entries.set(name, entry);
    }
    const next = translateEntry(entry, value);
    if (value !== next) {
      element.setAttribute(name, next);
      entry.applied = next;
    }
  }
}

function visit(root: Node): void {
  if (root.nodeType === Node.TEXT_NODE) {
    visitText(root as Text);
    return;
  }
  if (root.nodeType !== Node.ELEMENT_NODE && root.nodeType !== Node.DOCUMENT_NODE) return;
  if (root.nodeType === Node.ELEMENT_NODE) visitAttributes(root as Element);
  const parent = root as ParentNode;
  for (const element of parent.querySelectorAll?.("[aria-label], [placeholder], [title]") ?? []) {
    visitAttributes(element);
  }
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
  for (let node = walker.nextNode(); node; node = walker.nextNode()) visitText(node as Text);
}

/** Terapkan bahasa ke seluruh dokumen. Kembali ke Indonesia memulihkan teks asli. */
export function applyTextLanguage(language: LanguageCode): void {
  current = language;
  visit(document.body);
}

/** Tangkap teks dan atribut baru dari render dinamis. */
export function watchTextLanguage(language: LanguageCode): void {
  applyTextLanguage(language);
  const observer = new MutationObserver((mutations) => {
    for (const mutation of mutations) {
      if (mutation.type === "attributes") {
        visitAttributes(mutation.target as Element);
        continue;
      }
      for (const node of mutation.addedNodes) {
        if (node.nodeType === Node.TEXT_NODE || node.nodeType === Node.ELEMENT_NODE) visit(node);
      }
    }
  });
  observer.observe(document.body, {
    childList: true,
    subtree: true,
    attributes: true,
    attributeFilter: TRANSLATED_ATTRS,
  });
}
