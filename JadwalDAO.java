import java.sql.Connection; // Mengimpor Connection untuk koneksi database
import java.sql.Date; // Mengimpor java.sql.Date untuk konversi tanggal JDBC
import java.sql.PreparedStatement; // Mengimpor PreparedStatement agar query aman dari SQL injection
import java.sql.ResultSet; // Mengimpor ResultSet untuk membaca hasil query SELECT
import java.sql.SQLException; // Mengimpor SQLException untuk penanganan kesalahan SQL
import java.time.LocalDate; // Mengimpor LocalDate untuk tanggal di lapisan model Java
import java.util.ArrayList; // Mengimpor ArrayList sebagai implementasi List dinamis
import java.util.List; // Mengimpor interface List

// Kelas DAO yang menangani seluruh operasi CRUD ke tabel sesi_belajar di MySQL
public class JadwalDAO {

    // Mengambil daftar sesi belajar dari database berdasarkan filter opsional
    public List<SesiBelajar> ambilSemuaSesi(String filterJenis, String filterStatus, String keyword) throws SQLException {
        List<SesiBelajar> daftarSesi = new ArrayList<>(); // Menyiapkan list kosong untuk menampung hasil query
        StringBuilder sql = new StringBuilder("SELECT * FROM sesi_belajar WHERE 1=1"); // Query dasar yang mudah ditambah kondisi filter
        List<Object> params = new ArrayList<>(); // Menyimpan nilai parameter tanda tanya (?) secara berurutan

        // Menambahkan filter jenis sesi jika bukan "SEMUA" dan tidak kosong
        if (filterJenis != null && !filterJenis.trim().isEmpty() && !"SEMUA".equalsIgnoreCase(filterJenis.trim())) {
            sql.append(" AND jenis_sesi = ?"); // Filter kolom jenis_sesi
            params.add(filterJenis.trim().toUpperCase()); // Menambahkan nilai jenis sesi ke daftar parameter
        }

        // Menambahkan filter status jika bukan "SEMUA" dan tidak kosong
        if (filterStatus != null && !filterStatus.trim().isEmpty() && !"SEMUA".equalsIgnoreCase(filterStatus.trim())) {
            sql.append(" AND status = ?"); // Filter kolom status
            params.add(filterStatus.trim().toUpperCase()); // Menambahkan nilai status ke daftar parameter
        }

        // Menambahkan pencarian kata kunci pada mata_kuliah atau topik jika diisi
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (mata_kuliah LIKE ? OR topik LIKE ?)"); // Mencocokkan sebagian teks mata kuliah atau topik
            String pola = "%" + keyword.trim() + "%"; // Wildcard % untuk pencarian substring
            params.add(pola); // Parameter pertama untuk mata_kuliah
            params.add(pola); // Parameter kedua untuk topik
        }

        // Mengurutkan jadwal berdasarkan tanggal terdekat lalu ID sesi
        sql.append(" ORDER BY tanggal_jadwal ASC, id_sesi ASC");

        // Menggunakan try-with-resources agar Connection, PreparedStatement, dan ResultSet otomatis tertutup
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            // Mengisi setiap placeholder (?) dengan parameter yang sudah dikumpulkan
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i)); // Indeks parameter JDBC dimulai dari 1
            }

            // Mengeksekusi query SELECT dan membaca hasilnya baris demi baris
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SesiBelajar sesi = mapRowKeObjek(rs); // Mengubah baris tabel menjadi objek turunan SesiBelajar (polymorphism)
                    if (sesi != null) {
                        daftarSesi.add(sesi); // Memasukkan objek ke dalam list hasil
                    }
                }
            }
        }
        return daftarSesi; // Mengembalikan seluruh data sesi yang ditemukan
    }

    // Menambahkan data sesi belajar baru ke tabel sesi_belajar
    public boolean tambahSesi(SesiBelajar sesi) throws SQLException {
        String sql = "INSERT INTO sesi_belajar (mata_kuliah, topik, jenis_sesi, tanggal_jadwal, durasi_menit, catatan_khusus, status) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, sesi.getMataKuliah()); // Mengisi kolom mata_kuliah
            ps.setString(2, sesi.getTopik()); // Mengisi kolom topik
            ps.setString(3, sesi.getJenisSesi()); // Mengisi kolom jenis_sesi (TEORI / PRAKTIKUM / REVIEW_UJIAN)
            ps.setDate(4, Date.valueOf(sesi.getTanggalJadwal())); // Mengonversi LocalDate ke java.sql.Date
            ps.setInt(5, sesi.getDurasiMenit()); // Mengisi kolom durasi_menit
            ps.setString(6, sesi.getCatatanKhusus()); // Mengisi kolom catatan_khusus
            ps.setString(7, sesi.getStatus()); // Mengisi kolom status (BELUM / SELESAI)

            return ps.executeUpdate() > 0; // Mengembalikan true jika minimal 1 baris berhasil ditambahkan
        }
    }

    // Memperbarui data sesi belajar yang sudah ada berdasarkan id_sesi
    public boolean updateSesi(SesiBelajar sesi) throws SQLException {
        String sql = "UPDATE sesi_belajar SET mata_kuliah = ?, topik = ?, jenis_sesi = ?, tanggal_jadwal = ?, durasi_menit = ?, catatan_khusus = ?, status = ? WHERE id_sesi = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, sesi.getMataKuliah()); // Memperbarui mata_kuliah
            ps.setString(2, sesi.getTopik()); // Memperbarui topik
            ps.setString(3, sesi.getJenisSesi()); // Memperbarui jenis_sesi
            ps.setDate(4, Date.valueOf(sesi.getTanggalJadwal())); // Memperbarui tanggal_jadwal
            ps.setInt(5, sesi.getDurasiMenit()); // Memperbarui durasi_menit
            ps.setString(6, sesi.getCatatanKhusus()); // Memperbarui catatan_khusus
            ps.setString(7, sesi.getStatus()); // Memperbarui status
            ps.setInt(8, sesi.getIdSesi()); // Menentukan baris mana yang diubah berdasarkan id_sesi

            return ps.executeUpdate() > 0; // Mengembalikan true jika data berhasil di-update
        }
    }

    // Mengubah status progres (BELUM / SELESAI) pada satu sesi berdasarkan id_sesi
    public boolean updateStatusSesi(int idSesi, String statusBaru) throws SQLException {
        String sql = "UPDATE sesi_belajar SET status = ? WHERE id_sesi = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, statusBaru.toUpperCase()); // Mengisi status baru (BELUM atau SELESAI)
            ps.setInt(2, idSesi); // Menentukan id_sesi target

            return ps.executeUpdate() > 0; // Mengembalikan true jika status berhasil diubah
        }
    }

    // Menghapus satu sesi belajar dari database berdasarkan id_sesi
    public boolean hapusSesi(int idSesi) throws SQLException {
        String sql = "DELETE FROM sesi_belajar WHERE id_sesi = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idSesi); // Mengisi id_sesi yang akan dihapus
            return ps.executeUpdate() > 0; // Mengembalikan true jika data berhasil dihapus
        }
    }

    // Method pembantu untuk memetakan 1 baris ResultSet menjadi objek turunan SesiBelajar yang sesuai
    private SesiBelajar mapRowKeObjek(ResultSet rs) throws SQLException {
        int idSesi = rs.getInt("id_sesi"); // Mengambil id_sesi
        String mataKuliah = rs.getString("mata_kuliah"); // Mengambil mata_kuliah
        String topik = rs.getString("topik"); // Mengambil topik
        String jenisSesi = rs.getString("jenis_sesi"); // Mengambil jenis_sesi
        LocalDate tanggalJadwal = rs.getDate("tanggal_jadwal").toLocalDate(); // Mengonversi sql.Date ke LocalDate
        int durasiMenit = rs.getInt("durasi_menit"); // Mengambil durasi_menit
        String catatanKhusus = rs.getString("catatan_khusus"); // Mengambil catatan_khusus
        String status = rs.getString("status"); // Mengambil status

        // Instansiasi subclass berbeda sesuai jenis_sesi (contoh penerapan polymorphism)
        switch (jenisSesi.toUpperCase()) {
            case "PRAKTIKUM":
                return new SesiPraktikum(idSesi, mataKuliah, topik, tanggalJadwal, durasiMenit, catatanKhusus, status);
            case "REVIEW_UJIAN":
                return new SesiReviewUjian(idSesi, mataKuliah, topik, tanggalJadwal, durasiMenit, catatanKhusus, status);
            case "TEORI":
            default:
                return new SesiTeori(idSesi, mataKuliah, topik, tanggalJadwal, durasiMenit, catatanKhusus, status);
        }
    }
}