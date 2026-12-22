# SigapWarga

**SigapWarga** adalah aplikasi pelaporan dan pengaduan masyarakat berbasis Android untuk warga Kabupaten Pringsewu, Lampung. Aplikasi ini memudahkan warga (termasuk pengguna lanjut usia) melaporkan permasalahan infrastruktur, lingkungan, dan kebencanaan secara cepat serta terhubung secara *real-time* dengan petugas dinas.

## Subtema
**Smart City** — Pelaporan fasilitas umum dengan foto bukti, kategori, dan pemantauan status laporan.

## Anggota Kelompok (Kelompok 4 - Kelas B)
- **Aulia Sahara** (NPM: 240201031)
- **Afel Lianda Diniati** (NPM: 240201034)
- **Sipah Agel Lita** (NPM: 240201041)
- **Shafa Nazwa Shalsabilla** (NPM: 240201077)

## Fitur Utama
- **Autentikasi & Multi-Role:** Login dan Register untuk Warga serta Petugas Dinas (Admin) menggunakan Firebase, ditambah **Mode Tamu (Anonim)** untuk pelaporan darurat tanpa akun (kuota maks. 2 laporan/hari).
- **Dashboard & Filter Kategori:** Tampilan *Soft Elevated Cards* yang ramah semua usia dengan ringkasan statistik laporan (*Total, Menunggu, Diproses, Selesai*) dan 4 kartu kategori (**Infrastruktur**, **Lingkungan**, **Keamanan**, **Lainnya**).
- **Indikator Tab Aktif & Notifikasi Instan:** Warna tombol filter otomatis berpindah antara **Semua** dan **Laporan Saya / Perlu Verifikasi**, serta pergantian notifikasi `Toast` kategori yang langsung diperbarui tanpa antre.
- **Darurat SOS & Call Center:** Akses cepat ke nomor darurat lokal dan nasional (112, Polres Pringsewu, Damkar, RSUD Pringsewu, PLN, dan BPBD Pringsewu).
- **Formulir Pelaporan Lengkap:** Wajib mengambil foto bukti langsung dari kamera, pilihan sektor & jenis masalah (termasuk *Banjir / Genangan Air* dan *Lainnya*), serta daftar kecamatan di Kabupaten Pringsewu.
- **Sinkronisasi Real-Time & WorkManager:** Data tersimpan di Firebase dan dilengkapi tombol sinkronisasi/notifikasi latar belakang menggunakan WorkManager.

## Teknologi yang Digunakan
- **Bahasa & IDE:** Kotlin, Android Studio
- **UI/UX:** Material Design 3 (*Soft Elevated Cards*), ViewBinding, Jetpack Navigation
- **Backend & Penyimpanan:** Firebase (Authentication & Firestore), Room Database
- **Background Process:** WorkManager

## Akun Demo (Opsional untuk Pengujian)
- **Admin / Petugas Dinas:**
    - Email / Username: `admin1@sigapwarga.pringsewu.go.id`
    - Password: `admin1`
- **Warga / Tamu:** Bisa langsung mendaftar akun baru di aplikasi atau memilih **Mode Tamu**.

## Cara Menjalankan Proyek
1. Clone atau unduh repository ini.
2. Buka folder proyek **`SigapWarga`** menggunakan **Android Studio**.
3. Tunggu proses **Gradle Sync** hingga selesai.
4. Hubungkan HP Android (aktifkan *USB Debugging*) atau jalankan Emulator.
5. Klik tombol **Run (`▶`)** untuk memasang dan menjalankan aplikasi.

## Sumber & Referensi Eksternal
- **JAKI (Jakarta Kini)** (Google Play Store) — referensi konsep alur pelaporan dan inspirasi awal tampilan antarmuka (UI).
- **LampungIn** (Google Play Store) — referensi untuk bagian menu pelaporan.
- **Ikon & Aset Visual** — menggunakan komponen standar Android dan Material Design 3.
- **Alat Bantu AI (Google Gemini)** — digunakan sebagai asisten untuk:
    - Perancangan ulang tata letak XML (*Material Design 3 / Soft Elevated Cards*) pada halaman Login, Dashboard, dan Buat Laporan Baru.
    - Perbaikan peringatan aksesibilitas (*lint / labelFor*) pada komponen form.
    - Penyesuaian logika Kotlin untuk perubahan warna tab filter aktif dan notifikasi kategori instan (`ReportListFragment.kt`), serta perapian daftar kategori kebencanaan (`AddReportFragment.kt`).
    - Penyusunan draf dokumentasi `README.md`.
