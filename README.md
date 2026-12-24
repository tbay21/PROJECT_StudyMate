<div align="center">

# 📚 StudyMate

**Aplikasi desktop untuk menjadwalkan dan memantau progres belajar mahasiswa**

![Java](https://img.shields.io/badge/Java-8%2B-ED8B00?logo=openjdk&logoColor=white)
![Swing](https://img.shields.io/badge/GUI-Java%20Swing-4F46E5)
![MariaDB](https://img.shields.io/badge/Database-MariaDB%20%2F%20MySQL-003545?logo=mariadb&logoColor=white)

</div>

<img width="1917" height="1137" alt="Cuplikan layar 2026-12-24 120527" src="https://github.com/user-attachments/assets/1d467c66-6035-42d8-9fbe-eeddd845fd03" />

## Tentang Aplikasi

Mengatur jadwal belajar secara manual sering membuat jadwal terlupa dan progres sulit dievaluasi. **StudyMate** membantu mahasiswa merencanakan sesi belajar, memantau tenggat secara *realtime*, dan melihat akumulasi waktu belajar dalam satu aplikasi.

Setiap sesi memiliki bobot sesuai jenisnya, sehingga yang tercatat bukan hanya lama belajar, tetapi juga **beban belajarnya**.

| Jenis Sesi | Bobot | Kegunaan |
|---|:---:|---|
| Teori | 1,00× | Membaca modul, catatan kuliah, memahami konsep |
| Praktikum | 1,25× | Implementasi kode, latihan laboratorium, eksperimen |
| Tugas | 1,35× | Tugas kuliah, makalah, proyek |
| Quiz | 1,40× | Persiapan atau pengerjaan kuis |
| Review Ujian | 1,50× | Latihan soal intensif untuk UTS/UAS |

```
Beban belajar = (durasi dalam menit ÷ 60) × bobot
```

Contoh: praktikum 90 menit = 1,5 jam × 1,25 = **1,88 poin**.

## Fitur

### 📝 Form Sesi Belajar

- Menambah dan mengedit sesi belajar, dengan validasi input langsung di bawah kolom.
- Tombol cepat untuk tanggal (Hari Ini, Besok, +7 Hari), jam tenggat (23:59, 17:00, +1 Jam), dan durasi (25, 45, 60, 90 menit).
- Pratinjau sisa waktu dan estimasi beban sebelum data disimpan.

<img width="1917" height="1137" alt="image" src="https://github.com/user-attachments/assets/842a4db5-c05c-4a45-8ea1-1673353e9895" />

### ✅ Pantau Progres

- Ringkasan total sesi, sesi selesai, sesi berjalan, dan sesi terlambat.
- Persentase penyelesaian keseluruhan, per mata kuliah, dan per jenis sesi.
- Timer hitung mundur per detik. Sesi yang tenggatnya kurang dari 2 jam diberi tanda **Segera**, dan yang lewat tenggat diberi tanda **Terlambat** (waktu berawalan `+`).
- Pencarian, filter, detail sesi, serta tombol **Tandai Selesai** / **Buka Lagi**.

<img width="1917" height="1133" alt="image" src="https://github.com/user-attachments/assets/462a5b28-fb99-4dfb-9e51-3fe516229313" />

### ⏱️ Pantau Lama Belajar

- Total durasi, durasi selesai, durasi tersisa, dan rata-rata per sesi.
- Grafik batang dan tabel per mata kuliah, bisa dicari dan diurutkan.
- Grafik durasi per jenis sesi dan per status.
- **Salin Ringkasan** ke *clipboard*.

<img width="1917" height="1135" alt="image" src="https://github.com/user-attachments/assets/597bb397-6bd7-4ccd-bfd4-bbb95e69b53f" />

### 🗂️ Riwayat

- Tabel seluruh sesi belajar dengan filter jenis, status, dan kata kunci.
- Ubah status, edit (bisa dengan klik ganda pada baris), dan hapus dengan konfirmasi.

<img width="1917" height="1141" alt="image" src="https://github.com/user-attachments/assets/c2188368-e7f0-4d53-b3ee-2f2fbfa815b0" />

## Cara Menjalankan

### Kebutuhan

- **JDK 8** atau lebih baru
- **MariaDB** atau **MySQL** (misalnya lewat [XAMPP](https://www.apachefriends.org/))
- MySQL Connector/J, sudah tersedia di folder `lib/`

### 1. Clone repository

```bash
git clone https://github.com/tbay21/PROJECT_StudyMate.git
cd PROJECT_StudyMate
```

### 2. Siapkan database

Jalankan MySQL dari XAMPP Control Panel (jalankan juga Apache jika memakai phpMyAdmin). Lalu di phpMyAdmin:

1. Buat database baru bernama `studymate_db`.
2. Pilih database tersebut, buka tab **Import**, lalu pilih file `studymate_db.sql`.

Atau lewat Command Prompt / terminal:

```bash
mysql -u root -e "CREATE DATABASE studymate_db"
mysql -u root studymate_db < studymate_db.sql
```

> **Catatan:** saat pertama kali memuat atau menyimpan data, aplikasi otomatis menambahkan kolom `waktu_tenggat` serta jenis sesi `TUGAS` dan `QUIZ` jika belum ada.

### 3. Sesuaikan koneksi (jika perlu)

Pengaturan bawaan di `KoneksiDB.java` mengikuti XAMPP:

| Pengaturan | Nilai |
|---|---|
| Host dan port | `localhost:3306` |
| Database | `studymate_db` |
| Username | `root` |
| Password | *(kosong)* |

### 4. Kompilasi dan jalankan

**Windows**

```bash
javac -encoding UTF-8 -d out -cp "lib/mysql-connector-j-26.10.0.jar" *.java
java -cp "out;lib/mysql-connector-j-26.10.0.jar" MainApp
```

**Linux / macOS**

```bash
javac -encoding UTF-8 -d out -cp "lib/mysql-connector-j-26.10.0.jar" *.java
java -cp "out:lib/mysql-connector-j-26.10.0.jar" MainApp
```

### Kendala Umum

| Pesan error | Solusi |
|---|---|
| `Communications link failure` | Pastikan MySQL sudah berjalan di port 3306. |
| `Unknown database 'studymate_db'` | Buat database dan import file SQL (langkah 2). |
| `Access denied for user` | Sesuaikan username dan password di `KoneksiDB.java`. |
| `No suitable driver` | Pastikan file `.jar` disertakan pada opsi `-cp`. |

## Struktur Proyek

```
PROJECT_StudyMate/
├── MainApp.java                  # Titik masuk aplikasi
├── MainFrame.java                # Jendela utama dan navigasi (CardLayout)
│
├── PanelFormSesi.java            # Halaman Form Sesi Belajar
├── PanelPantauProgres.java       # Halaman Pantau Progres
├── PanelPantauLamaBelajar.java   # Halaman Pantau Lama Belajar
├── PanelJadwal.java              # Halaman Riwayat
├── StudyMateTheme.java           # Tema dan komponen UI kustom
│
├── DapatDipantau.java            # Interface pemantauan status
├── SesiBelajar.java              # Abstract class induk sesi
├── Sesi{Teori,Praktikum,Tugas,Quiz,ReviewUjian}.java
├── JenisSesi.java                # Daftar jenis sesi dan pembuat objek sesi
│
├── KoneksiDB.java                # Koneksi JDBC
├── JadwalDAO.java                # Operasi CRUD
├── MuatJadwalThread.java         # Memuat data di latar belakang
├── SimpanSesiRunnable.java       # Menyimpan/menghapus data di latar belakang
├── WaktuTenggatUtil.java         # Perhitungan countdown dan overtime
│
├── studymate_db.sql              # Skema database
├── diagram_studymate.drawio      # Sumber diagram
├── docs/                         # Gambar untuk README
└── lib/                          # MySQL Connector/J
```

## Konsep yang Diterapkan

| Konsep | Penerapan |
|---|---|
| **Encapsulation** | Atribut `SesiBelajar` bersifat `private` dan diakses lewat *getter*/*setter* dengan validasi |
| **Inheritance** | Lima kelas `Sesi...` mewarisi `SesiBelajar` |
| **Abstraction** | `SesiBelajar` mendefinisikan *method abstract* seperti `hitungBebanBelajar()` |
| **Interface** | `SesiBelajar` mengimplementasikan `DapatDipantau` |
| **Polymorphism** | Tiap jenis sesi menghitung beban dan menampilkan detailnya sendiri |
| **DAO** | Akses database dipisahkan di `JadwalDAO` dengan `PreparedStatement` |
| **Multithreading** | Operasi database berjalan di latar belakang agar antarmuka tidak membeku |

## Perancangan

### Use Case Diagram

![Use Case Diagram](docs/diagram/use-case.png)

### Entity Relationship Diagram

![Entity Relationship Diagram](docs/diagram/erd.png)

### Class Diagram

![Class Diagram](docs/diagram/class-diagram.png)

## Batasan

- Untuk satu pengguna di satu komputer: belum ada login maupun sinkronisasi *cloud*.
- Timer hanya berjalan saat halaman **Pantau Progres** dibuka, tanpa notifikasi atau alarm.
- Belum ada ekspor ke PDF/Excel maupun lampiran berkas materi.

## Rencana Pengembangan

- [ ] Notifikasi atau pengingat suara menjelang tenggat
- [ ] Login dan sinkronisasi antarperangkat
- [ ] Ekspor laporan ke PDF, CSV, atau Excel
- [ ] Lampiran materi dan integrasi kalender

## Tim Pengembang

Tugas Besar Praktikum Pemrograman Berorientasi Objek, Semester Ganjil 2026<br>
Program Studi Teknik Informatika, Fakultas Teknik, **Universitas Mataram**

| Nama | NIM |
|---|---|
| Wimar Aryasmarta Prakasa | F1D02410026 |
| Lalu Taufik Dewo Bayuaji | F1D02410069 |
| Muhamad Syahril Qodrul Irpan | F1D02410016 |
| Ahmad Yadan Ulya Munaji | F1D02410100 |

**Dosen Pengampu:** Royana Afwani, S.T., M.T.<br>
**Asisten Pembimbing:** M. Rizki Juniardi
