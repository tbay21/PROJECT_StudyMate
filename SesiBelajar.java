import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

// Abstract class sebagai kerangka induk semua jenis sesi belajar dan mengimplementasi DapatDipantau
public abstract class SesiBelajar implements DapatDipantau {
    // Waktu tenggat bawaan jika data lama hanya menyimpan tanggal (YYYY-MM-DD)
    public static final LocalTime WAKTU_TENGGAT_DEFAULT = LocalTime.of(23, 59);

    // Atribut dasar yang dimiliki semua sesi belajar (encapsulation dengan private + getter/setter)
    private int idSesi;
    private String mataKuliah;
    private String topik;
    private LocalDate tanggalJadwal;
    private LocalTime waktuTenggat;
    private int durasiMenit;
    private String catatanKhusus;
    private String status;

    // Constructor kompatibel (tanpa waktu tenggat -> default 23:59)
    public SesiBelajar(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                       int durasiMenit, String catatanKhusus, String status) {
        this(idSesi, mataKuliah, topik, tanggalJadwal, WAKTU_TENGGAT_DEFAULT, durasiMenit, catatanKhusus, status);
    }

    // Constructor lengkap untuk menginisialisasi data sesi beserta waktu tenggat & validasi setter
    public SesiBelajar(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                       LocalTime waktuTenggat, int durasiMenit, String catatanKhusus, String status) {
        setIdSesi(idSesi);
        setMataKuliah(mataKuliah);
        setTopik(topik);
        setTanggalJadwal(tanggalJadwal);
        setWaktuTenggat(waktuTenggat);
        setDurasiMenit(durasiMenit);
        setCatatanKhusus(catatanKhusus);
        setStatus(status);
    }

    // Mengambil ID sesi dari database
    public int getIdSesi() {
        return idSesi;
    }

    // Mengatur ID sesi
    public void setIdSesi(int idSesi) {
        this.idSesi = idSesi;
    }

    // Mengambil nama mata kuliah
    public String getMataKuliah() {
        return mataKuliah;
    }

    // Mengatur nama mata kuliah dan menolak nilai kosong
    public void setMataKuliah(String mataKuliah) {
        if (mataKuliah == null || mataKuliah.trim().isEmpty()) {
            throw new IllegalArgumentException("Mata kuliah tidak boleh kosong.");
        }
        this.mataKuliah = mataKuliah.trim();
    }

    // Mengambil topik belajar
    public String getTopik() {
        return topik;
    }

    // Mengatur topik belajar dan menolak nilai kosong
    public void setTopik(String topik) {
        if (topik == null || topik.trim().isEmpty()) {
            throw new IllegalArgumentException("Topik tidak boleh kosong.");
        }
        this.topik = topik.trim();
    }

    // Mengambil tanggal jadwal sesi
    public LocalDate getTanggalJadwal() {
        return tanggalJadwal;
    }

    // Mengatur tanggal jadwal dan menolak nilai null
    public void setTanggalJadwal(LocalDate tanggalJadwal) {
        if (tanggalJadwal == null) {
            throw new IllegalArgumentException("Tanggal jadwal tidak boleh kosong.");
        }
        this.tanggalJadwal = tanggalJadwal;
    }

    // Mengambil jam & menit tenggat sesi
    public LocalTime getWaktuTenggat() {
        return (waktuTenggat != null) ? waktuTenggat : WAKTU_TENGGAT_DEFAULT;
    }

    // Mengatur waktu tenggat (jika null otomatis memakai bawaan 23:59)
    public void setWaktuTenggat(LocalTime waktuTenggat) {
        this.waktuTenggat = (waktuTenggat != null) ? waktuTenggat.withNano(0) : WAKTU_TENGGAT_DEFAULT;
    }

    // Menggabungkan tanggal jadwal dan waktu tenggat menjadi LocalDateTime target
    public LocalDateTime getTenggatWaktu() {
        return LocalDateTime.of(tanggalJadwal, getWaktuTenggat());
    }

    // Mengambil enum JenisSesi sesuai nilai jenis sesi subclass
    public JenisSesi getJenisSesiEnum() {
        return JenisSesi.fromDatabase(getJenisSesi());
    }

    // Mengambil durasi belajar dalam satuan menit
    public int getDurasiMenit() {
        return durasiMenit;
    }

    // Mengatur durasi belajar dan memastikan nilainya lebih dari 0 menit
    public void setDurasiMenit(int durasiMenit) {
        if (durasiMenit <= 0) {
            throw new IllegalArgumentException("Durasi harus lebih dari 0 menit.");
        }
        this.durasiMenit = durasiMenit;
    }

    // Mengambil catatan/detail khusus sesi
    public String getCatatanKhusus() {
        return catatanKhusus;
    }

    // Mengatur catatan khusus; jika null diubah menjadi string kosong agar aman
    public void setCatatanKhusus(String catatanKhusus) {
        this.catatanKhusus = (catatanKhusus == null) ? "" : catatanKhusus.trim();
    }

    // Mengambil status sesi (BELUM atau SELESAI)
    public String getStatus() {
        return status;
    }

    // Mengatur dan memvalidasi status sesi agar hanya menerima BELUM atau SELESAI
    public void setStatus(String status) {
        if (!"BELUM".equalsIgnoreCase(status) && !"SELESAI".equalsIgnoreCase(status)) {
            throw new IllegalArgumentException("Status harus BELUM atau SELESAI.");
        }
        this.status = status.toUpperCase();
    }

    // Mengecek apakah sesi belum selesai namun tenggat waktunya sudah lewat dari sekarang
    public boolean isTerlambat() {
        return isTerlambat(LocalDateTime.now());
    }

    // Mengecek keterlambatan terhadap waktu acuan tertentu (untuk evaluasi timer realtime & pengujian)
    public boolean isTerlambat(LocalDateTime acuan) {
        LocalDateTime waktuAcuan = (acuan != null) ? acuan : LocalDateTime.now();
        return !isSelesai() && waktuAcuan.isAfter(getTenggatWaktu());
    }

    // Implementasi method dari interface DapatDipantau untuk menandai selesai
    @Override
    public void tandaiSelesai() {
        this.status = "SELESAI";
    }

    // Implementasi method dari interface DapatDipantau untuk mengembalikan ke status belum selesai
    @Override
    public void tandaiBelumSelesai() {
        this.status = "BELUM";
    }

    // Implementasi method dari interface DapatDipantau untuk cek status selesai
    @Override
    public boolean isSelesai() {
        return "SELESAI".equalsIgnoreCase(status);
    }

    // Implementasi method dari interface DapatDipantau untuk menampilkan status lengkap
    @Override
    public String getRingkasanStatus() {
        if (isSelesai()) {
            return "SELESAI";
        }
        return isTerlambat() ? "BELUM (TERLAMBAT)" : "BELUM";
    }

    // Method abstract: wajib di-override tiap kelas turunan untuk mengembalikan jenis sesi
    public abstract String getJenisSesi();

    // Method abstract: wajib di-override tiap kelas turunan untuk menghitung beban belajar (polymorphism)
    public abstract double hitungBebanBelajar();

    // Method abstract: wajib di-override untuk format label detail khusus tiap jenis sesi
    public abstract String getLabelDetailKhusus();
}