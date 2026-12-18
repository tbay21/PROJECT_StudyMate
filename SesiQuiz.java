import java.time.LocalDate;
import java.time.LocalTime;

// Kelas turunan SesiBelajar khusus untuk sesi persiapan / pengerjaan quiz (inheritance & polymorphism)
public class SesiQuiz extends SesiBelajar {

    // Constructor kompatibel tanpa waktu tenggat (default 23:59)
    public SesiQuiz(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                    int durasiMenit, String catatanKhusus, String status) {
        super(idSesi, mataKuliah, topik, tanggalJadwal, durasiMenit, catatanKhusus, status);
    }

    // Constructor lengkap dengan waktu tenggat
    public SesiQuiz(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                    LocalTime waktuTenggat, int durasiMenit, String catatanKhusus, String status) {
        super(idSesi, mataKuliah, topik, tanggalJadwal, waktuTenggat, durasiMenit, catatanKhusus, status);
    }

    @Override
    public String getJenisSesi() {
        return JenisSesi.QUIZ.getKode();
    }

    // Beban belajar quiz dengan bobot 1.40 per jam (dibulatkan 2 angka desimal)
    @Override
    public double hitungBebanBelajar() {
        return Math.round((getDurasiMenit() / 60.0) * JenisSesi.QUIZ.getBobot() * 100.0) / 100.0;
    }

    @Override
    public String getLabelDetailKhusus() {
        return getCatatanKhusus().isEmpty() ? "Persiapan Quiz" : "Quiz: " + getCatatanKhusus();
    }
}
