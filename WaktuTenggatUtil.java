import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

// Utilitas perhitungan dan pemformatan timer tenggat waktu (countdown & overtime '+')
public final class WaktuTenggatUtil {

    public static final DateTimeFormatter FORMAT_JAM_MENIT = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter FORMAT_SQL_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    public static final DateTimeFormatter FORMAT_TENGGAT_RINGKAS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // Ambang batas peringatan "segera" (2 jam sebelum tenggat)
    public static final long AMBANG_SEGERA_DETIK = 2 * 3600L;

    public enum StatusWaktu {
        SELESAI,
        TERJADWAL,
        SEGERA,
        TERLAMBAT
    }

    // Hasil evaluasi waktu realtime untuk 1 sesi pada momen tertentu
    public static final class InfoWaktu {
        private final StatusWaktu statusWaktu;
        private final String teksTimer;
        private final String keteranganSingkat;
        private final long selisihDetikAbsolut;

        public InfoWaktu(StatusWaktu statusWaktu, String teksTimer, String keteranganSingkat, long selisihDetikAbsolut) {
            this.statusWaktu = statusWaktu;
            this.teksTimer = teksTimer;
            this.keteranganSingkat = keteranganSingkat;
            this.selisihDetikAbsolut = selisihDetikAbsolut;
        }

        public StatusWaktu getStatusWaktu() {
            return statusWaktu;
        }

        public String getTeksTimer() {
            return teksTimer;
        }

        public String getKeteranganSingkat() {
            return keteranganSingkat;
        }

        public long getSelisihDetikAbsolut() {
            return selisihDetikAbsolut;
        }

        public boolean isOvertime() {
            return statusWaktu == StatusWaktu.TERLAMBAT;
        }
    }

    private WaktuTenggatUtil() {
    }

    // Mengevaluasi status dan teks timer (countdown / overtime '+') untuk satu sesi
    public static InfoWaktu evaluasi(SesiBelajar sesi, LocalDateTime sekarang) {
        if (sesi == null) {
            return new InfoWaktu(StatusWaktu.SELESAI, "--:--:--", "Tidak ada data", 0);
        }
        if (sesi.isSelesai()) {
            return new InfoWaktu(StatusWaktu.SELESAI, "SELESAI", "Timer dihentikan", 0);
        }
        LocalDateTime acuan = (sekarang != null) ? sekarang : LocalDateTime.now();
        return evaluasiTenggat(sesi.getTenggatWaktu(), acuan);
    }

    // Menghitung countdown atau overtime '+' berdasarkan tenggat dan waktu acuan
    public static InfoWaktu evaluasiTenggat(LocalDateTime tenggat, LocalDateTime sekarang) {
        LocalDateTime acuan = (sekarang != null) ? sekarang : LocalDateTime.now();
        if (tenggat == null) {
            return new InfoWaktu(StatusWaktu.TERJADWAL, "00:00:00", "Tenggat tidak diatur", 0);
        }

        if (acuan.isAfter(tenggat)) {
            long elapsedMillis = Duration.between(tenggat, acuan).toMillis();
            long totalDetik = Math.max(1L, elapsedMillis / 1000L);
            String teks = "+" + formatDurasiDetik(totalDetik);
            return new InfoWaktu(StatusWaktu.TERLAMBAT, teks, "Lewat tenggat (Overtime)", totalDetik);
        }

        long sisaMillis = Duration.between(acuan, tenggat).toMillis();
        long totalDetik = (sisaMillis <= 0) ? 0L : (sisaMillis + 999L) / 1000L;
        String teks = formatDurasiDetik(totalDetik);
        StatusWaktu status = (totalDetik <= AMBANG_SEGERA_DETIK) ? StatusWaktu.SEGERA : StatusWaktu.TERJADWAL;
        String ket = (status == StatusWaktu.SEGERA) ? "Tenggat segera tiba" : "Hitung mundur aktif";
        return new InfoWaktu(status, teks, ket, totalDetik);
    }

    // Memformat jumlah detik absolut ke "HH:mm:ss" atau "X hari HH:mm:ss"
    public static String formatDurasiDetik(long totalDetik) {
        long aman = Math.max(0L, totalDetik);
        long hari = aman / 86400L;
        long sisaHari = aman % 86400L;
        long jam = sisaHari / 3600L;
        long menit = (sisaHari % 3600L) / 60L;
        long detik = sisaHari % 60L;

        if (hari > 0) {
            return String.format("%d hari %02d:%02d:%02d", hari, jam, menit, detik);
        }
        return String.format("%02d:%02d:%02d", jam, menit, detik);
    }

    // Parsing aman format waktu input user (menerima HH:mm atau HH:mm:ss)
    public static LocalTime parseWaktuTenggatStrict(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new DateTimeParseException("Waktu tenggat kosong", "", 0);
        }
        String bersih = raw.trim();
        if (bersih.length() == 5) {
            return LocalTime.parse(bersih, FORMAT_JAM_MENIT).withSecond(0).withNano(0);
        }
        if (bersih.length() == 8) {
            return LocalTime.parse(bersih, FORMAT_SQL_TIME).withNano(0);
        }
        return LocalTime.parse(bersih, FORMAT_JAM_MENIT).withSecond(0).withNano(0);
    }

    // Parsing toleran untuk data lama / hasil SQL TIME
    public static LocalTime parseWaktuTenggatAman(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return SesiBelajar.WAKTU_TENGGAT_DEFAULT;
        }
        try {
            return parseWaktuTenggatStrict(raw);
        } catch (DateTimeParseException ex) {
            return SesiBelajar.WAKTU_TENGGAT_DEFAULT;
        }
    }
}
