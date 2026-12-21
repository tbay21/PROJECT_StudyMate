import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

// Abstract class induk semua jenis sesi belajar yang mengimplementasi DapatDipantau
public abstract class SesiBelajar implements DapatDipantau {
    public static final LocalTime WAKTU_TENGGAT_DEFAULT = LocalTime.of(23, 59);

    private int idSesi;
    private String mataKuliah;
    private String topik;
    private LocalDate tanggalJadwal;
    private LocalTime waktuTenggat;
    private int durasiMenit;
    private String catatanKhusus;
    private String status;

    public SesiBelajar(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                       int durasiMenit, String catatanKhusus, String status) {
        this(idSesi, mataKuliah, topik, tanggalJadwal, WAKTU_TENGGAT_DEFAULT, durasiMenit, catatanKhusus, status);
    }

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

    public int getIdSesi() { return idSesi; }
    public void setIdSesi(int idSesi) { this.idSesi = idSesi; }

    public String getMataKuliah() { return mataKuliah; }
    public void setMataKuliah(String mataKuliah) {
        if (mataKuliah == null || mataKuliah.trim().isEmpty()) {
            throw new IllegalArgumentException("Mata kuliah tidak boleh kosong.");
        }
        this.mataKuliah = mataKuliah.trim();
    }

    public String getTopik() { return topik; }
    public void setTopik(String topik) {
        if (topik == null || topik.trim().isEmpty()) {
            throw new IllegalArgumentException("Topik tidak boleh kosong.");
        }
        this.topik = topik.trim();
    }

    public LocalDate getTanggalJadwal() { return tanggalJadwal; }
    public void setTanggalJadwal(LocalDate tanggalJadwal) {
        if (tanggalJadwal == null) {
            throw new IllegalArgumentException("Tanggal jadwal tidak boleh kosong.");
        }
        this.tanggalJadwal = tanggalJadwal;
    }

    public LocalTime getWaktuTenggat() { return (waktuTenggat != null) ? waktuTenggat : WAKTU_TENGGAT_DEFAULT; }
    public void setWaktuTenggat(LocalTime waktuTenggat) {
        this.waktuTenggat = (waktuTenggat != null) ? waktuTenggat.withNano(0) : WAKTU_TENGGAT_DEFAULT;
    }

    public LocalDateTime getTenggatWaktu() { return LocalDateTime.of(tanggalJadwal, getWaktuTenggat()); }
    public JenisSesi getJenisSesiEnum() { return JenisSesi.fromDatabase(getJenisSesi()); }

    public int getDurasiMenit() { return durasiMenit; }
    public void setDurasiMenit(int durasiMenit) {
        if (durasiMenit <= 0) {
            throw new IllegalArgumentException("Durasi harus lebih dari 0 menit.");
        }
        this.durasiMenit = durasiMenit;
    }

    public String getCatatanKhusus() { return catatanKhusus; }
    public void setCatatanKhusus(String catatanKhusus) {
        this.catatanKhusus = (catatanKhusus == null) ? "" : catatanKhusus.trim();
    }

    public String getStatus() { return status; }
    public void setStatus(String status) {
        if (!"BELUM".equalsIgnoreCase(status) && !"SELESAI".equalsIgnoreCase(status)) {
            throw new IllegalArgumentException("Status harus BELUM atau SELESAI.");
        }
        this.status = status.toUpperCase();
    }

    public boolean isTerlambat() { return isTerlambat(LocalDateTime.now()); }
    public boolean isTerlambat(LocalDateTime acuan) {
        return !isSelesai() && ((acuan != null) ? acuan : LocalDateTime.now()).isAfter(getTenggatWaktu());
    }

    @Override public void tandaiSelesai() { this.status = "SELESAI"; }
    @Override public void tandaiBelumSelesai() { this.status = "BELUM"; }
    @Override public boolean isSelesai() { return "SELESAI".equalsIgnoreCase(status); }

    @Override
    public String getRingkasanStatus() {
        return isSelesai() ? "SELESAI" : (isTerlambat() ? "BELUM (TERLAMBAT)" : "BELUM");
    }

    public abstract String getJenisSesi();
    public abstract double hitungBebanBelajar();
    public abstract String getLabelDetailKhusus();
}
