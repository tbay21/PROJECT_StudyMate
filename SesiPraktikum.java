import java.time.LocalDate;
import java.time.LocalTime;

// Kelas turunan SesiBelajar khusus untuk sesi praktikum (inheritance)
public class SesiPraktikum extends SesiBelajar {
    // Meneruskan seluruh data awal ke constructor superclass SesiBelajar (kompatibel tanpa waktu tenggat)
    public SesiPraktikum(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                         int durasiMenit, String catatanKhusus, String status) {
        super(idSesi, mataKuliah, topik, tanggalJadwal, durasiMenit, catatanKhusus, status);
    }

    // Constructor lengkap dengan waktu tenggat
    public SesiPraktikum(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                         LocalTime waktuTenggat, int durasiMenit, String catatanKhusus, String status) {
        super(idSesi, mataKuliah, topik, tanggalJadwal, waktuTenggat, durasiMenit, catatanKhusus, status);
    }

    // Mengembalikan label jenis sesi PRAKTIKUM
    @Override
    public String getJenisSesi() {
        return JenisSesi.PRAKTIKUM.getKode();
    }

    // Menghitung beban belajar praktikum dengan bobot 1.25 per jam karena ada persiapan/eksekusi (polymorphism)
    @Override
    public double hitungBebanBelajar() {
        return Math.round((getDurasiMenit() / 60.0) * JenisSesi.PRAKTIKUM.getBobot() * 100.0) / 100.0;
    }

    // Menampilkan detail alat/lingkungan praktikum
    @Override
    public String getLabelDetailKhusus() {
        return getCatatanKhusus().isEmpty() ? "Persiapan & Praktik" : "Alat/Lab: " + getCatatanKhusus();
    }
}