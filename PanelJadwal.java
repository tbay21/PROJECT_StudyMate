import java.awt.*;
import java.awt.event.*;
import java.awt.font.TextAttribute;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List; // Wajib ditulis spesifik agar tidak bentrok dengan java.awt.List
import javax.swing.*;
import javax.swing.Timer; // Wajib ditulis spesifik agar tidak bentrok dengan java.util.Timer
import javax.swing.table.*;


// Panel halaman Riwayat Sesi Belajar dengan filter 5 jenis sesi, rekap jenis, pencarian, tabel modern, aksi CRUD, dan ringkasan
// Dilengkapi animasi: kartu muncul berurutan, angka KPI menghitung naik, baris tabel muncul/hover halus, serta tampilan kosong & memuat
// Tambahan: bilah rasio pada kartu KPI, chip jenis sesi sebagai filter cepat, penanda warna status pada baris,
// denyut penanda sesi terlambat, dan kilatan baris setelah status sesi diubah
public class PanelJadwal extends JPanel {

    // Listener untuk mengirim data sesi ke form edit atau meminta muat ulang data
    public interface ListenerPanelJadwal {
        void onMintaMuatUlang(String filterJenis, String filterStatus, String keyword);
        void onPilihEditSesi(SesiBelajar sesi);
        void onAksiSelesai(String pesan);
    }

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    // Warna tambahan yang selaras dengan palet Indigo pada StudyMateTheme (sama dengan warna hover chip)
    private static final Color INDIGO_100 = new Color(224, 231, 255);
    private static final Font FONT_HEADER_TABEL = StudyMateTheme.FONT_BADGE.deriveFont(
            Collections.singletonMap(TextAttribute.TRACKING, 0.06f));

    // Pengaturan waktu animasi (milidetik)
    private static final int DURASI_MASUK_MS = 380;
    private static final int DURASI_BARIS_MS = 320;
    private static final int JEDA_BARIS_MS = 22;
    private static final int DURASI_KILAT_MS = 1100; // Kilatan baris setelah status diubah
    private static final int DURASI_DENYUT_MS = 1600; // Satu siklus denyut penanda sesi terlambat

    // Gaya teks sel tabel & mode tampilan tabel kosong
    private static final int GAYA_ID = 0;
    private static final int GAYA_UTAMA = 1;
    private static final int GAYA_BIASA = 2;
    private static final int GAYA_TENGGAT = 3;
    private static final int KOSONG_BIASA = 0;
    private static final int KOSONG_GAGAL = 1;

    private final JadwalDAO jadwalDAO; // DAO untuk operasi ubah status/hapus
    private final ListenerPanelJadwal listener; // Callback ke MainFrame

    private StudyMateTheme.StatusBanner statusBanner;
    private PanelMuncul muncBanner; // Pembungkus banner agar tiap pesan baru muncul dengan efek halus
    private final List<PanelMuncul> daftarMuncul = new ArrayList<>(); // Urutan elemen yang dianimasikan saat halaman dibuka

    private JComboBox<String> cmbFilterJenis; // Filter jenis sesi (SEMUA + 5 JenisSesi)
    private JComboBox<String> cmbFilterStatus; // Filter status sesi
    private StudyMateTheme.ModernTextField txtCari; // Input kata kunci mata kuliah atau topik
    private StudyMateTheme.ModernButton btnFilter; // Tombol menerapkan filter
    private StudyMateTheme.ModernButton btnResetFilter; // Tombol mengembalikan filter ke awal

    private JPanel panelRekapJenis; // Strip rekap jumlah sesi per jenis (Teori, Praktikum, Review Ujian, Tugas, Quiz)

    private JTable tableJadwal; // Komponen tabel riwayat sesi
    private DefaultTableModel tableModel; // Model data tabel
    private JLabel lblInfoSeleksi; // Informasi baris yang sedang dipilih
    private StudyMateTheme.PillBadge pillJumlah; // Lencana jumlah sesi di samping judul tabel

    private StudyMateTheme.ModernButton btnToggleStatus; // Tombol menandai SELESAI / BELUM lewat interface DapatDipantau
    private StudyMateTheme.ModernButton btnEdit; // Tombol memuat baris terpilih ke PanelFormSesi
    private StudyMateTheme.ModernButton btnHapus; // Tombol menghapus baris terpilih

    private KartuMetrik cardTotalSesi;
    private KartuMetrik cardSesiSelesai;
    private KartuMetrik cardTerlambat;
    private KartuMetrik cardDurasiBeban;
    private AnimAngka animTotal;
    private AnimAngka animSelesai;
    private AnimAngka animTerlambat;
    private AnimAngka animDurasi;

    private List<SesiBelajar> dataSaatIni = new ArrayList<>(); // Daftar objek SesiBelajar yang sedang tampil

    private final List<ChipJenis> daftarChip = new ArrayList<>(); // Chip rekap jenis sesi (juga berfungsi sebagai filter cepat)
    private Timer timerPulse; // Denyut penanda sesi terlambat; hanya berjalan saat ada sesi terlambat dan halaman tampil
    private boolean adaTerlambat = false;
    private int idSorot = -1; // ID sesi yang baru diubah statusnya, disorot setelah data dimuat ulang
    private int barisKilat = -1; // Baris yang berkilat halus sebagai konfirmasi perubahan status
    private long mulaiKilat = 0L;
    private Color warnaKilat = StudyMateTheme.SUCCESS;

    // Status animasi tabel
    private Timer timerTabel; // Satu timer untuk animasi baris masuk, hover, dan spinner (berhenti sendiri saat idle)
    private float[] revealBaris = new float[0]; // Progres muncul tiap baris (0..1)
    private float[] hoverBaris = new float[0]; // Intensitas hover tiap baris (0..1)
    private int barisHover = -1;
    private int jedaBaris = JEDA_BARIS_MS;
    private long mulaiReveal = 0L;
    private boolean putarRevealBerikutnya = false; // Baris dianimasikan pada pemuatan data berikutnya
    private boolean hitungDariNol = false; // Angka KPI menghitung dari 0 pada pemuatan data berikutnya
    private boolean memuat = true;
    private int modeKosong = KOSONG_BIASA;

    // Constructor panel riwayat jadwal
    public PanelJadwal(JadwalDAO jadwalDAO, ListenerPanelJadwal listener) {
        this.jadwalDAO = jadwalDAO;
        this.listener = listener;
        initKomponen();
    }

    // Membangun banner status, kartu KPI, kartu filter, strip rekap jenis, JTable modern, dan bar tombol aksi
    private void initKomponen() {
        setLayout(new BorderLayout(0, 14));
        setBackground(StudyMateTheme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));

        timerTabel = new Timer(16, e -> tickTabel());
        timerTabel.setCoalesce(true);

        // Saat denyut berjalan, hanya kolom status yang digambar ulang
        timerPulse = new Timer(40, e -> {
            Rectangle kolom = tableJadwal.getCellRect(0, 8, true);
            Rectangle terlihat = tableJadwal.getVisibleRect();
            tableJadwal.repaint(kolom.x, terlihat.y, kolom.width, terlihat.height);
        });
        timerPulse.setCoalesce(true);

        // Bagian atas: banner status + 4 kartu ringkasan + kartu filter
        JPanel topSection = new JPanel();
        topSection.setOpaque(false);
        topSection.setLayout(new BoxLayout(topSection, BoxLayout.Y_AXIS));

        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Mempersiapkan daftar riwayat sesi belajar...");
        muncBanner = bungkus(statusBanner, 8);

        JPanel gridRingkasan = new JPanel(new GridLayout(1, 4, 14, 0));
        gridRingkasan.setOpaque(false);
        gridRingkasan.setAlignmentX(LEFT_ALIGNMENT);

        cardTotalSesi = new KartuMetrik("Total Sesi Tampil", "0", "Sesuai filter aktif", StudyMateTheme.PRIMARY,
                StudyMateTheme.SUCCESS, StudyMateTheme.WARNING, StudyMateTheme.DANGER);
        cardSesiSelesai = new KartuMetrik("Sesi Selesai", "0", "0% selesai", StudyMateTheme.SUCCESS);
        cardTerlambat = new KartuMetrik("Terlambat", "0", "Perlu segera diselesaikan", StudyMateTheme.DANGER);
        cardDurasiBeban = new KartuMetrik("Total Durasi", "0 mnt", "Beban belajar: 0.00", StudyMateTheme.INFO);
        animTotal = new AnimAngka(cardTotalSesi, "");
        animSelesai = new AnimAngka(cardSesiSelesai, "");
        animTerlambat = new AnimAngka(cardTerlambat, "");
        animDurasi = new AnimAngka(cardDurasiBeban, " mnt");

        gridRingkasan.add(bungkus(cardTotalSesi, 14));
        gridRingkasan.add(bungkus(cardSesiSelesai, 14));
        gridRingkasan.add(bungkus(cardTerlambat, 14));
        gridRingkasan.add(bungkus(cardDurasiBeban, 14));

        // Kartu filter & pencarian
        StudyMateTheme.RoundedPanel filterCard = new StudyMateTheme.RoundedPanel();
        filterCard.setLayout(new BorderLayout(10, 0));
        filterCard.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        // BoxLayout: kolom filter menyusut mengikuti lebar jendela (FlowLayout membuat kolom cari terpotong pada jendela bawaan)
        JPanel filterKiri = new JPanel();
        filterKiri.setLayout(new BoxLayout(filterKiri, BoxLayout.X_AXIS));
        filterKiri.setOpaque(false);

        cmbFilterJenis = new JComboBox<>(JenisSesi.semuaKodeDenganSemua());
        cmbFilterStatus = new JComboBox<>(new String[]{"SEMUA", "BELUM", "SELESAI"});
        txtCari = new StudyMateTheme.ModernTextField(16, "Cari mata kuliah / topik...");
        txtCari.setPreferredSize(new Dimension(210, 38));
        txtCari.setToolTipText("Cari berdasarkan nama mata kuliah atau topik...");

        StudyMateTheme.styleComboBox(cmbFilterJenis);
        StudyMateTheme.applyJenisSesiComboRenderer(cmbFilterJenis);
        cmbFilterJenis.setPreferredSize(new Dimension(180, 38));

        StudyMateTheme.styleComboBox(cmbFilterStatus);
        StudyMateTheme.applyStatusComboRenderer(cmbFilterStatus);
        cmbFilterStatus.setPreferredSize(new Dimension(185, 38));

        JLabel lblJenis = new JLabel("Jenis:");
        lblJenis.setFont(StudyMateTheme.FONT_LABEL);
        lblJenis.setForeground(StudyMateTheme.TEXT_SECONDARY);

        JLabel lblStatus = new JLabel("Status:");
        lblStatus.setFont(StudyMateTheme.FONT_LABEL);
        lblStatus.setForeground(StudyMateTheme.TEXT_SECONDARY);

        JLabel lblCari = new JLabel("Cari:");
        lblCari.setFont(StudyMateTheme.FONT_LABEL);
        lblCari.setForeground(StudyMateTheme.TEXT_SECONDARY);

        for (JComponent kolom : new JComponent[]{cmbFilterJenis, cmbFilterStatus, txtCari}) {
            Dimension pref = kolom.getPreferredSize();
            kolom.setMaximumSize(pref);
            kolom.setMinimumSize(new Dimension(110, pref.height));
        }
        filterKiri.add(lblJenis);
        filterKiri.add(Box.createHorizontalStrut(8));
        filterKiri.add(cmbFilterJenis);
        filterKiri.add(Box.createHorizontalStrut(16));
        filterKiri.add(lblStatus);
        filterKiri.add(Box.createHorizontalStrut(8));
        filterKiri.add(cmbFilterStatus);
        filterKiri.add(Box.createHorizontalStrut(16));
        filterKiri.add(lblCari);
        filterKiri.add(Box.createHorizontalStrut(8));
        filterKiri.add(txtCari);
        filterKiri.add(Box.createHorizontalGlue());

        JPanel filterKanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterKanan.setOpaque(false);
        btnFilter = new TombolAnim("Terapkan Filter", StudyMateTheme.ButtonVariant.PRIMARY);
        btnResetFilter = new TombolAnim("Reset", StudyMateTheme.ButtonVariant.SECONDARY);
        filterKanan.add(btnFilter);
        filterKanan.add(btnResetFilter);

        filterCard.add(filterKiri, BorderLayout.CENTER);
        filterCard.add(filterKanan, BorderLayout.EAST);

        topSection.add(muncBanner);
        topSection.add(Box.createVerticalStrut(12));
        topSection.add(gridRingkasan);
        topSection.add(Box.createVerticalStrut(12));
        topSection.add(bungkus(filterCard, 14));

        add(topSection, BorderLayout.NORTH);

        // Bagian tengah: kartu tabel riwayat + rekap jenis sesi + bar aksi di bawahnya
        StudyMateTheme.RoundedPanel tableCard = new StudyMateTheme.RoundedPanel();
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.setBorder(BorderFactory.createEmptyBorder(16, 16, 14, 16));

        JPanel tableHeaderWrap = new JPanel();
        tableHeaderWrap.setOpaque(false);
        tableHeaderWrap.setLayout(new BoxLayout(tableHeaderWrap, BoxLayout.Y_AXIS));

        JPanel tableHeaderRow = new JPanel(new BorderLayout());
        tableHeaderRow.setOpaque(false);
        tableHeaderRow.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lblJudulTabel = new JLabel("Daftar Riwayat Sesi Belajar");
        lblJudulTabel.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulTabel.setForeground(StudyMateTheme.TEXT_PRIMARY);
        lblJudulTabel.setAlignmentY(CENTER_ALIGNMENT);
        pillJumlah = new StudyMateTheme.PillBadge("0 sesi", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        pillJumlah.setAlignmentY(CENTER_ALIGNMENT);
        JPanel judulKiri = new JPanel();
        judulKiri.setOpaque(false);
        judulKiri.setLayout(new BoxLayout(judulKiri, BoxLayout.X_AXIS));
        judulKiri.add(lblJudulTabel);
        judulKiri.add(Box.createHorizontalStrut(10));
        judulKiri.add(pillJumlah);

        lblInfoSeleksi = new JLabel("Pilih satu baris untuk ubah status, edit, atau hapus.");
        lblInfoSeleksi.setFont(StudyMateTheme.FONT_CAPTION);
        lblInfoSeleksi.setForeground(StudyMateTheme.TEXT_MUTED);
        tableHeaderRow.add(judulKiri, BorderLayout.WEST);
        tableHeaderRow.add(lblInfoSeleksi, BorderLayout.EAST);

        panelRekapJenis = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        panelRekapJenis.setOpaque(false);
        panelRekapJenis.setAlignmentX(LEFT_ALIGNMENT);
        perbaruiRekapJenis(new EnumMap<>(JenisSesi.class));

        tableHeaderWrap.add(tableHeaderRow);
        tableHeaderWrap.add(Box.createVerticalStrut(6));
        tableHeaderWrap.add(panelRekapJenis);

        String[] kolom = {
            "ID", "Mata Kuliah", "Topik", "Jenis Sesi",
            "Tenggat", "Durasi", "Beban", "Detail Khusus", "Status"
        };
        tableModel = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableJadwal = new TabelRiwayat(tableModel);
        tableJadwal.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        StudyMateTheme.styleTable(tableJadwal);
        tableJadwal.setRowHeight(44);
        tableJadwal.setShowHorizontalLines(false);
        tableJadwal.setIntercellSpacing(new Dimension(0, 0));
        aturHeaderTabel();
        aturKolomTabel();
        aturInteraksiTabel();

        JScrollPane scrollTabel = new JScrollPane(tableJadwal);
        StudyMateTheme.styleScrollPane(scrollTabel);

        // Bar tombol aksi di bagian bawah kartu tabel
        JPanel panelAksi = new JPanel(new BorderLayout());
        panelAksi.setOpaque(false);
        panelAksi.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudyMateTheme.BORDER_SOFT),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)
        ));

        JPanel grupKiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        grupKiri.setOpaque(false);
        btnToggleStatus = new TombolAnim("Ubah Status (Selesai / Belum)", StudyMateTheme.ButtonVariant.SUCCESS);
        btnEdit = new TombolAnim("Edit Terpilih", StudyMateTheme.ButtonVariant.SECONDARY);
        btnHapus = new TombolAnim("Hapus Terpilih", StudyMateTheme.ButtonVariant.DANGER);

        grupKiri.add(btnToggleStatus);
        grupKiri.add(btnEdit);
        grupKiri.add(btnHapus);

        panelAksi.add(grupKiri, BorderLayout.WEST);

        tableCard.add(tableHeaderWrap, BorderLayout.NORTH);
        tableCard.add(scrollTabel, BorderLayout.CENTER);
        tableCard.add(panelAksi, BorderLayout.SOUTH);

        add(bungkus(tableCard, 18), BorderLayout.CENTER);

        // Listener seleksi baris tabel untuk memperbarui keterangan seleksi
        tableJadwal.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                perbaruiStatusSeleksi();
            }
        });

        // Event filter & pencarian (termasuk tekan Enter pada kolom cari)
        btnFilter.addActionListener(e -> terapkanFilter());
        txtCari.addActionListener(e -> terapkanFilter());

        btnResetFilter.addActionListener(e -> {
            cmbFilterJenis.setSelectedIndex(0);
            cmbFilterStatus.setSelectedIndex(0);
            txtCari.setText("");
            terapkanFilter();
        });

        btnToggleStatus.addActionListener(e -> prosesUbahStatus());
        btnEdit.addActionListener(e -> prosesEdit());
        btnHapus.addActionListener(e -> prosesHapus());

        // Setiap kali tab Riwayat ditampilkan, seluruh elemen muncul berurutan; denyut berhenti saat tab disembunyikan
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    putarMasuk();
                }
                aturPulse();
            }
        });

        perbaruiStatusSeleksi();
    }

    // ===================== Helper animasi =====================

    private static float klem(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    // Kurva easing: cepat di awal, melambat di akhir
    private static float easeOut(float t) {
        float u = 1f - klem(t);
        return 1f - u * u * u;
    }

    // Campuran dua warna (t = 0 -> a, t = 1 -> b)
    private static Color campur(Color a, Color b, float t) {
        t = klem(t);
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t)
        );
    }

    private static Color alfa(Color c, float a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(255 * klem(a)));
    }

    // Membungkus komponen agar dapat dianimasikan (fade + geser naik) dan mendaftarkannya ke urutan animasi masuk
    private PanelMuncul bungkus(JComponent isi, int offsetY) {
        PanelMuncul p = new PanelMuncul(isi, offsetY);
        p.setAlignmentX(LEFT_ALIGNMENT);
        daftarMuncul.add(p);
        return p;
    }

    // Memutar animasi masuk seluruh elemen halaman secara berurutan
    private void putarMasuk() {
        putarRevealBerikutnya = true;
        hitungDariNol = true;
        int urutan = 0;
        for (PanelMuncul p : daftarMuncul) {
            p.putar(urutan * 40, DURASI_MASUK_MS);
            urutan++;
        }
    }

    // Menampilkan pesan pada banner disertai efek muncul singkat
    private void tampilBanner(StudyMateTheme.BannerType tipe, String pesan) {
        statusBanner.showMessage(tipe, pesan);
        muncBanner.putar(0, 240);
    }

    private void terapkanFilter() {
        putarRevealBerikutnya = true;
        mintaMuatData();
    }

    // ===================== Animasi & interaksi tabel =====================

    // Menyiapkan larik animasi untuk data baru (baris muncul berurutan jika diminta)
    private void siapkanAnimasiBaris(int jumlah, boolean putar) {
        revealBaris = new float[jumlah];
        hoverBaris = new float[jumlah];
        barisHover = -1;
        Arrays.fill(revealBaris, putar ? 0f : 1f);
        if (putar) {
            jedaBaris = Math.min(JEDA_BARIS_MS, 600 / Math.max(1, jumlah));
            mulaiReveal = System.nanoTime() + 120_000_000L;
            mulaiTimerTabel();
        }
    }

    private void mulaiTimerTabel() {
        if (!timerTabel.isRunning()) {
            timerTabel.start();
        }
    }

    // Denyut hanya berjalan bila ada sesi terlambat dan halaman sedang tampil
    private void aturPulse() {
        if (adaTerlambat && isShowing()) {
            if (!timerPulse.isRunning()) {
                timerPulse.start();
            }
        } else if (timerPulse.isRunning()) {
            timerPulse.stop();
        }
    }

    // Satu langkah animasi tabel: baris masuk, transisi hover, dan spinner; timer berhenti sendiri saat tidak ada yang bergerak
    private void tickTabel() {
        boolean aktif = false;
        float ms = (System.nanoTime() - mulaiReveal) / 1_000_000f;
        for (int i = 0; i < revealBaris.length; i++) {
            if (revealBaris[i] < 1f) {
                float t = (ms - i * jedaBaris) / DURASI_BARIS_MS;
                revealBaris[i] = (t >= 1f) ? 1f : easeOut(t);
                if (revealBaris[i] < 1f) {
                    aktif = true;
                }
            }
            float target = (i == barisHover) ? 1f : 0f;
            float h = hoverBaris[i];
            if (h != target) {
                h += (target - h) * 0.3f;
                if (Math.abs(target - h) < 0.02f) {
                    h = target;
                } else {
                    aktif = true;
                }
                hoverBaris[i] = h;
            }
        }
        if (barisKilat >= 0) {
            if ((System.nanoTime() - mulaiKilat) / 1_000_000f >= DURASI_KILAT_MS) {
                barisKilat = -1;
            } else {
                aktif = true;
            }
        }
        if (memuat && tableModel.getRowCount() == 0) {
            aktif = true;
        }
        tableJadwal.repaint();
        if (!aktif) {
            timerTabel.stop();
        }
    }

    private void setBarisHover(int baris) {
        if (baris != barisHover) {
            barisHover = baris;
            tableJadwal.setCursor(baris >= 0 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            mulaiTimerTabel();
        }
    }

    private float progresReveal(int row) {
        return (row >= 0 && row < revealBaris.length) ? revealBaris[row] : 1f;
    }

    // Warna latar baris: zebra + semburat merah untuk sesi terlambat + hover halus + seleksi + kilatan konfirmasi,
    // lalu dipudarkan ke putih saat baris belum muncul
    private Color latarBaris(int row, boolean dipilih) {
        float hv = (row >= 0 && row < hoverBaris.length) ? hoverBaris[row] : 0f;
        Color dasar = (row % 2 == 0) ? Color.WHITE : StudyMateTheme.BG_SUBTLE;
        if (sesiTerlambat(row)) {
            dasar = campur(dasar, StudyMateTheme.DANGER_SOFT, 0.85f);
        }
        Color warna = dipilih
                ? campur(StudyMateTheme.PRIMARY_SOFT, INDIGO_100, hv)
                : campur(dasar, StudyMateTheme.PRIMARY_SOFT, 0.7f * hv);
        float kl = kilatBaris(row);
        if (kl > 0f) {
            warna = campur(warna, warnaKilat, 0.2f * kl);
        }
        return campur(Color.WHITE, warna, progresReveal(row));
    }

    private boolean sesiTerlambat(int row) {
        return row >= 0 && row < dataSaatIni.size() && dataSaatIni.get(row).isTerlambat();
    }

    // Intensitas kilatan baris (1 -> 0) setelah status diubah
    private float kilatBaris(int row) {
        if (row != barisKilat) {
            return 0f;
        }
        float u = 1f - klem((System.nanoTime() - mulaiKilat) / 1_000_000f / DURASI_KILAT_MS);
        return u * u;
    }

    // Warna status sesi yang selaras dengan badge status: selesai (hijau), terlambat (merah), belum (kuning)
    private static Color warnaStatus(SesiBelajar sesi) {
        DapatDipantau pantauan = sesi;
        if (pantauan.isSelesai()) {
            return StudyMateTheme.SUCCESS;
        }
        return sesi.isTerlambat() ? StudyMateTheme.DANGER : StudyMateTheme.WARNING;
    }

    // Pelacakan mouse untuk efek hover baris
    private void aturInteraksiTabel() {
        tableJadwal.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                setBarisHover(tableJadwal.rowAtPoint(e.getPoint()));
            }
        });
        tableJadwal.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                setBarisHover(-1);
            }
        });
    }

    // Header tabel: huruf kapital kecil dengan jarak antarhuruf, selaras dengan gaya badge tema
    private void aturHeaderTabel() {
        JTableHeader header = tableJadwal.getTableHeader();
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                String teks = (value == null) ? "" : value.toString().toUpperCase();
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, teks, false, false, row, column);
                lbl.setFont(FONT_HEADER_TABEL);
                lbl.setForeground(StudyMateTheme.TEXT_MUTED);
                lbl.setBackground(StudyMateTheme.BG_SUBTLE);
                lbl.setOpaque(true);
                switch (column) {
                    case 0: case 3: case 4: case 8:
                        lbl.setHorizontalAlignment(SwingConstants.CENTER);
                        break;
                    case 5: case 6:
                        lbl.setHorizontalAlignment(SwingConstants.RIGHT);
                        break;
                    default:
                        lbl.setHorizontalAlignment(SwingConstants.LEFT);
                        break;
                }
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, StudyMateTheme.BORDER_SOFT),
                        BorderFactory.createEmptyBorder(0, 10, 0, 10)
                ));
                return lbl;
            }
        });
    }

    // Mengatur lebar kolom dan renderer khusus badge/perataan angka
    private void aturKolomTabel() {
        TableColumnModel cm = tableJadwal.getColumnModel();
        SelTeks idRenderer = new SelTeks(SwingConstants.CENTER, GAYA_ID);
        SelTeks utamaRenderer = new SelTeks(SwingConstants.LEFT, GAYA_UTAMA);
        SelTeks biasaRenderer = new SelTeks(SwingConstants.LEFT, GAYA_BIASA);
        SelTeks tenggatRenderer = new SelTeks(SwingConstants.CENTER, GAYA_TENGGAT);
        SelTeks angkaRenderer = new SelTeks(SwingConstants.RIGHT, GAYA_BIASA);

        cm.getColumn(0).setPreferredWidth(56);
        cm.getColumn(0).setMaxWidth(70);
        cm.getColumn(0).setCellRenderer(idRenderer);

        cm.getColumn(1).setPreferredWidth(190);
        cm.getColumn(1).setCellRenderer(utamaRenderer);
        cm.getColumn(2).setPreferredWidth(185);
        cm.getColumn(2).setCellRenderer(biasaRenderer);

        cm.getColumn(3).setPreferredWidth(132);
        cm.getColumn(3).setMinWidth(122);
        cm.getColumn(3).setCellRenderer(new SelBadge(false));

        cm.getColumn(4).setPreferredWidth(134);
        cm.getColumn(4).setMinWidth(124);
        cm.getColumn(4).setCellRenderer(tenggatRenderer);

        cm.getColumn(5).setPreferredWidth(84);
        cm.getColumn(5).setMinWidth(76);
        cm.getColumn(5).setCellRenderer(angkaRenderer);

        cm.getColumn(6).setPreferredWidth(70);
        cm.getColumn(6).setMinWidth(64);
        cm.getColumn(6).setCellRenderer(angkaRenderer);

        cm.getColumn(7).setPreferredWidth(140);
        cm.getColumn(7).setCellRenderer(biasaRenderer);

        cm.getColumn(8).setPreferredWidth(112);
        cm.getColumn(8).setMinWidth(104);
        cm.getColumn(8).setCellRenderer(new SelBadge(true));
    }

    // Chip dibuat sekali, lalu hanya jumlah dan status aktifnya yang diperbarui agar transisinya halus
    private void perbaruiRekapJenis(Map<JenisSesi, Integer> hitungJenis) {
        if (daftarChip.isEmpty()) {
            JLabel lblJudulRekap = new JLabel("Rekap Jenis:");
            lblJudulRekap.setFont(StudyMateTheme.FONT_CAPTION);
            lblJudulRekap.setForeground(StudyMateTheme.TEXT_MUTED);
            panelRekapJenis.add(lblJudulRekap);
            for (JenisSesi js : JenisSesi.values()) {
                ChipJenis chip = new ChipJenis(js);
                daftarChip.add(chip);
                panelRekapJenis.add(chip);
            }
        }
        Object jenisTerpilih = cmbFilterJenis.getSelectedItem();
        for (ChipJenis chip : daftarChip) {
            chip.setData(hitungJenis.getOrDefault(chip.jenis, 0), chip.jenis.getKode().equals(jenisTerpilih));
        }
        panelRekapJenis.revalidate();
        panelRekapJenis.repaint();
    }

    // Memperbarui status aktif tombol aksi berdasarkan baris terpilih
    private void perbaruiStatusSeleksi() {
        int row = tableJadwal.getSelectedRow();
        boolean adaPilihan = (row >= 0 && row < dataSaatIni.size());
        btnToggleStatus.setEnabled(adaPilihan);
        btnEdit.setEnabled(adaPilihan);
        btnHapus.setEnabled(adaPilihan);

        if (adaPilihan) {
            SesiBelajar sesi = dataSaatIni.get(row);
            lblInfoSeleksi.setText("Terpilih: #" + sesi.getIdSesi() + " - " + sesi.getMataKuliah() + " (" + sesi.getTopik() + ")");
            lblInfoSeleksi.setForeground(StudyMateTheme.PRIMARY);
        } else {
            lblInfoSeleksi.setText("Pilih satu baris untuk ubah status, edit, atau hapus.");
            lblInfoSeleksi.setForeground(StudyMateTheme.TEXT_MUTED);
        }
    }

    // Menampilkan indikator sedang memuat data dari database pada EDT
    public void tampilkanSedangMemuat() {
        SwingUtilities.invokeLater(() -> {
            memuat = true;
            tampilBanner(StudyMateTheme.BannerType.INFO, "Memuat data riwayat sesi belajar terbaru dari database...");
            if (tableModel.getRowCount() == 0) {
                mulaiTimerTabel();
            }
            revalidate();
            repaint();
        });
    }

    // Menampilkan pesan error database secara informatif pada EDT
    public void tampilkanError(String pesanError) {
        SwingUtilities.invokeLater(() -> {
            memuat = false;
            modeKosong = KOSONG_GAGAL;
            tampilBanner(StudyMateTheme.BannerType.ERROR, pesanError);
            tableJadwal.repaint();
            revalidate();
            repaint();
        });
    }

    // Meminta MainFrame menjalankan MuatJadwalThread sesuai filter aktif
    public void mintaMuatData() {
        if (listener != null) {
            String jenis = (String) cmbFilterJenis.getSelectedItem();
            String status = (String) cmbFilterStatus.getSelectedItem();
            String keyword = txtCari.getText();
            tampilkanSedangMemuat();
            listener.onMintaMuatUlang(jenis, status, keyword);
        }
    }

    // Menampilkan daftar SesiBelajar ke JTable dan menghitung ringkasan secara polimorfik di EDT
    public void tampilkanDaftarSesi(List<SesiBelajar> daftarSesi) {
        SwingUtilities.invokeLater(() -> {
            memuat = false;
            modeKosong = KOSONG_BIASA;
            this.dataSaatIni = (daftarSesi != null) ? new ArrayList<>(daftarSesi) : new ArrayList<>();
            tableModel.setRowCount(0);
            barisKilat = -1;

            boolean putarBaris = putarRevealBerikutnya;
            boolean dariNol = hitungDariNol;
            putarRevealBerikutnya = false;
            hitungDariNol = false;
            siapkanAnimasiBaris(dataSaatIni.size(), putarBaris);

            int jumlahSelesai = 0;
            int jumlahTerlambat = 0;
            int totalDurasi = 0;
            int durasiSelesai = 0;
            int jumlahBelum = 0;
            double totalBeban = 0.0;
            Map<JenisSesi, Integer> hitungJenis = new EnumMap<>(JenisSesi.class);

            // Iterasi menggunakan tipe induk SesiBelajar dan interface DapatDipantau (polymorphism)
            for (SesiBelajar sesi : dataSaatIni) {
                DapatDipantau pantauan = sesi;
                double beban = sesi.hitungBebanBelajar();
                JenisSesi js = sesi.getJenisSesiEnum();
                hitungJenis.put(js, hitungJenis.getOrDefault(js, 0) + 1);

                Object[] row = {
                    sesi.getIdSesi(),
                    sesi.getMataKuliah(),
                    sesi.getTopik(),
                    sesi.getJenisSesi(),
                    sesi.getTenggatWaktu().format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS),
                    sesi.getDurasiMenit() + " mnt",
                    String.format("%.2f", beban),
                    sesi.getLabelDetailKhusus(),
                    pantauan.getRingkasanStatus()
                };
                tableModel.addRow(row);

                totalDurasi += sesi.getDurasiMenit();
                totalBeban += beban;
                if (pantauan.isSelesai()) {
                    jumlahSelesai++;
                    durasiSelesai += sesi.getDurasiMenit();
                } else if (sesi.isTerlambat()) {
                    jumlahTerlambat++;
                } else {
                    jumlahBelum++;
                }
            }

            perbaruiRekapJenis(hitungJenis);

            totalBeban = Math.round(totalBeban * 100.0) / 100.0;
            int total = dataSaatIni.size();
            double persenSelesai = (total == 0) ? 0.0 : (jumlahSelesai * 100.0 / total);

            pillJumlah.setText(total + " sesi");

            // Angka KPI menghitung naik (dari 0 saat tab baru dibuka, selain itu dari nilai sebelumnya)
            if (dariNol) {
                animTotal.mulaiDariNol();
                animSelesai.mulaiDariNol();
                animTerlambat.mulaiDariNol();
                animDurasi.mulaiDariNol();
            }
            animTotal.ke(total, total == 0 ? "Belum ada sesi cocok" : "Sesi terdaftar pada filter ini");
            animSelesai.ke(jumlahSelesai, String.format("%.1f%% dari sesi tampil", persenSelesai));
            animTerlambat.ke(
                    jumlahTerlambat,
                    jumlahTerlambat == 0 ? "Tidak ada sesi terlambat" : "Lewat tenggat & belum selesai"
            );
            cardTerlambat.setAccentColor(jumlahTerlambat == 0 ? StudyMateTheme.SUCCESS : StudyMateTheme.DANGER);
            animDurasi.ke(
                    totalDurasi,
                    StudyMateTheme.formatDurasiJamMenit(totalDurasi) + " | Beban: " + String.format("%.2f", totalBeban)
            );

            // Bilah rasio pada kartu KPI terisi dengan animasi (mulai dari kosong saat tab baru dibuka)
            if (dariNol) {
                cardTotalSesi.resetRasio();
                cardSesiSelesai.resetRasio();
                cardTerlambat.resetRasio();
                cardDurasiBeban.resetRasio();
            }
            float satuan = (total == 0) ? 0f : 1f / total;
            cardTotalSesi.setRasio(jumlahSelesai * satuan, jumlahBelum * satuan, jumlahTerlambat * satuan);
            cardSesiSelesai.setRasio(jumlahSelesai * satuan);
            cardTerlambat.setRasio(jumlahTerlambat * satuan);
            cardDurasiBeban.setRasio(totalDurasi == 0 ? 0f : durasiSelesai / (float) totalDurasi);
            cardTotalSesi.setToolTipText("Selesai " + jumlahSelesai + ", belum " + jumlahBelum + ", terlambat " + jumlahTerlambat);
            cardSesiSelesai.setToolTipText(jumlahSelesai + " dari " + total + " sesi sudah selesai");
            cardTerlambat.setToolTipText(jumlahTerlambat + " dari " + total + " sesi lewat tenggat dan belum selesai");
            cardDurasiBeban.setToolTipText("Durasi sesi selesai: " + durasiSelesai + " dari " + totalDurasi + " mnt");

            // Baris yang baru diubah statusnya berkilat halus sebagai konfirmasi perubahan
            if (idSorot >= 0) {
                for (int i = 0; i < dataSaatIni.size(); i++) {
                    if (dataSaatIni.get(i).getIdSesi() == idSorot) {
                        warnaKilat = warnaStatus(dataSaatIni.get(i));
                        barisKilat = i;
                        mulaiKilat = System.nanoTime();
                        mulaiTimerTabel();
                        break;
                    }
                }
                idSorot = -1;
            }

            adaTerlambat = jumlahTerlambat > 0;
            aturPulse();

            String jamSync = LocalTime.now().format(FORMAT_JAM);
            if (total == 0) {
                tampilBanner(
                        StudyMateTheme.BannerType.WARNING,
                        "Tidak ditemukan sesi belajar sesuai filter saat ini (sinkronisasi pukul " + jamSync + ")."
                );
            } else {
                tampilBanner(
                        StudyMateTheme.BannerType.SUCCESS,
                        "Menampilkan " + total + " sesi belajar terbaru dari database (sinkronisasi pukul " + jamSync + ")."
                );
            }

            perbaruiStatusSeleksi();
            tableJadwal.revalidate();
            tableJadwal.repaint();
            revalidate();
            repaint();
        });
    }

    // Mengambil objek SesiBelajar dari baris tabel yang sedang dipilih pengguna
    private SesiBelajar ambilSesiTerpilih() {
        int barisTerpilih = tableJadwal.getSelectedRow();
        if (barisTerpilih < 0 || barisTerpilih >= dataSaatIni.size()) {
            tampilBanner(
                    StudyMateTheme.BannerType.WARNING,
                    "Silakan pilih salah satu baris pada tabel terlebih dahulu."
            );
            return null;
        }
        return dataSaatIni.get(barisTerpilih);
    }

    // Mengubah status SELESAI <-> BELUM menggunakan method interface DapatDipantau lalu simpan ke DB via Thread
    private void prosesUbahStatus() {
        SesiBelajar sesi = ambilSesiTerpilih();
        if (sesi == null) {
            return;
        }

        DapatDipantau pantauan = sesi;
        if (pantauan.isSelesai()) {
            pantauan.tandaiBelumSelesai();
        } else {
            pantauan.tandaiSelesai();
        }

        tampilBanner(StudyMateTheme.BannerType.INFO, "Memperbarui status sesi #" + sesi.getIdSesi() + "...");

        SimpanSesiRunnable task = new SimpanSesiRunnable(
                jadwalDAO,
                SimpanSesiRunnable.ModeAksi.UBAH_STATUS,
                sesi.getIdSesi(),
                sesi.getStatus(),
                pesan -> SwingUtilities.invokeLater(() -> {
                    idSorot = sesi.getIdSesi();
                    tampilBanner(StudyMateTheme.BannerType.SUCCESS, pesan);
                    if (listener != null) {
                        listener.onAksiSelesai(pesan);
                    }
                }),
                pesanError -> SwingUtilities.invokeLater(() -> tampilkanError(pesanError))
        );
        new Thread(task).start();
    }

    // Mengirim data sesi terpilih ke PanelFormSesi untuk diedit
    private void prosesEdit() {
        SesiBelajar sesi = ambilSesiTerpilih();
        if (sesi != null && listener != null) {
            listener.onPilihEditSesi(sesi);
        }
    }

    // Menghapus sesi terpilih dari MySQL setelah konfirmasi pengguna menggunakan SimpanSesiRunnable
    private void prosesHapus() {
        SesiBelajar sesi = ambilSesiTerpilih();
        if (sesi == null) {
            return;
        }

        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Hapus sesi \"" + sesi.getTopik() + "\" pada mata kuliah " + sesi.getMataKuliah() + "?",
                "Konfirmasi Hapus Sesi",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (konfirmasi == JOptionPane.YES_OPTION) {
            tampilBanner(StudyMateTheme.BannerType.INFO, "Menghapus sesi #" + sesi.getIdSesi() + "...");
            SimpanSesiRunnable task = new SimpanSesiRunnable(
                    jadwalDAO,
                    SimpanSesiRunnable.ModeAksi.HAPUS,
                    sesi.getIdSesi(),
                    null,
                    pesan -> SwingUtilities.invokeLater(() -> {
                        tampilBanner(StudyMateTheme.BannerType.SUCCESS, pesan);
                        if (listener != null) {
                            listener.onAksiSelesai(pesan);
                        }
                    }),
                    pesanError -> SwingUtilities.invokeLater(() -> tampilkanError(pesanError))
            );
            new Thread(task).start();
        }
    }

    // ===================== Tabel, renderer, dan komponen animasi =====================

    // JTable riwayat: tooltip isi sel + tampilan kosong / memuat / gagal saat tidak ada baris
    private class TabelRiwayat extends JTable {
        TabelRiwayat(TableModel model) {
            super(model);
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            int row = rowAtPoint(e.getPoint());
            int col = columnAtPoint(e.getPoint());
            if (row >= 0 && col >= 0) {
                Object val = getValueAt(row, col);
                return val != null ? val.toString() : null;
            }
            return super.getToolTipText(e);
        }

        @Override
        public void paint(Graphics g) {
            super.paint(g);
            if (getRowCount() == 0) {
                Graphics2D g2 = (Graphics2D) g.create();
                gambarKosong(g2, getVisibleRect());
                g2.dispose();
            }
        }
    }

    // Menggambar keadaan tabel tanpa baris: spinner saat memuat, ikon daftar kosong, atau tanda gagal
    private void gambarKosong(Graphics2D g2, Rectangle r) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int cx = r.x + r.width / 2;
        int cy = r.y + r.height / 2 - 18;
        boolean gagal = (modeKosong == KOSONG_GAGAL);
        String judul;
        String ket;

        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (memuat) {
            g2.setColor(StudyMateTheme.BORDER_SOFT);
            g2.drawOval(cx - 20, cy - 20, 40, 40);
            int sudut = (int) ((System.nanoTime() / 4_000_000L) % 360);
            g2.setColor(StudyMateTheme.PRIMARY);
            g2.drawArc(cx - 20, cy - 20, 40, 40, -sudut, 110);
            judul = "Memuat riwayat sesi...";
            ket = "Mengambil data terbaru dari database.";
        } else {
            Color aksen = gagal ? StudyMateTheme.DANGER : StudyMateTheme.PRIMARY;
            g2.setColor(gagal ? StudyMateTheme.DANGER_SOFT : StudyMateTheme.PRIMARY_SOFT);
            g2.fillOval(cx - 32, cy - 32, 64, 64);
            g2.setColor(aksen);
            if (gagal) {
                g2.drawLine(cx, cy - 14, cx, cy + 3);
                g2.fillOval(cx - 2, cy + 10, 5, 5);
                judul = "Data gagal dimuat";
                ket = "Periksa koneksi database, lalu terapkan filter untuk mencoba lagi.";
            } else {
                g2.drawLine(cx - 12, cy - 10, cx + 12, cy - 10);
                g2.drawLine(cx - 12, cy, cx + 12, cy);
                g2.drawLine(cx - 12, cy + 10, cx + 2, cy + 10);
                judul = "Belum ada riwayat sesi";
                ket = "Ubah filter atau tambahkan sesi belajar baru agar muncul di sini.";
            }
        }

        g2.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        g2.setColor(StudyMateTheme.TEXT_PRIMARY);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(judul, cx - fm.stringWidth(judul) / 2, cy + 56);

        g2.setFont(StudyMateTheme.FONT_CAPTION);
        g2.setColor(StudyMateTheme.TEXT_MUTED);
        fm = g2.getFontMetrics();
        g2.drawString(ket, cx - fm.stringWidth(ket) / 2, cy + 76);
    }

    // Renderer sel teks: zebra + hover halus + animasi baris masuk + garis aksen pada baris terpilih
    private class SelTeks extends DefaultTableCellRenderer {
        private final int rata;
        private final int gaya;
        private Color warnaStripe; // Penanda status di tepi kiri baris (kolom ID)
        private boolean stripePenuh; // Baris terpilih: garis penuh berwarna primer

        SelTeks(int rata, int gaya) {
            this.rata = rata;
            this.gaya = gaya;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, false, false, row, column);
            float rv = progresReveal(row);
            SesiBelajar sesi = (row >= 0 && row < dataSaatIni.size()) ? dataSaatIni.get(row) : null;

            String teks = (value == null) ? "" : value.toString();
            Color fg = StudyMateTheme.TEXT_SECONDARY;
            Font font = StudyMateTheme.FONT_BODY;
            switch (gaya) {
                case GAYA_ID:
                    teks = "#" + teks;
                    fg = StudyMateTheme.TEXT_MUTED;
                    font = StudyMateTheme.FONT_CAPTION;
                    break;
                case GAYA_UTAMA:
                    fg = StudyMateTheme.TEXT_PRIMARY;
                    font = StudyMateTheme.FONT_BODY_BOLD;
                    break;
                case GAYA_TENGGAT:
                    if (sesi != null && sesi.isTerlambat()) {
                        fg = StudyMateTheme.DANGER_TEXT;
                        font = StudyMateTheme.FONT_BODY_BOLD;
                    }
                    break;
                default:
                    break;
            }

            lbl.setText(teks);
            lbl.setFont(font);
            lbl.setHorizontalAlignment(rata);
            lbl.setForeground(alfa(fg, rv));
            lbl.setBackground(latarBaris(row, isSelected));
            int geser = (rata == SwingConstants.LEFT) ? Math.round((1f - rv) * 16f) : 0;
            lbl.setBorder(BorderFactory.createEmptyBorder(0, 10 + geser, 0, 10));
            warnaStripe = null;
            if (gaya == GAYA_ID && sesi != null) {
                stripePenuh = isSelected;
                warnaStripe = isSelected ? StudyMateTheme.PRIMARY : alfa(warnaStatus(sesi), rv);
            }
            return lbl;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (warnaStripe != null) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(warnaStripe);
                if (stripePenuh) {
                    g2.fillRect(0, 0, 4, getHeight());
                } else {
                    g2.fillRoundRect(-3, 10, 6, getHeight() - 20, 6, 6);
                }
                g2.dispose();
            }
        }
    }

    // Renderer badge (pill) dengan titik penanda warna, digambar langsung agar cepat dan mendukung fade baris masuk
    private class SelBadge extends DefaultTableCellRenderer {
        private final boolean modeStatus;
        private Color pillBg = StudyMateTheme.BG_SUBTLE;
        private Color pillFg = StudyMateTheme.TEXT_SECONDARY;
        private Color latar = Color.WHITE;
        private String teksPill = "";
        private float opasitas = 1f;
        private boolean denyut = false; // Titik penanda berdenyut pada badge TERLAMBAT

        SelBadge(boolean modeStatus) {
            this.modeStatus = modeStatus;
            setOpaque(true);
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String teks = (value == null) ? "" : value.toString();

            if (modeStatus) {
                if ("SELESAI".equalsIgnoreCase(teks)) {
                    pillBg = StudyMateTheme.SUCCESS_SOFT;
                    pillFg = StudyMateTheme.SUCCESS_TEXT;
                    teksPill = "SELESAI";
                } else if (teks.toUpperCase().contains("TERLAMBAT")) {
                    pillBg = StudyMateTheme.DANGER_SOFT;
                    pillFg = StudyMateTheme.DANGER_TEXT;
                    teksPill = "TERLAMBAT";
                } else {
                    pillBg = StudyMateTheme.WARNING_SOFT;
                    pillFg = StudyMateTheme.WARNING_TEXT;
                    teksPill = "BELUM";
                }
            } else {
                JenisSesi js = JenisSesi.fromDatabase(teks);
                pillBg = StudyMateTheme.softColorForJenisSesi(js.getKode());
                pillFg = StudyMateTheme.textColorForJenisSesi(js.getKode());
                teksPill = js.getLabelTampil().toUpperCase();
            }

            denyut = modeStatus && "TERLAMBAT".equals(teksPill);
            latar = latarBaris(row, isSelected);
            opasitas = progresReveal(row);
            setBackground(latar);
            setText("");
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Latar sel tabel
            g2.setColor(latar);
            g2.fillRect(0, 0, getWidth(), getHeight());

            g2.setComposite(AlphaComposite.SrcOver.derive(klem(opasitas)));
            g2.setFont(StudyMateTheme.FONT_BADGE);
            FontMetrics fm = g2.getFontMetrics();
            int teksW = fm.stringWidth(teksPill);
            int dot = 6;
            int jarakDot = 6;
            int padX = 11;
            int pillH = 24;
            boolean tampilDot = (padX * 2 + dot + jarakDot + teksW) <= getWidth() - 6;
            int konten = tampilDot ? (dot + jarakDot + teksW) : teksW;
            int pillW = Math.min(getWidth() - 6, konten + padX * 2);
            int px = (getWidth() - pillW) / 2;
            int py = (getHeight() - pillH) / 2;

            g2.setColor(pillBg);
            g2.fillRoundRect(px, py, pillW, pillH, pillH, pillH);

            g2.setColor(pillFg);
            int sx = px + (pillW - konten) / 2;
            if (tampilDot) {
                if (denyut) {
                    // Gelombang tipis yang melebar lalu memudar di sekitar titik penanda sesi terlambat
                    float fase = Math.floorMod(System.nanoTime() / 1_000_000L, (long) DURASI_DENYUT_MS) / (float) DURASI_DENYUT_MS;
                    float jari = dot / 2f + 5f * easeOut(fase);
                    float cx = sx + dot / 2f;
                    float cy = py + pillH / 2f;
                    g2.setColor(alfa(StudyMateTheme.DANGER, 0.45f * (1f - fase)));
                    g2.fill(new Ellipse2D.Float(cx - jari, cy - jari, jari * 2f, jari * 2f));
                    g2.setColor(pillFg);
                }
                g2.fillOval(sx, py + (pillH - dot) / 2, dot, dot);
                sx += dot + jarakDot;
            }
            int ty = py + (pillH - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(teksPill, sx, ty);

            g2.dispose();
        }
    }

    // Pembungkus yang memunculkan isinya dengan fade + geser naik (dipakai untuk animasi masuk halaman dan banner)
    private static class PanelMuncul extends JPanel {
        private final int offsetY;
        private float progres = 1f;
        private int tunda = 0;
        private int durasi = DURASI_MASUK_MS;
        private long mulai = 0L;
        private Timer timer;
        private BufferedImage buffer;

        PanelMuncul(JComponent isi, int offsetY) {
            super(new BorderLayout());
            this.offsetY = offsetY;
            setOpaque(false);
            add(isi, BorderLayout.CENTER);
        }

        void putar(int tundaMs, int durasiMs) {
            if (timer != null) {
                timer.stop();
            }
            tunda = tundaMs;
            durasi = durasiMs;
            mulai = System.nanoTime();
            progres = 0f;
            timer = new Timer(15, e -> {
                float t = ((System.nanoTime() - mulai) / 1_000_000f - tunda) / durasi;
                if (t >= 1f) {
                    progres = 1f;
                    buffer = null;
                    ((Timer) e.getSource()).stop();
                } else {
                    progres = easeOut(t);
                }
                repaint();
            });
            timer.start();
            repaint();
        }

        // Selama animasi, repaint anak harus melewati paint() panel ini agar efek transparansi konsisten
        @Override
        public boolean isOptimizedDrawingEnabled() {
            return progres >= 1f;
        }

        @Override
        public void paint(Graphics g) {
            int w = getWidth();
            int h = getHeight();
            if (progres >= 1f || w <= 0 || h <= 0) {
                super.paint(g);
                return;
            }
            if (progres <= 0f) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                double skala = Math.max(1.0, g2.getTransform().getScaleX());
                int bw = (int) Math.ceil(w * skala);
                int bh = (int) Math.ceil(h * skala);
                if (buffer == null || buffer.getWidth() != bw || buffer.getHeight() != bh) {
                    buffer = new BufferedImage(bw, bh, BufferedImage.TYPE_INT_ARGB);
                }
                Graphics2D bg = buffer.createGraphics();
                bg.setComposite(AlphaComposite.Clear);
                bg.fillRect(0, 0, bw, bh);
                bg.setComposite(AlphaComposite.SrcOver);
                bg.scale(skala, skala);
                bg.setClip(0, 0, w, h);
                super.paint(bg);
                bg.dispose();

                g2.setComposite(AlphaComposite.SrcOver.derive(progres));
                g2.translate(0, Math.round((1f - progres) * offsetY));
                g2.scale(1.0 / skala, 1.0 / skala);
                g2.drawImage(buffer, 0, 0, null);
            } finally {
                g2.dispose();
            }
        }
    }

    // Chip jumlah sesi per jenis dengan warna jenisnya; klik untuk memfilter jenis tersebut, klik lagi untuk kembali ke SEMUA.
    // Transisi hover dan status aktif dianimasikan, jenis tanpa sesi pada hasil saat ini dibuat lebih pudar.
    private class ChipJenis extends JComponent {
        private final JenisSesi jenis;
        private final Color aksen;
        private final Color lembut;
        private final Color teks;
        private final String label;
        private int jumlah = 0;
        private boolean aktif = false;
        private boolean diAtas = false;
        private float aktifAnim = 0f;
        private float hover = 0f;
        private final Timer timer;

        ChipJenis(JenisSesi jenis) {
            this.jenis = jenis;
            this.aksen = StudyMateTheme.colorForJenisSesi(jenis.getKode());
            this.lembut = StudyMateTheme.softColorForJenisSesi(jenis.getKode());
            this.teks = StudyMateTheme.textColorForJenisSesi(jenis.getKode());
            this.label = jenis.getLabelTampil();
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Klik untuk menampilkan hanya sesi " + label + ", klik lagi untuk semua jenis");
            timer = new Timer(15, e -> langkah());
            timer.setCoalesce(true);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    diAtas = true;
                    mulai();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    diAtas = false;
                    mulai();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (contains(e.getPoint())) {
                        pilihJenis();
                    }
                }
            });
        }

        void setData(int jumlah, boolean aktif) {
            boolean lebarBerubah = (this.jumlah != jumlah);
            this.jumlah = jumlah;
            this.aktif = aktif;
            if (lebarBerubah) {
                revalidate();
            }
            mulai();
        }

        private void pilihJenis() {
            boolean sudahAktif = jenis.getKode().equals(cmbFilterJenis.getSelectedItem());
            cmbFilterJenis.setSelectedItem(sudahAktif ? "SEMUA" : jenis.getKode());
            terapkanFilter();
        }

        private void mulai() {
            if (!timer.isRunning()) {
                timer.start();
            }
        }

        private void langkah() {
            boolean lagi = false;
            float targetAktif = aktif ? 1f : 0f;
            aktifAnim += (targetAktif - aktifAnim) * 0.25f;
            if (Math.abs(targetAktif - aktifAnim) < 0.02f) {
                aktifAnim = targetAktif;
            } else {
                lagi = true;
            }
            float targetHover = diAtas ? 1f : 0f;
            hover += (targetHover - hover) * 0.3f;
            if (Math.abs(targetHover - hover) < 0.02f) {
                hover = targetHover;
            } else {
                lagi = true;
            }
            if (!lagi) {
                timer.stop();
            }
            repaint();
        }

        private int lebarAngka(FontMetrics fm) {
            return Math.max(18, fm.stringWidth(String.valueOf(jumlah)) + 12);
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(StudyMateTheme.FONT_BADGE);
            return new Dimension(10 + 6 + 6 + fm.stringWidth(label) + 8 + lebarAngka(fm) + 5, 26);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            boolean pudar = (jumlah == 0 && !aktif);
            g2.setComposite(AlphaComposite.SrcOver.derive(pudar ? 0.55f + 0.45f * hover : 1f));

            g2.setColor(campur(lembut, aksen, 0.16f * aktifAnim + 0.06f * hover));
            g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
            float kuatBingkai = Math.max(aktifAnim, 0.5f * hover);
            if (kuatBingkai > 0.01f) {
                g2.setColor(alfa(aksen, kuatBingkai));
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, h - 2, h - 2);
            }

            g2.setFont(StudyMateTheme.FONT_BADGE);
            FontMetrics fm = g2.getFontMetrics();
            int cy = h / 2;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();

            g2.setColor(aksen);
            g2.fillOval(10, cy - 3, 6, 6);
            g2.setColor(teks);
            g2.drawString(label, 22, ty);

            // Gelembung jumlah: putih saat tidak aktif, berubah solid berwarna jenis saat aktif
            int xb = 22 + fm.stringWidth(label) + 8;
            int wb = lebarAngka(fm);
            int hb = 18;
            g2.setColor(campur(Color.WHITE, aksen, aktifAnim));
            g2.fillRoundRect(xb, cy - hb / 2, wb, hb, hb, hb);
            g2.setColor(campur(teks, Color.WHITE, aktifAnim));
            String angka = String.valueOf(jumlah);
            g2.drawString(angka, xb + (wb - fm.stringWidth(angka)) / 2, ty);
            g2.dispose();
        }
    }

    // Kartu KPI: efek hover (garis aksen melebar + bingkai aksen) dan bilah rasio di dasar kartu yang terisi dengan animasi halus.
    // Tanpa warna segmen bilah berisi satu segmen berwarna aksen; dengan warna segmen bilah menjadi bertumpuk.
    private static class KartuMetrik extends StudyMateTheme.MetricCard {
        private Color aksen;
        private final Color[] warnaSegmen;
        private final float[] segSekarang;
        private final float[] segTarget;
        private float hover = 0f;
        private boolean diAtas = false;
        private final Timer timer;

        KartuMetrik(String judul, String nilai, String sub, Color aksen, Color... warnaSegmen) {
            super(judul, nilai, sub, aksen);
            this.aksen = aksen;
            this.warnaSegmen = (warnaSegmen.length == 0) ? null : warnaSegmen;
            int jumlahSegmen = (this.warnaSegmen == null) ? 1 : this.warnaSegmen.length;
            segSekarang = new float[jumlahSegmen];
            segTarget = new float[jumlahSegmen];
            setBorder(BorderFactory.createEmptyBorder(14, 18, 22, 16)); // Ruang di bawah untuk bilah rasio
            timer = new Timer(15, e -> langkah());
            timer.setCoalesce(true);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    diAtas = true;
                    mulai();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    diAtas = false;
                    mulai();
                }
            });
        }

        // Mengatur isi bilah (0..1 per segmen) dan menganimasikannya dari kondisi sekarang
        void setRasio(float... rasio) {
            for (int i = 0; i < segTarget.length; i++) {
                segTarget[i] = (i < rasio.length) ? klem(rasio[i]) : 0f;
            }
            mulai();
        }

        // Mengosongkan bilah agar terisi ulang dari awal (dipakai saat tab dibuka)
        void resetRasio() {
            Arrays.fill(segSekarang, 0f);
            repaint();
        }

        private void mulai() {
            if (!timer.isRunning()) {
                timer.start();
            }
        }

        private void langkah() {
            boolean lagi = false;
            float targetHover = diAtas ? 1f : 0f;
            hover += (targetHover - hover) * 0.28f;
            if (Math.abs(targetHover - hover) < 0.02f) {
                hover = targetHover;
            } else {
                lagi = true;
            }
            for (int i = 0; i < segSekarang.length; i++) {
                segSekarang[i] += (segTarget[i] - segSekarang[i]) * 0.12f;
                if (Math.abs(segTarget[i] - segSekarang[i]) < 0.002f) {
                    segSekarang[i] = segTarget[i];
                } else {
                    lagi = true;
                }
            }
            if (!lagi) {
                timer.stop();
            }
            repaint();
        }

        @Override
        public void setAccentColor(Color accentColor) {
            this.aksen = accentColor;
            super.setAccentColor(accentColor);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Bilah rasio di dasar kartu
            int bx = 18;
            int bw = getWidth() - bx - 16;
            int bh = 4;
            int by = getHeight() - 16;
            if (bw > 8) {
                g2.setColor(StudyMateTheme.BORDER_SOFT);
                g2.fillRoundRect(bx, by, bw, bh, bh, bh);
                Shape klipAwal = g2.getClip();
                g2.clip(new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh));
                float x = bx;
                for (int i = 0; i < segSekarang.length; i++) {
                    float lebar = segSekarang[i] * bw;
                    int x0 = Math.round(x);
                    int x1 = Math.round(x + lebar);
                    if (x1 > x0) {
                        g2.setColor(warnaSegmen != null ? warnaSegmen[i] : aksen);
                        g2.fillRect(x0, by, x1 - x0, bh);
                    }
                    x += lebar;
                }
                g2.setClip(klipAwal);
            }

            if (hover > 0f) {
                g2.setColor(alfa(aksen, 0.55f * hover));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 2, 12, 12);
                g2.setColor(aksen);
                g2.fillRoundRect(0, 10, 4 + Math.round(3 * hover), Math.max(12, getHeight() - 20), 4, 4);
            }
            g2.dispose();
        }
    }

    // Penghitung angka pada kartu KPI: angka bergerak naik/turun menuju nilai baru
    private static class AnimAngka {
        private final StudyMateTheme.MetricCard kartu;
        private final String sufiks;
        private int nilai = 0;
        private Timer timer;

        AnimAngka(StudyMateTheme.MetricCard kartu, String sufiks) {
            this.kartu = kartu;
            this.sufiks = sufiks;
        }

        void mulaiDariNol() {
            if (timer != null) {
                timer.stop();
            }
            nilai = 0;
        }

        void ke(int target, String subteks) {
            if (timer != null) {
                timer.stop();
            }
            final int awal = nilai;
            if (awal == target) {
                kartu.setMetric(target + sufiks, subteks);
                return;
            }
            final long t0 = System.nanoTime();
            timer = new Timer(16, e -> {
                float t = (System.nanoTime() - t0) / 1_000_000f / 650f;
                if (t >= 1f) {
                    nilai = target;
                    ((Timer) e.getSource()).stop();
                } else {
                    nilai = awal + Math.round((target - awal) * easeOut(t));
                }
                kartu.setMetric(nilai + sufiks, subteks);
            });
            timer.setInitialDelay(0);
            timer.start();
        }
    }

    // Tombol dengan efek "tertekan": ukuran mengecil halus saat diklik, selain efek hover bawaan tema
    private static class TombolAnim extends StudyMateTheme.ModernButton {
        private float tekan = 0f;
        private boolean ditekan = false;
        private Timer timer;

        TombolAnim(String teks, StudyMateTheme.ButtonVariant variant) {
            super(teks, variant);
            timer = new Timer(15, e -> {
                float target = ditekan ? 1f : 0f;
                tekan += (target - tekan) * 0.35f;
                if (Math.abs(target - tekan) < 0.02f) {
                    tekan = target;
                    timer.stop();
                }
                repaint();
            });
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (isEnabled()) {
                        ditekan = true;
                        timer.start();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    ditekan = false;
                    timer.start();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    ditekan = false;
                    timer.start();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (tekan <= 0f) {
                super.paintComponent(g);
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            float s = 1f - 0.05f * tekan;
            g2.translate(getWidth() / 2.0, getHeight() / 2.0);
            g2.scale(s, s);
            g2.translate(-getWidth() / 2.0, -getHeight() / 2.0);
            super.paintComponent(g2);
            g2.dispose();
        }
    }
}
