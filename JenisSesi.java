import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Locale;

// Enum resmi untuk seluruh jenis sesi belajar beserta bobot polimorfik, petunjuk, dan normalisasi nilai lama DB
public enum JenisSesi {
    TEORI(
            "TEORI",
            "Teori",
            1.0,
            "Membaca modul, catatan kuliah, atau memahami konsep dasar.",
            "Contoh referensi: 'Bab 4 Polymorphism (25 halaman)'"
    ),
    PRAKTIKUM(
            "PRAKTIKUM",
            "Praktikum",
            1.25,
            "Implementasi kode, latihan laboratorium, dan eksperimen alat.",
            "Contoh alat/lab: 'Laptop + JDK + MySQL'"
    ),
    REVIEW_UJIAN(
            "REVIEW_UJIAN",
            "Review Ujian",
            1.5,
            "Latihan soal intensif dan persiapan UTS/UAS.",
            "Contoh target: 'Latihan UAS - Kesulitan 4/5'"
    ),
    TUGAS(
            "TUGAS",
            "Tugas",
            1.35,
            "Pengerjaan tugas kuliah, makalah, proyek, atau deliverable mingguan.",
            "Contoh tugas: 'Laporan PBO + Source Code dikumpulkan ke LMS'"
    ),
    QUIZ(
            "QUIZ",
            "Quiz",
            1.4,
            "Persiapan atau pengerjaan kuis singkat dan evaluasi cepat materi.",
            "Contoh quiz: 'Quiz 2: Inheritance, Polymorphism & Swing'"
    );

    private final String kode;
    private final String labelTampil;
    private final double bobot;
    private final String deskripsiSingkat;
    private final String petunjukCatatan;

    JenisSesi(String kode, String labelTampil, double bobot, String deskripsiSingkat, String petunjukCatatan) {
        this.kode = kode;
        this.labelTampil = labelTampil;
        this.bobot = bobot;
        this.deskripsiSingkat = deskripsiSingkat;
        this.petunjukCatatan = petunjukCatatan;
    }

    public String getKode() {
        return kode;
    }

    public String getLabelTampil() {
        return labelTampil;
    }

    public double getBobot() {
        return bobot;
    }

    public String getDeskripsiSingkat() {
        return deskripsiSingkat;
    }

    public String getPetunjukCatatan() {
        return petunjukCatatan;
    }

    // Daftar kode jenis sesi untuk ComboBox form
    public static String[] semuaKode() {
        JenisSesi[] all = values();
        String[] result = new String[all.length];
        for (int i = 0; i < all.length; i++) {
            result[i] = all[i].kode;
        }
        return result;
    }

    // Daftar kode jenis sesi dengan awalan "SEMUA" untuk filter halaman Riwayat & Pantau Progres
    public static String[] semuaKodeDenganSemua() {
        JenisSesi[] all = values();
        String[] result = new String[all.length + 1];
        result[0] = "SEMUA";
        for (int i = 0; i < all.length; i++) {
            result[i + 1] = all[i].kode;
        }
        return result;
    }

    // Validasi ketat untuk input dari form / aplikasi
    public static boolean isValidKode(String nilai) {
        if (nilai == null || nilai.trim().isEmpty()) {
            return false;
        }
        String norm = normalisasiTeks(nilai);
        for (JenisSesi js : values()) {
            if (js.kode.equals(norm)) {
                return true;
            }
        }
        return false;
    }

    // Mengonversi kode secara ketat (melempar IllegalArgumentException jika tidak dikenali)
    public static JenisSesi fromKodeStrict(String nilai) {
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new IllegalArgumentException("Jenis sesi tidak boleh kosong.");
        }
        String norm = normalisasiTeks(nilai);
        for (JenisSesi js : values()) {
            if (js.kode.equals(norm)) {
                return js;
            }
        }
        throw new IllegalArgumentException(
                "Jenis sesi tidak valid: '" + nilai + "'. Pilihan: TEORI, PRAKTIKUM, REVIEW_UJIAN, TUGAS, QUIZ."
        );
    }

    // Konversi ramah kompatibilitas mundur untuk nilai yang sudah ada di database lama
    public static JenisSesi fromDatabase(String nilai) {
        if (nilai == null || nilai.trim().isEmpty()) {
            return TEORI;
        }
        String norm = normalisasiTeks(nilai);
        switch (norm) {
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
            case "TEORI":
            default:
                return TEORI;
        }
    }

    // Factory polimorfik terpusat untuk membuat subclass SesiBelajar yang sesuai
    public static SesiBelajar buatObjekSesi(int id, String mataKuliah, String topik, String jenisSesiRaw,
                                            LocalDate tanggal, LocalTime waktuTenggat,
                                            int durasiMenit, String catatan, String status) {
        JenisSesi jenis = fromDatabase(jenisSesiRaw);
        LocalTime waktu = (waktuTenggat != null) ? waktuTenggat : SesiBelajar.WAKTU_TENGGAT_DEFAULT;
        switch (jenis) {
            case PRAKTIKUM:
                return new SesiPraktikum(id, mataKuliah, topik, tanggal, waktu, durasiMenit, catatan, status);
            case REVIEW_UJIAN:
                return new SesiReviewUjian(id, mataKuliah, topik, tanggal, waktu, durasiMenit, catatan, status);
            case TUGAS:
                return new SesiTugas(id, mataKuliah, topik, tanggal, waktu, durasiMenit, catatan, status);
            case QUIZ:
                return new SesiQuiz(id, mataKuliah, topik, tanggal, waktu, durasiMenit, catatan, status);
            case TEORI:
            default:
                return new SesiTeori(id, mataKuliah, topik, tanggal, waktu, durasiMenit, catatan, status);
        }
    }

    private static String normalisasiTeks(String nilai) {
        return nilai.trim()
                .toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');
    }
}
