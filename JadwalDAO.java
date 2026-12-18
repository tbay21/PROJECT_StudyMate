import java.sql.Connection; // Mengimpor Connection untuk koneksi database
import java.sql.Date; // Mengimpor java.sql.Date untuk konversi tanggal JDBC
import java.sql.PreparedStatement; // Mengimpor PreparedStatement agar query aman dari SQL injection
import java.sql.ResultSet; // Mengimpor ResultSet untuk membaca hasil query SELECT
import java.sql.ResultSetMetaData; // Mengimpor ResultSetMetaData untuk pengecekan kolom secara aman
import java.sql.SQLException; // Mengimpor SQLException untuk penanganan kesalahan SQL
import java.sql.Statement; // Mengimpor Statement untuk migrasi skema opsional yang aman
import java.time.LocalDate; // Mengimpor LocalDate untuk tanggal di lapisan model Java
import java.time.LocalTime; // Mengimpor LocalTime untuk jam/menit tenggat sesi
import java.util.ArrayList; // Mengimpor ArrayList sebagai implementasi List dinamis
import java.util.LinkedHashMap; // Mengimpor LinkedHashMap untuk metadata kolom tabel
import java.util.LinkedHashSet; // Mengimpor LinkedHashSet untuk menjaga urutan nilai ENUM lama + baru
import java.util.List; // Mengimpor interface List
import java.util.Locale; // Mengimpor Locale untuk normalisasi teks konsisten
import java.util.Map; // Mengimpor Map
import java.util.Set; // Mengimpor Set
import java.util.regex.Matcher; // Mengimpor Matcher untuk membaca nilai ENUM MySQL
import java.util.regex.Pattern; // Mengimpor Pattern untuk parsing definisi ENUM MySQL

// Kelas DAO yang menangani seluruh operasi CRUD ke tabel sesi_belajar di MySQL
public class JadwalDAO {

    private static final Object LOCK_SKEMA = new Object();
    private static volatile boolean skemaSudahDiperiksa = false;
    private static volatile boolean kolomWaktuTenggatAda = true;
    private static final Pattern POLA_NILAI_ENUM = Pattern.compile("'((?:''|[^'])*)'");

    // Memastikan tabel sesi_belajar mendukung kolom waktu_tenggat dan ENUM TUGAS/QUIZ tanpa merusak data lama
    private void pastikanSkemaKompatibel(Connection conn) {
        if (skemaSudahDiperiksa) {
            return;
        }
        synchronized (LOCK_SKEMA) {
            if (skemaSudahDiperiksa) {
                return;
            }
            Map<String, String> infoKolom = new LinkedHashMap<>();
            String sqlMeta = "SELECT COLUMN_NAME, COLUMN_TYPE FROM INFORMATION_SCHEMA.COLUMNS "
                    + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sesi_belajar'";

            try (PreparedStatement ps = conn.prepareStatement(sqlMeta);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String nama = rs.getString("COLUMN_NAME");
                    String tipe = rs.getString("COLUMN_TYPE");
                    if (nama != null) {
                        infoKolom.put(nama.toLowerCase(Locale.ROOT), tipe == null ? "" : tipe);
                    }
                }
            } catch (SQLException ex) {
                // Jika metadata tidak dapat diakses, lanjutkan dengan pemeriksaan defensif saat query
                kolomWaktuTenggatAda = false;
                skemaSudahDiperiksa = true;
                return;
            }

            if (infoKolom.isEmpty()) {
                // Tabel belum ditemukan; biarkan operasi utama melaporkan error SQL yang jelas
                return;
            }

            // 1. Pastikan kolom waktu_tenggat tersedia (default 23:59:00 untuk data lama)
            if (infoKolom.containsKey("waktu_tenggat")) {
                kolomWaktuTenggatAda = true;
            } else {
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate(
                            "ALTER TABLE `sesi_belajar` "
                            + "ADD COLUMN `waktu_tenggat` TIME NOT NULL DEFAULT '23:59:00' AFTER `tanggal_jadwal`"
                    );
                    kolomWaktuTenggatAda = true;
                } catch (SQLException ex) {
                    // Fallback aman jika user DB tidak memiliki hak ALTER: tetap jalan menggunakan 23:59 default
                    kolomWaktuTenggatAda = false;
                }
            }

            // 2. Pastikan ENUM jenis_sesi mencakup TUGAS dan QUIZ sambil tetap mempertahankan nilai lama
            String tipeJenis = infoKolom.get("jenis_sesi");
            if (tipeJenis != null && tipeJenis.toLowerCase(Locale.ROOT).startsWith("enum(")) {
                Set<String> nilaiEnum = ekstrakNilaiEnum(tipeJenis);
                boolean perluAlter = !nilaiEnum.contains(JenisSesi.TUGAS.getKode())
                        || !nilaiEnum.contains(JenisSesi.QUIZ.getKode());
                if (perluAlter) {
                    for (JenisSesi js : JenisSesi.values()) {
                        nilaiEnum.add(js.getKode());
                    }
                    StringBuilder alterSql = new StringBuilder(
                            "ALTER TABLE `sesi_belajar` MODIFY COLUMN `jenis_sesi` ENUM("
                    );
                    int idx = 0;
                    for (String val : nilaiEnum) {
                        if (idx > 0) {
                            alterSql.append(",");
                        }
                        alterSql.append("'").append(val.replace("'", "''")).append("'");
                        idx++;
                    }
                    alterSql.append(") NOT NULL");
                    try (Statement st = conn.createStatement()) {
                        st.executeUpdate(alterSql.toString());
                    } catch (SQLException ignored) {
                        // Jika hak ALTER dibatasi, pengguna dapat menjalankan skrip migrasi di studymate_db.sql
                    }
                }
            }

            skemaSudahDiperiksa = true;
        }
    }

    private Set<String> ekstrakNilaiEnum(String columnType) {
        Set<String> hasil = new LinkedHashSet<>();
        Matcher matcher = POLA_NILAI_ENUM.matcher(columnType);
        while (matcher.find()) {
            String raw = matcher.group(1).replace("''", "'");
            if (!raw.isEmpty()) {
                hasil.add(raw);
            }
        }
        return hasil;
    }

    // Mengambil daftar sesi belajar dari database berdasarkan filter opsional
    public List<SesiBelajar> ambilSemuaSesi(String filterJenis, String filterStatus, String keyword) throws SQLException {
        List<SesiBelajar> daftarSesi = new ArrayList<>(); // Menyiapkan list kosong untuk menampung hasil query

        // Menggunakan try-with-resources agar Connection, PreparedStatement, dan ResultSet otomatis tertutup
        try (Connection conn = KoneksiDB.getConnection()) {
            pastikanSkemaKompatibel(conn);

            StringBuilder sql = new StringBuilder("SELECT * FROM sesi_belajar WHERE 1=1"); // Query dasar
            List<Object> params = new ArrayList<>(); // Menyimpan nilai parameter tanda tanya (?) secara berurutan

            // Menambahkan filter jenis sesi jika bukan "SEMUA" dan tidak kosong
            if (filterJenis != null && !filterJenis.trim().isEmpty() && !"SEMUA".equalsIgnoreCase(filterJenis.trim())) {
                sql.append(" AND jenis_sesi = ?"); // Filter kolom jenis_sesi
                params.add(filterJenis.trim().toUpperCase(Locale.ROOT)); // Nilai jenis sesi
            }

            // Menambahkan filter status jika bukan "SEMUA" dan tidak kosong
            if (filterStatus != null && !filterStatus.trim().isEmpty() && !"SEMUA".equalsIgnoreCase(filterStatus.trim())) {
                sql.append(" AND status = ?"); // Filter kolom status
                params.add(filterStatus.trim().toUpperCase(Locale.ROOT)); // Nilai status
            }

            // Menambahkan pencarian kata kunci pada mata_kuliah atau topik jika diisi
            if (keyword != null && !keyword.trim().isEmpty()) {
                sql.append(" AND (mata_kuliah LIKE ? OR topik LIKE ?)"); // Pencocokan sebagian teks
                String pola = "%" + keyword.trim() + "%";
                params.add(pola);
                params.add(pola);
            }

            // Mengurutkan jadwal berdasarkan tanggal & waktu tenggat terdekat lalu ID sesi
            if (kolomWaktuTenggatAda) {
                sql.append(" ORDER BY tanggal_jadwal ASC, waktu_tenggat ASC, id_sesi ASC");
            } else {
                sql.append(" ORDER BY tanggal_jadwal ASC, id_sesi ASC");
            }

            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i)); // Indeks parameter JDBC dimulai dari 1
                }

                try (ResultSet rs = ps.executeQuery()) {
                    boolean adaKolomWaktu = cekKolomAda(rs.getMetaData(), "waktu_tenggat");
                    while (rs.next()) {
                        SesiBelajar sesi = mapRowKeObjek(rs, adaKolomWaktu);
                        if (sesi != null) {
                            daftarSesi.add(sesi);
                        }
                    }
                }
            }
        }
        return daftarSesi; // Mengembalikan seluruh data sesi yang ditemukan
    }

    // Menambahkan data sesi belajar baru ke tabel sesi_belajar
    public boolean tambahSesi(SesiBelajar sesi) throws SQLException {
        try (Connection conn = KoneksiDB.getConnection()) {
            pastikanSkemaKompatibel(conn);

            if (kolomWaktuTenggatAda) {
                String sql = "INSERT INTO sesi_belajar (mata_kuliah, topik, jenis_sesi, tanggal_jadwal, waktu_tenggat, durasi_menit, catatan_khusus, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, sesi.getMataKuliah());
                    ps.setString(2, sesi.getTopik());
                    ps.setString(3, sesi.getJenisSesi());
                    ps.setDate(4, Date.valueOf(sesi.getTanggalJadwal()));
                    ps.setString(5, sesi.getWaktuTenggat().format(WaktuTenggatUtil.FORMAT_SQL_TIME));
                    ps.setInt(6, sesi.getDurasiMenit());
                    ps.setString(7, sesi.getCatatanKhusus());
                    ps.setString(8, sesi.getStatus());
                    return ps.executeUpdate() > 0;
                }
            } else {
                String sql = "INSERT INTO sesi_belajar (mata_kuliah, topik, jenis_sesi, tanggal_jadwal, durasi_menit, catatan_khusus, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, sesi.getMataKuliah());
                    ps.setString(2, sesi.getTopik());
                    ps.setString(3, sesi.getJenisSesi());
                    ps.setDate(4, Date.valueOf(sesi.getTanggalJadwal()));
                    ps.setInt(5, sesi.getDurasiMenit());
                    ps.setString(6, sesi.getCatatanKhusus());
                    ps.setString(7, sesi.getStatus());
                    return ps.executeUpdate() > 0;
                }
            }
        }
    }

    // Memperbarui data sesi belajar yang sudah ada berdasarkan id_sesi
    public boolean updateSesi(SesiBelajar sesi) throws SQLException {
        try (Connection conn = KoneksiDB.getConnection()) {
            pastikanSkemaKompatibel(conn);

            if (kolomWaktuTenggatAda) {
                String sql = "UPDATE sesi_belajar SET mata_kuliah = ?, topik = ?, jenis_sesi = ?, tanggal_jadwal = ?, "
                        + "waktu_tenggat = ?, durasi_menit = ?, catatan_khusus = ?, status = ? WHERE id_sesi = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, sesi.getMataKuliah());
                    ps.setString(2, sesi.getTopik());
                    ps.setString(3, sesi.getJenisSesi());
                    ps.setDate(4, Date.valueOf(sesi.getTanggalJadwal()));
                    ps.setString(5, sesi.getWaktuTenggat().format(WaktuTenggatUtil.FORMAT_SQL_TIME));
                    ps.setInt(6, sesi.getDurasiMenit());
                    ps.setString(7, sesi.getCatatanKhusus());
                    ps.setString(8, sesi.getStatus());
                    ps.setInt(9, sesi.getIdSesi());
                    return ps.executeUpdate() > 0;
                }
            } else {
                String sql = "UPDATE sesi_belajar SET mata_kuliah = ?, topik = ?, jenis_sesi = ?, tanggal_jadwal = ?, "
                        + "durasi_menit = ?, catatan_khusus = ?, status = ? WHERE id_sesi = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, sesi.getMataKuliah());
                    ps.setString(2, sesi.getTopik());
                    ps.setString(3, sesi.getJenisSesi());
                    ps.setDate(4, Date.valueOf(sesi.getTanggalJadwal()));
                    ps.setInt(5, sesi.getDurasiMenit());
                    ps.setString(6, sesi.getCatatanKhusus());
                    ps.setString(7, sesi.getStatus());
                    ps.setInt(8, sesi.getIdSesi());
                    return ps.executeUpdate() > 0;
                }
            }
        }
    }

    // Mengubah status progres (BELUM / SELESAI) pada satu sesi berdasarkan id_sesi
    public boolean updateStatusSesi(int idSesi, String statusBaru) throws SQLException {
        String sql = "UPDATE sesi_belajar SET status = ? WHERE id_sesi = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, statusBaru.toUpperCase(Locale.ROOT)); // Mengisi status baru (BELUM atau SELESAI)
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

    private boolean cekKolomAda(ResultSetMetaData meta, String namaKolom) throws SQLException {
        int jumlah = meta.getColumnCount();
        for (int i = 1; i <= jumlah; i++) {
            if (namaKolom.equalsIgnoreCase(meta.getColumnLabel(i))
                    || namaKolom.equalsIgnoreCase(meta.getColumnName(i))) {
                return true;
            }
        }
        return false;
    }

    // Method pembantu untuk memetakan 1 baris ResultSet menjadi objek turunan SesiBelajar yang sesuai
    private SesiBelajar mapRowKeObjek(ResultSet rs, boolean adaKolomWaktu) throws SQLException {
        int idSesi = rs.getInt("id_sesi");
        String mataKuliah = rs.getString("mata_kuliah");
        String topik = rs.getString("topik");
        String jenisSesi = rs.getString("jenis_sesi");
        Date sqlDate = rs.getDate("tanggal_jadwal");
        LocalDate tanggalJadwal = (sqlDate != null) ? sqlDate.toLocalDate() : LocalDate.now();
        LocalTime waktuTenggat = SesiBelajar.WAKTU_TENGGAT_DEFAULT;
        if (adaKolomWaktu) {
            waktuTenggat = WaktuTenggatUtil.parseWaktuTenggatAman(rs.getString("waktu_tenggat"));
        }
        int durasiMenit = rs.getInt("durasi_menit");
        String catatanKhusus = rs.getString("catatan_khusus");
        String status = rs.getString("status");

        // Instansiasi subclass berbeda sesuai jenis_sesi dengan kompatibilitas nilai lama DB (polymorphism)
        return JenisSesi.buatObjekSesi(
                idSesi, mataKuliah, topik, jenisSesi, tanggalJadwal, waktuTenggat, durasiMenit, catatanKhusus, status
        );
    }
}
