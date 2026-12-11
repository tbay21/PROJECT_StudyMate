import java.time.LocalDate;

// Kelas turunan SesiBelajar khusus untuk sesi review ujian (inheritance)
public class SesiReviewUjian extends SesiBelajar {
    // Meneruskan seluruh data awal ke constructor superclass SesiBelajar
    public SesiReviewUjian(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                           int durasiMenit, String catatanKhusus, String status) {
        super(idSesi, mataKuliah, topik, tanggalJadwal, durasiMenit, catatanKhusus, status);
    }

    // Mengembalikan label jenis sesi REVIEW_UJIAN
    @Override
    public String getJenisSesi() {
        return "REVIEW_UJIAN";
    }

    // Menghitung beban belajar review ujian dengan bobot 1.5 per jam (polymorphism)
    @Override
    public double hitungBebanBelajar() {
        return Math.round((getDurasiMenit() / 60.0) * 1.5 * 100.0) / 100.0;
    }

    // Menampilkan detail target atau tingkat kesulitan ujian
    @Override
    public String getLabelDetailKhusus() {
        return getCatatanKhusus().isEmpty() ? "Review Ujian" : "Target/Kesulitan: " + getCatatanKhusus();
    }
}