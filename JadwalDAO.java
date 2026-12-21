import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// DAO untuk operasi CRUD ke tabel sesi_belajar di MySQL
public class JadwalDAO {

    private static final Object LOCK_SKEMA = new Object();
    private static volatile boolean skemaSudahDiperiksa = false;
    private static volatile boolean kolomWaktuTenggatAda = true;
    private static final Pattern POLA_NILAI_ENUM = Pattern.compile("'((?:''|[^'])*)'");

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
                kolomWaktuTenggatAda = false;
                skemaSudahDiperiksa = true;
                return;
            }

            if (infoKolom.isEmpty()) {
                return;
            }

            if (infoKolom.containsKey("waktu_tenggat")) {
                kolomWaktuTenggatAda = true;
            } else {
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate(
                            "ALTER TABLE `sesi_belajar` ADD COLUMN `waktu_tenggat` TIME NOT NULL DEFAULT '23:59:00' AFTER `tanggal_jadwal`");
                    kolomWaktuTenggatAda = true;
                } catch (SQLException ex) {
                    kolomWaktuTenggatAda = false;
                }
            }

            String tipeJenis = infoKolom.get("jenis_sesi");
            if (tipeJenis != null && tipeJenis.toLowerCase(Locale.ROOT).startsWith("enum(")) {
                Set<String> nilaiEnum = ekstrakNilaiEnum(tipeJenis);
                if (!nilaiEnum.contains(JenisSesi.TUGAS.getKode()) || !nilaiEnum.contains(JenisSesi.QUIZ.getKode())) {
                    for (JenisSesi js : JenisSesi.values()) {
                        nilaiEnum.add(js.getKode());
                    }
                    StringBuilder alterSql = new StringBuilder(
                            "ALTER TABLE `sesi_belajar` MODIFY COLUMN `jenis_sesi` ENUM(");
                    int idx = 0;
                    for (String val : nilaiEnum) {
                        if (idx++ > 0)
                            alterSql.append(",");
                        alterSql.append("'").append(val.replace("'", "''")).append("'");
                    }
                    alterSql.append(") NOT NULL");
                    try (Statement st = conn.createStatement()) {
                        st.executeUpdate(alterSql.toString());
                    } catch (SQLException ignored) {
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

    public List<SesiBelajar> ambilSemuaSesi(String filterJenis, String filterStatus, String keyword)
            throws SQLException {
        List<SesiBelajar> daftarSesi = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection()) {
            pastikanSkemaKompatibel(conn);
            boolean adaWaktu = kolomWaktuTenggatAda;

            String kolom = adaWaktu
                    ? "id_sesi, mata_kuliah, topik, jenis_sesi, tanggal_jadwal, waktu_tenggat, durasi_menit, catatan_khusus, status"
                    : "id_sesi, mata_kuliah, topik, jenis_sesi, tanggal_jadwal, durasi_menit, catatan_khusus, status";
            StringBuilder sql = new StringBuilder("SELECT ").append(kolom).append(" FROM sesi_belajar WHERE 1=1");
            List<String> params = new ArrayList<>();

            if (filterJenis != null && !filterJenis.trim().isEmpty() && !"SEMUA".equalsIgnoreCase(filterJenis.trim())) {
                sql.append(" AND jenis_sesi = ?");
                params.add(filterJenis.trim().toUpperCase(Locale.ROOT));
            }
            if (filterStatus != null && !filterStatus.trim().isEmpty()
                    && !"SEMUA".equalsIgnoreCase(filterStatus.trim())) {
                sql.append(" AND status = ?");
                params.add(filterStatus.trim().toUpperCase(Locale.ROOT));
            }
            if (keyword != null && !keyword.trim().isEmpty()) {
                sql.append(" AND (mata_kuliah LIKE ? OR topik LIKE ?)");
                String pola = "%" + keyword.trim() + "%";
                params.add(pola);
                params.add(pola);
            }

            sql.append(adaWaktu
                    ? " ORDER BY tanggal_jadwal ASC, waktu_tenggat ASC, id_sesi ASC"
                    : " ORDER BY tanggal_jadwal ASC, id_sesi ASC");

            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setString(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        SesiBelajar sesi = mapRowKeObjek(rs, adaWaktu);
                        if (sesi != null) {
                            daftarSesi.add(sesi);
                        }
                    }
                }
            }
        }
        return daftarSesi;
    }

    public boolean tambahSesi(SesiBelajar sesi) throws SQLException {
        try (Connection conn = KoneksiDB.getConnection()) {
            pastikanSkemaKompatibel(conn);
            boolean adaWaktu = kolomWaktuTenggatAda;
            String sql = adaWaktu
                    ? "INSERT INTO sesi_belajar (mata_kuliah, topik, jenis_sesi, tanggal_jadwal, waktu_tenggat, durasi_menit, catatan_khusus, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
                    : "INSERT INTO sesi_belajar (mata_kuliah, topik, jenis_sesi, tanggal_jadwal, durasi_menit, catatan_khusus, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                isiParameterSesi(ps, sesi, adaWaktu);
                return ps.executeUpdate() > 0;
            }
        }
    }

    public boolean updateSesi(SesiBelajar sesi) throws SQLException {
        try (Connection conn = KoneksiDB.getConnection()) {
            pastikanSkemaKompatibel(conn);
            boolean adaWaktu = kolomWaktuTenggatAda;
            String sql = adaWaktu
                    ? "UPDATE sesi_belajar SET mata_kuliah = ?, topik = ?, jenis_sesi = ?, tanggal_jadwal = ?, waktu_tenggat = ?, durasi_menit = ?, catatan_khusus = ?, status = ? WHERE id_sesi = ?"
                    : "UPDATE sesi_belajar SET mata_kuliah = ?, topik = ?, jenis_sesi = ?, tanggal_jadwal = ?, durasi_menit = ?, catatan_khusus = ?, status = ? WHERE id_sesi = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                int nextIdx = isiParameterSesi(ps, sesi, adaWaktu);
                ps.setInt(nextIdx, sesi.getIdSesi());
                return ps.executeUpdate() > 0;
            }
        }
    }

    private int isiParameterSesi(PreparedStatement ps, SesiBelajar sesi, boolean adaWaktu) throws SQLException {
        int i = 1;
        ps.setString(i++, sesi.getMataKuliah());
        ps.setString(i++, sesi.getTopik());
        ps.setString(i++, sesi.getJenisSesi());
        ps.setDate(i++, Date.valueOf(sesi.getTanggalJadwal()));
        if (adaWaktu) {
            ps.setString(i++, sesi.getWaktuTenggat().format(WaktuTenggatUtil.FORMAT_SQL_TIME));
        }
        ps.setInt(i++, sesi.getDurasiMenit());
        ps.setString(i++, sesi.getCatatanKhusus());
        ps.setString(i++, sesi.getStatus());
        return i;
    }

    public boolean updateStatusSesi(int idSesi, String statusBaru) throws SQLException {
        String sql = "UPDATE sesi_belajar SET status = ? WHERE id_sesi = ?";
        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statusBaru.toUpperCase(Locale.ROOT));
            ps.setInt(2, idSesi);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean hapusSesi(int idSesi) throws SQLException {
        String sql = "DELETE FROM sesi_belajar WHERE id_sesi = ?";
        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSesi);
            return ps.executeUpdate() > 0;
        }
    }

    private SesiBelajar mapRowKeObjek(ResultSet rs, boolean adaKolomWaktu) throws SQLException {
        Date sqlDate = rs.getDate("tanggal_jadwal");
        LocalDate tanggalJadwal = (sqlDate != null) ? sqlDate.toLocalDate() : LocalDate.now();
        LocalTime waktuTenggat = adaKolomWaktu
                ? WaktuTenggatUtil.parseWaktuTenggatAman(rs.getString("waktu_tenggat"))
                : SesiBelajar.WAKTU_TENGGAT_DEFAULT;
        return JenisSesi.buatObjekSesi(
                rs.getInt("id_sesi"),
                rs.getString("mata_kuliah"),
                rs.getString("topik"),
                rs.getString("jenis_sesi"),
                tanggalJadwal,
                waktuTenggat,
                rs.getInt("durasi_menit"),
                rs.getString("catatan_khusus"),
                rs.getString("status"));
    }
}
