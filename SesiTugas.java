import java.time.LocalDate;
import java.time.LocalTime;

// Kelas turunan SesiBelajar khusus untuk sesi pengerjaan tugas (inheritance & polymorphism)
public class SesiTugas extends SesiBelajar {

    // Constructor kompatibel tanpa waktu tenggat (default 23:59)
    public SesiTugas(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                     int durasiMenit, String catatanKhusus, String status) {
        super(idSesi, mataKuliah, topik, tanggalJadwal, durasiMenit, catatanKhusus, status);
    }

    // Constructor lengkap dengan waktu tenggat
    public SesiTugas(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                     LocalTime waktuTenggat, int durasiMenit, String catatanKhusus, String status) {
        super(idSesi, mataKuliah, topik, tanggalJadwal, waktuTenggat, durasiMenit, catatanKhusus, status);
    }

    @Override
    public String getJenisSesi() {
        return JenisSesi.TUGAS.getKode();
    }

    // Beban belajar tugas dengan bobot 1.35 per jam (dibulatkan 2 angka desimal)
    @Override
    public double hitungBebanBelajar() {
        return Math.round((getDurasiMenit() / 60.0) * JenisSesi.TUGAS.getBobot() * 100.0) / 100.0;
    }

    @Override
    public String getLabelDetailKhusus() {
        return getCatatanKhusus().isEmpty() ? "Pengerjaan Tugas" : "Tugas: " + getCatatanKhusus();
    }
}
