import java.time.LocalDate;

// Kelas turunan SesiBelajar khusus untuk sesi praktikum (inheritance)
public class SesiPraktikum extends SesiBelajar {
    // Meneruskan seluruh data awal ke constructor superclass SesiBelajar
    public SesiPraktikum(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                         int durasiMenit, String catatanKhusus, String status) {
        super(idSesi, mataKuliah, topik, tanggalJadwal, durasiMenit, catatanKhusus, status);
    }

    // Mengembalikan label jenis sesi PRAKTIKUM
    @Override
    public String getJenisSesi() {
        return "PRAKTIKUM";
    }

    // Menghitung beban belajar praktikum dengan bobot 1.25 per jam karena ada persiapan/eksekusi (polymorphism)
    @Override
    public double hitungBebanBelajar() {
        return Math.round((getDurasiMenit() / 60.0) * 1.25 * 100.0) / 100.0;
    }

    // Menampilkan detail alat/lingkungan praktikum
    @Override
    public String getLabelDetailKhusus() {
        return getCatatanKhusus().isEmpty() ? "Persiapan & Praktik" : "Alat/Lab: " + getCatatanKhusus();
    }
}