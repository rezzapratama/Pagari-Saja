---
name: Pagari Saja
description: Sistem desain UI Pagari Saja untuk dasbor Tauri, agen Android, dan agen iOS.
colors:
  primary: "#533AFD"
  on-primary: "#FFFFFF"
  primary-active: "#4434D4"
  primary-neutral: "#2E2B8C"
  primary-pale: "#ECEAFF"
  ink: "#0D253D"
  body: "#273951"
  mute: "#5F6F87"
  canvas: "#FFFFFF"
  canvas-soft: "#F6F9FC"
  page: "#F6F9FC"
  surface: "#FFFFFF"
  positive: "#2E7D4F"
  positive-deep: "#054D28"
  warning: "#F5C542"
  warning-deep: "#8A5A00"
  warning-content: "#4A3B1C"
  negative: "#A72027"
  negative-bg: "#FDECEC"
  border: "#7B8FA6"
  border-soft: "#CFD8E3"
  control-border: "#7B8FA6" # garis tepi input, select, textarea, button, summary lanjutan, dan .group; gelap #8A8A8A. Garis kartu status gelap juga memakai token ini (FR-021)
  focus: "#533AFD"
  on-danger: "#FFFFFF"
  negative-fill-dark: "#C9414B" # isian button.danger tema gelap, 3,41:1 terhadap #1F1F1F (FR-024). Terang tetap #A72027
  disabled-bg: "#E6EBF1"
  disabled-text: "#5A6B80"
  disabled-border: "#B6C2CF"
typography:
  display:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif"
    fontSize: "2.5rem"
    fontWeight: 900
    lineHeight: 1.05
    letterSpacing: "-0.02em"
  title:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif"
    fontSize: "1.5rem"
    fontWeight: 500
    lineHeight: 1.2
  subtitle:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif"
    fontSize: "1.15rem"
    fontWeight: 400
    lineHeight: 1.3
  body:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.5
  label:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif"
    fontSize: "0.9rem"
    fontWeight: 600
    lineHeight: 1.3
  caption:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif"
    fontSize: "0.85rem"
    fontWeight: 400
    lineHeight: 1.4
  badge:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif"
    fontSize: "0.8rem"
    fontWeight: 600
    lineHeight: 1
rounded:
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "16px"
  pill: "999px"
spacing:
  xs: "4px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "24px"
  2xl: "32px"
  3xl: "48px"
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    rounded: "{rounded.sm}"
    padding: "0.6em 1.2em"
  button-primary-hover:
    backgroundColor: "{colors.primary-active}"
  button-secondary:
    backgroundColor: "{colors.canvas-soft}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    padding: "0.5rem 1rem"
  input:
    backgroundColor: "{colors.canvas}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    padding: "0.75rem 1rem"
  card:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    padding: "1rem"
  badge:
    backgroundColor: "{colors.primary-pale}"
    textColor: "{colors.primary-neutral}"
    rounded: "{rounded.pill}"
    padding: "0.1rem 0.5rem"
---

# Design

<!-- impeccable:design-map -->
Name: Pagari Saja
Colors: primary: primary #533AFD; neutral: ink #0D253D; support: positive #2E7D4F; primary: primary-active #4434D4; primary: primary-pale #ECEAFF; primary: focus #533AFD; neutral: body #273951 (+7 more in the sidecar)
Fonts: system-ui (display, title, subtitle, body, label, caption, badge)
Type sizes: display 2.5rem, title 1.5rem, subtitle 1.15rem, body 1rem, label 0.9rem, caption 0.85rem, badge 0.8rem
Spacing: xs 4px, sm 8px, md 12px, lg 16px, xl 24px, 2xl 32px, 3xl 48px
Radius: sm 8px, md 12px, lg 16px, xl 16px, pill 999px
North Star: Pagar Tenang.** Produk ini menjaga, bukan mengawasi. Antarmuka harus terasa seperti pagar taman yang rapi: jelas batasnya, tenang, dan tidak menakutkan.
Rules:
- The One Accent Rule. Aksen hanya untuk aksi utama, tautan, dan cincin fokus.
- The Neutral Charcoal Rule. Mode gelap memakai charcoal netral.
Don't:
- Don't memakai aksen untuk dekorasi, grafik hias, atau latar besar.
- Don't memakai krem merek `#F7F2E8` sebagai kanvas UI.
- Don't menambah bayangan dekoratif.
- Don't memakai tanda seru.
- Don't memakai parent `Theme.Material.Light` untuk mode gelap.
- Don't memindahkan kontrol iOS ke Android, atau sebaliknya.
- Don't mengganti istilah baku dengan sinonim baru di layar berbeda.
- Don't mengubah panduan logo Taman tanpa keputusan di `docs/decisions.md`.
Do:
- Do pakai token semantik, bukan hex langsung, di komponen.
- Do pakai `primary` untuk satu aksi utama per tampilan.
- Do pertahankan target sentuh 44 px di web dan 48 dp di Android.
- Do uji mode terang dan gelap di setiap perubahan warna.
- Do ukur kontras dengan rumus luminans relatif WCAG sebelum menutup tugas.
- Do pakai istilah baku: Perangkat, Pasangan, Sinkron, Tertunda, Gagal, Galat.
- Do beri `focus-visible` pada semua kontrol interaktif.
- Do biarkan ripple Android mengikuti warna aksen.
Components (11): Button, Input, Card and status, Badge, Device row, Dialog and alert, Primary Button, Secondary Button, Text Input, Surface Card, Status Badge
Map: docs/brand/pagari-saja/
Map: docs/decisions.md
Map: specs/
Map: code/desktop-dashboard/src/styles.css
Map: code/android-agent/app/src/main/res/values/colors.xml
Full: .impeccable/design-full.md (read a section when you need its detail)

## Arah dan Gerak

Design Read: Operate dashboard untuk orang tua, bahasa "Pagar Tenang", dial ENERGY 1 / RHYTHM 1 / MOTION 1.

- Referensi: struktur sidebar, dialog preferensi, dan panduan langkah merujuk AirDroid Connector atas permintaan pengguna. Identitas Pagari memegang copy, token, logo, dan ilustrasi.
- Gerak: tidak ada animasi loop dekoratif atau skala masuk. Transisi hanya untuk umpan balik kontrol dan mengikuti `prefers-reduced-motion`.
- Aksen: `primary` hanya untuk aksi utama, tautan, cincin fokus, dan keadaan langkah aktif. Diagram langkah memakai token tinta, `border-soft`, dan warna ilustrasi merek.
- Tile krem: simbol Taman berwarna di atas Krem `#F7F2E8` adalah tile ilustrasi merek yang disetujui di mode terang dan gelap. Krem bukan kanvas halaman atau kartu.
- Bayangan: tidak ada bayangan dekoratif. Kedalaman memakai garis, latar, dan tumpukan.
