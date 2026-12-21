import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Locale;

// Konstanta dan factory untuk seluruh jenis sesi belajar (tanpa enum)
public final class JenisSesi {

    public static final JenisSesi TEORI = new JenisSesi(
            "TEORI", "Teori", 1.0,
            "Membaca modul, catatan kuliah, atau memahami konsep dasar.",
            "Contoh referensi: 'Bab 4 Polymorphism (25 halaman)'"
    );
    public static final JenisSesi PRAKTIKUM = new JenisSesi(
            "PRAKTIKUM", "Praktikum", 1.25,
            "Implementasi kode, latihan laboratorium, dan eksperimen alat.",
            "Contoh alat/lab: 'Laptop + JDK + MySQL'"
    );
    public static final JenisSesi REVIEW_UJIAN = new JenisSesi(
            "REVIEW_UJIAN", "Review Ujian", 1.5,
            "Latihan soal intensif dan persiapan UTS/UAS.",
            "Contoh target: 'Latihan UAS - Kesulitan 4/5'"
    );
    public static final JenisSesi TUGAS = new JenisSesi(
            "TUGAS", "Tugas", 1.35,
            "Pengerjaan tugas kuliah, makalah, proyek, atau deliverable mingguan.",
            "Contoh tugas: 'Laporan PBO + Source Code dikumpulkan ke LMS'"
    );
    public static final JenisSesi QUIZ = new JenisSesi(
            "QUIZ", "Quiz", 1.4,
            "Persiapan atau pengerjaan kuis singkat dan evaluasi cepat materi.",
            "Contoh quiz: 'Quiz 2: Inheritance, Polymorphism & Swing'"
    );

    private static final JenisSesi[] ALL = { TEORI, PRAKTIKUM, REVIEW_UJIAN, TUGAS, QUIZ };

    private final String kode;
    private final String labelTampil;
    private final double bobot;
    private final String deskripsiSingkat;
    private final String petunjukCatatan;

    private JenisSesi(String kode, String labelTampil, double bobot, String deskripsiSingkat, String petunjukCatatan) {
        this.kode = kode;
        this.labelTampil = labelTampil;
        this.bobot = bobot;
        this.deskripsiSingkat = deskripsiSingkat;
        this.petunjukCatatan = petunjukCatatan;
    }

    public static JenisSesi[] values() {
        return ALL.clone();
    }

    public String getKode() { return kode; }
    public String getLabelTampil() { return labelTampil; }
    public double getBobot() { return bobot; }
    public String getDeskripsiSingkat() { return deskripsiSingkat; }
    public String getPetunjukCatatan() { return petunjukCatatan; }

    public static String[] semuaKode() {
        String[] result = new String[ALL.length];
        for (int i = 0; i < ALL.length; i++) {
            result[i] = ALL[i].kode;
        }
        return result;
    }

    public static String[] semuaKodeDenganSemua() {
        String[] result = new String[ALL.length + 1];
        result[0] = "SEMUA";
        for (int i = 0; i < ALL.length; i++) {
            result[i + 1] = ALL[i].kode;
        }
        return result;
    }

    public static boolean isValidKode(String nilai) {
        if (nilai == null || nilai.trim().isEmpty()) {
            return false;
        }
        String norm = normalisasiTeks(nilai);
        for (JenisSesi js : ALL) {
            if (js.kode.equals(norm)) {
                return true;
            }
        }
        return false;
    }

    public static JenisSesi fromKodeStrict(String nilai) {
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new IllegalArgumentException("Jenis sesi tidak boleh kosong.");
        }
        String norm = normalisasiTeks(nilai);
        for (JenisSesi js : ALL) {
            if (js.kode.equals(norm)) {
                return js;
            }
        }
        throw new IllegalArgumentException(
                "Jenis sesi tidak valid: '" + nilai + "'. Pilihan: TEORI, PRAKTIKUM, REVIEW_UJIAN, TUGAS, QUIZ."
        );
    }

    public static JenisSesi fromDatabase(String nilai) {
        if (nilai == null || nilai.trim().isEmpty()) {
            return TEORI;
        }
        switch (normalisasiTeks(nilai)) {
            case "PRAKTIKUM":
            case "LAB":
            case "PRAKTIK":
                return PRAKTIKUM;
            case "REVIEW_UJIAN":
            case "REVIEW":
            case "UJIAN":
                return REVIEW_UJIAN;
            case "TUGAS":
            case "ASSIGNMENT":
            case "PR":
                return TUGAS;
            case "QUIZ":
            case "KUIS":
                return QUIZ;
            default:
                return TEORI;
        }
    }

    public static SesiBelajar buatObjekSesi(int id, String mataKuliah, String topik, String jenisSesiRaw,
                                            LocalDate tanggal, LocalTime waktuTenggat,
                                            int durasiMenit, String catatan, String status) {
        JenisSesi jenis = fromDatabase(jenisSesiRaw);
        LocalTime waktu = (waktuTenggat != null) ? waktuTenggat : SesiBelajar.WAKTU_TENGGAT_DEFAULT;
        if (jenis == PRAKTIKUM) {
            return new SesiPraktikum(id, mataKuliah, topik, tanggal, waktu, durasiMenit, catatan, status);
        } else if (jenis == REVIEW_UJIAN) {
            return new SesiReviewUjian(id, mataKuliah, topik, tanggal, waktu, durasiMenit, catatan, status);
        } else if (jenis == TUGAS) {
            return new SesiTugas(id, mataKuliah, topik, tanggal, waktu, durasiMenit, catatan, status);
        } else if (jenis == QUIZ) {
            return new SesiQuiz(id, mataKuliah, topik, tanggal, waktu, durasiMenit, catatan, status);
        }
        return new SesiTeori(id, mataKuliah, topik, tanggal, waktu, durasiMenit, catatan, status);
    }

    private static String normalisasiTeks(String nilai) {
        return nilai.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
    }
}
