import java.time.LocalDate;
import java.time.LocalTime;

// Kelas turunan SesiBelajar khusus untuk sesi belajar teori (inheritance)
public class SesiTeori extends SesiBelajar {
    // Meneruskan seluruh data awal ke constructor superclass SesiBelajar (kompatibel tanpa waktu tenggat)
    public SesiTeori(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                     int durasiMenit, String catatanKhusus, String status) {
        super(idSesi, mataKuliah, topik, tanggalJadwal, durasiMenit, catatanKhusus, status);
    }

    // Constructor lengkap dengan waktu tenggat
    public SesiTeori(int idSesi, String mataKuliah, String topik, LocalDate tanggalJadwal,
                     LocalTime waktuTenggat, int durasiMenit, String catatanKhusus, String status) {
        super(idSesi, mataKuliah, topik, tanggalJadwal, waktuTenggat, durasiMenit, catatanKhusus, status);
    }

    // Mengembalikan label jenis sesi TEORI
    @Override
    public String getJenisSesi() {
        return JenisSesi.TEORI.getKode();
    }

    // Menghitung beban belajar teori dengan bobot 1.0 per jam, dibulatkan 2 angka desimal (polymorphism)
    @Override
    public double hitungBebanBelajar() {
        return Math.round((getDurasiMenit() / 60.0) * JenisSesi.TEORI.getBobot() * 100.0) / 100.0;
    }

    // Menampilkan detail catatan khusus untuk sesi teori
    @Override
    public String getLabelDetailKhusus() {
        return getCatatanKhusus().isEmpty() ? "Materi Teori" : "Teori: " + getCatatanKhusus();
    }
}