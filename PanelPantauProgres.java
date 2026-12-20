import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List; // Wajib ditulis spesifik agar tidak bentrok dengan java.awt.List
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;


// Panel halaman Pantau Progres modern & interaktif:
// - Toolbar pencarian, filter jenis & status, kontrol pause/resume timer, segarkan, dan salin ringkasan
// - KPI Cards + Circular Progress Ring + Deadline Terdekat + Rekap Jenis Sesi
// - Mode Fokus Belajar (Pomodoro 15m/25m/45m/60m) terintegrasi dengan daftar sesi aktif
// - Progres per Mata Kuliah interaktif (klik untuk menyaring, urutkan) + Timer Realtime Tenggat & Overtime
public class PanelPantauProgres extends JPanel {

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String FILTER_SEMUA = "SEMUA";

    // Pilihan pengurutan daftar mata kuliah
    private enum UrutMatkul {
        PERSEN_TERTINGGI("Persentase Tertinggi"),
        PERSEN_TERENDAH("Persentase Terendah"),
        OVERTIME_TERBANYAK("Overtime Terbanyak"),
        JUMLAH_SESI("Jumlah Sesi"),
        NAMA_AZ("Nama A-Z");

        final String label;

        UrutMatkul(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    // Pilihan pengurutan daftar timer sesi
    private enum UrutTimer {
        PALING_MENDESAK("Paling Mendesak"),
        DURASI_TERBESAR("Durasi Terbesar"),
        TOPIK_AZ("Topik A-Z");

        final String label;

        UrutTimer(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final JadwalDAO jadwalDAO; // Opsional untuk aksi cepat "Tandai Selesai" / "Buka Lagi"
    private final Runnable onStatusBerubah; // Callback sinkronisasi ke MainFrame

    // Header & Toolbar
    private StudyMateTheme.StatusBanner statusBanner;
    private StudyMateTheme.ModernTextField txtCari;
    private JComboBox<String> cmbFilterJenis;
    private JComboBox<String> cmbFilterStatus;
    private StudyMateTheme.PillBadge badgeTimerStatus;
    private StudyMateTheme.ModernButton btnJedaTimer;
    private StudyMateTheme.ModernButton btnSegarkan;
    private StudyMateTheme.ModernButton btnSalinRingkasan;

    // KPI Cards
    private StudyMateTheme.MetricCard cardTotalSesi;
    private StudyMateTheme.MetricCard cardSesiSelesai;
    private StudyMateTheme.MetricCard cardBelumSelesai;
    private StudyMateTheme.MetricCard cardTerlambat;

    // Overall Progress + Donut Ring + Sorotan Deadline Terdekat
    private CircularProgressRing ringKeseluruhan;
    private JLabel lblPersenKeseluruhan;
    private JLabel lblDetailKeseluruhan;
    private StudyMateTheme.ModernProgressBar barKeseluruhan;
    private StudyMateTheme.PillBadge badgeBebanProgres;
    private StudyMateTheme.PillBadge badgeSisaDurasi;
    private JLabel lblDeadlineTerdekatJudul;
    private JLabel lblDeadlineTerdekatInfo;
    private StudyMateTheme.ModernButton btnFokusTerdekat;
    private JPanel panelRekapJenis;

    // Mode Fokus Belajar (Pomodoro)
    private JComboBox<Object> cmbSesiFokus;
    private JLabel lblFocusTimer;
    private StudyMateTheme.PillBadge badgeFocusStatus;
    private StudyMateTheme.ModernProgressBar barFocus;
    private StudyMateTheme.ModernButton btnFocusMulai;
    private StudyMateTheme.ModernButton btnFocusReset;
    private final Map<Integer, StudyMateTheme.ModernButton> presetFocusButtons = new LinkedHashMap<>();

    // Kolom Kiri (Mata Kuliah) & Kolom Kanan (Timer Realtime)
    private JComboBox<UrutMatkul> cmbUrutMatkul;
    private StudyMateTheme.ModernButton btnResetMatkul;
    private JPanel panelDaftarMatkul;

    private JComboBox<UrutTimer> cmbUrutTimer;
    private JCheckBox chkTampilkanSelesai;
    private JLabel lblSubTimer;
    private JPanel panelTimerAktif;

    // Data cache lokal & state interaktif
    private List<SesiBelajar> semuaDataTerbaru = new ArrayList<>();
    private String jamSyncTerakhir = "-";
    private String matkulTerpilih = null;
    private SesiBelajar sesiTerdekatSaatIni = null;
    private String ringkasanClipboardTerakhir = "";
    private boolean sedangRender = false;

    // State Swing Timer realtime & Mode Fokus
    private final List<KartuTimerSesi> kartuAktifBerjalan = new ArrayList<>();
    private final javax.swing.Timer timerRealtime;
    private boolean halamanAktif = false;
    private boolean timerDijedaManual = false;

    private int focusPresetMenit = 25;
    private int focusSisaDetik = 25 * 60;
    private boolean focusBerjalan = false;

    // Kelas internal untuk agregasi progres per mata kuliah
    private static class ProgresMatkul {
        final String namaMatkul;
        int totalSesi;
        int selesai;
        int terlambat;
        int totalDurasi;
        int sisaDurasi;
        double totalBeban;
        final List<String> daftarTopikBelum = new ArrayList<>();

        ProgresMatkul(String namaMatkul) {
            this.namaMatkul = namaMatkul;
        }

        double getPersenSelesai() {
            return totalSesi == 0 ? 0.0 : (selesai * 100.0 / totalSesi);
        }
    }

    // Item wrapper untuk ComboBox Mode Fokus agar menampilkan label rapi
    private static class ItemSesiFokus {
        final SesiBelajar sesi;

        ItemSesiFokus(SesiBelajar sesi) {
            this.sesi = sesi;
        }

        @Override
        public String toString() {
            if (sesi == null) {
                return "Fokus Bebas (Tanpa Sesi Terkait)";
            }
            String topik = sesi.getTopik();
            if (topik.length() > 30) {
                topik = topik.substring(0, 27) + "...";
            }
            return sesi.getMataKuliah() + " — " + topik;
        }
    }

    // Constructor tanpa argumen (tetap kompatibel dengan pemanggilan lama)
    public PanelPantauProgres() {
        this(null, null);
    }

    // Constructor dengan DAO & callback sinkronisasi agar tombol "Tandai Selesai" dapat langsung membekukan timer
    public PanelPantauProgres(JadwalDAO jadwalDAO, Runnable onStatusBerubah) {
        this.jadwalDAO = jadwalDAO;
        this.onStatusBerubah = onStatusBerubah;

        // Swing Timer berjalan di Event Dispatch Thread setiap 1 detik (coalesce aktif agar tick tidak menumpuk)
        this.timerRealtime = new javax.swing.Timer(1000, e -> onTickRealtime());
        this.timerRealtime.setCoalesce(true);

        initKomponen();
    }

    private void initKomponen() {
        setLayout(new BorderLayout());
        setBackground(StudyMateTheme.BG_CANVAS);

        StudyMateTheme.ScrollablePanel content = new StudyMateTheme.ScrollablePanel();
        content.setBackground(StudyMateTheme.BG_CANVAS);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));

        // 1. Banner Status + Toolbar Kontrol & Pencarian
        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.setAlignmentX(LEFT_ALIGNMENT);
        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Membuka halaman Pantau Progres...");

        StudyMateTheme.RoundedPanel toolbarCard = buatToolbarKontrol();
        toolbarCard.setAlignmentX(LEFT_ALIGNMENT);

        // 2. Grid 4 Kartu KPI Utama
        JPanel gridKpi = new JPanel(new GridLayout(1, 4, 14, 0));
        gridKpi.setOpaque(false);
        gridKpi.setAlignmentX(LEFT_ALIGNMENT);
        gridKpi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 114));

        cardTotalSesi = new StudyMateTheme.MetricCard("Total Sesi", "0", "0 mata kuliah tercatat", StudyMateTheme.PRIMARY);
        cardSesiSelesai = new StudyMateTheme.MetricCard("Sesi Selesai", "0", "0.0% tuntas", StudyMateTheme.SUCCESS);
        cardBelumSelesai = new StudyMateTheme.MetricCard("Sedang Berjalan", "0", "Timer hitung mundur aktif", StudyMateTheme.WARNING);
        cardTerlambat = new StudyMateTheme.MetricCard("Terlambat (Overtime)", "0", "Tidak ada tunggakan", StudyMateTheme.DANGER);

        gridKpi.add(cardTotalSesi);
        gridKpi.add(cardSesiSelesai);
        gridKpi.add(cardBelumSelesai);
        gridKpi.add(cardTerlambat);

        // 3. Kartu Progres Keseluruhan (Donut Ring + Bar + Deadline Terdekat + Rekap Jenis)
        StudyMateTheme.RoundedPanel overallCard = buatKartuProgresKeseluruhan();
        overallCard.setAlignmentX(LEFT_ALIGNMENT);

        // 4. Kartu Mode Fokus Belajar (Pomodoro Timer)
        StudyMateTheme.RoundedPanel focusCard = buatKartuModeFokus();
        focusCard.setAlignmentX(LEFT_ALIGNMENT);

        // 5. Bagian Bawah 2 Kolom: Progres per Mata Kuliah (kiri) + Timer Realtime Tenggat & Overtime (kanan)
        JPanel bottomGrid = buatGridBawah();
        bottomGrid.setAlignmentX(LEFT_ALIGNMENT);

        content.add(statusBanner);
        content.add(Box.createVerticalStrut(12));
        content.add(toolbarCard);
        content.add(Box.createVerticalStrut(14));
        content.add(gridKpi);
        content.add(Box.createVerticalStrut(14));
        content.add(overallCard);
        content.add(Box.createVerticalStrut(14));
        content.add(focusCard);
        content.add(Box.createVerticalStrut(16));
        content.add(bottomGrid);

        JScrollPane scrollPane = new JScrollPane(content);
        StudyMateTheme.stylePageScrollPane(scrollPane);
        add(scrollPane, BorderLayout.CENTER);
    }

    private StudyMateTheme.RoundedPanel buatToolbarKontrol() {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel(
                12, StudyMateTheme.BG_SURFACE, StudyMateTheme.BORDER_SOFT
        );
        card.setLayout(new BorderLayout(12, 8));
        card.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));

        // Kiri: Pencarian + Filter Jenis + Filter Status
        JPanel leftControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        leftControls.setOpaque(false);

        txtCari = new StudyMateTheme.ModernTextField(16, "Cari topik atau mata kuliah...");
        txtCari.setPreferredSize(new Dimension(210, 34));
        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                if (!sedangRender) renderUlangTampilan();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                if (!sedangRender) renderUlangTampilan();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                if (!sedangRender) renderUlangTampilan();
            }
        });

        JLabel lblJenis = new JLabel("Jenis:");
        lblJenis.setFont(StudyMateTheme.FONT_LABEL);
        lblJenis.setForeground(StudyMateTheme.TEXT_SECONDARY);

        cmbFilterJenis = new JComboBox<>(JenisSesi.semuaKodeDenganSemua());
        StudyMateTheme.styleComboBox(cmbFilterJenis);
        StudyMateTheme.applyJenisSesiComboRenderer(cmbFilterJenis);
        cmbFilterJenis.setPreferredSize(new Dimension(150, 34));
        cmbFilterJenis.addActionListener(e -> {
            if (!sedangRender) renderUlangTampilan();
        });

        JLabel lblStatus = new JLabel("Status:");
        lblStatus.setFont(StudyMateTheme.FONT_LABEL);
        lblStatus.setForeground(StudyMateTheme.TEXT_SECONDARY);

        cmbFilterStatus = new JComboBox<>(new String[]{"SEMUA", "BERJALAN", "SEGERA", "TERLAMBAT", "SELESAI"});
        StudyMateTheme.styleComboBox(cmbFilterStatus);
        cmbFilterStatus.setPreferredSize(new Dimension(132, 34));
        cmbFilterStatus.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                String val = value == null ? "SEMUA" : value.toString();
                switch (val) {
                    case "BERJALAN":
                        lbl.setText("Berjalan");
                        break;
                    case "SEGERA":
                        lbl.setText("Segera (< 2 jam)");
                        break;
                    case "TERLAMBAT":
                        lbl.setText("Terlambat");
                        break;
                    case "SELESAI":
                        lbl.setText("Selesai");
                        break;
                    default:
                        lbl.setText("Semua Status");
                        break;
                }
                lbl.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                return lbl;
            }
        });
        cmbFilterStatus.addActionListener(e -> {
            if (!sedangRender) renderUlangTampilan();
        });

        leftControls.add(txtCari);
        leftControls.add(lblJenis);
        leftControls.add(cmbFilterJenis);
        leftControls.add(lblStatus);
        leftControls.add(cmbFilterStatus);

        // Kanan: Badge Live Timer + Tombol Jeda/Lanjut + Segarkan + Salin Ringkasan
        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        rightControls.setOpaque(false);

        badgeTimerStatus = new StudyMateTheme.PillBadge("TIMER SIAP", StudyMateTheme.BG_SUBTLE, StudyMateTheme.TEXT_MUTED);

        btnJedaTimer = new StudyMateTheme.ModernButton("Jeda Timer", StudyMateTheme.ButtonVariant.SECONDARY);
        btnJedaTimer.setFont(StudyMateTheme.FONT_BADGE);
        btnJedaTimer.setMargin(new Insets(6, 11, 6, 11));
        btnJedaTimer.addActionListener(e -> toggleJedaTimerManual());

        btnSegarkan = new StudyMateTheme.ModernButton("Segarkan", StudyMateTheme.ButtonVariant.SECONDARY);
        btnSegarkan.setFont(StudyMateTheme.FONT_BADGE);
        btnSegarkan.setMargin(new Insets(6, 11, 6, 11));
        btnSegarkan.addActionListener(e -> {
            if (onStatusBerubah != null) {
                tampilkanSedangMemuat();
                onStatusBerubah.run();
            } else {
                jamSyncTerakhir = LocalTime.now().format(FORMAT_JAM);
                renderUlangTampilan();
            }
        });

        btnSalinRingkasan = new StudyMateTheme.ModernButton("Salin Ringkasan", StudyMateTheme.ButtonVariant.PRIMARY);
        btnSalinRingkasan.setFont(StudyMateTheme.FONT_BADGE);
        btnSalinRingkasan.setMargin(new Insets(6, 12, 6, 12));
        btnSalinRingkasan.addActionListener(e -> salinRingkasanKeClipboard());

        rightControls.add(badgeTimerStatus);
        rightControls.add(btnJedaTimer);
        rightControls.add(btnSegarkan);
        rightControls.add(btnSalinRingkasan);

        card.add(leftControls, BorderLayout.CENTER);
        card.add(rightControls, BorderLayout.EAST);
        return card;
    }

    private StudyMateTheme.RoundedPanel buatKartuProgresKeseluruhan() {
        StudyMateTheme.RoundedPanel overallCard = new StudyMateTheme.RoundedPanel();
        overallCard.setLayout(new BorderLayout(0, 12));
        overallCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        // Bagian atas: Donut Ring (kiri) + Info & Bar & Sorotan Deadline Terdekat (kanan)
        JPanel topContent = new JPanel(new BorderLayout(20, 0));
        topContent.setOpaque(false);

        ringKeseluruhan = new CircularProgressRing(0.0, StudyMateTheme.PRIMARY);
        ringKeseluruhan.setPreferredSize(new Dimension(112, 112));

        JPanel rightInfo = new JPanel();
        rightInfo.setOpaque(false);
        rightInfo.setLayout(new BoxLayout(rightInfo, BoxLayout.Y_AXIS));

        JPanel overallHeaderRow = new JPanel(new BorderLayout(10, 0));
        overallHeaderRow.setOpaque(false);
        overallHeaderRow.setAlignmentX(LEFT_ALIGNMENT);

        JPanel overallText = new JPanel();
        overallText.setOpaque(false);
        overallText.setLayout(new BoxLayout(overallText, BoxLayout.Y_AXIS));

        JLabel lblJudulOverall = new JLabel("Progres Penyelesaian Keseluruhan");
        lblJudulOverall.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulOverall.setForeground(StudyMateTheme.TEXT_PRIMARY);

        lblDetailKeseluruhan = new JLabel("0 dari 0 sesi telah diselesaikan");
        lblDetailKeseluruhan.setFont(StudyMateTheme.FONT_CAPTION);
        lblDetailKeseluruhan.setForeground(StudyMateTheme.TEXT_MUTED);

        overallText.add(lblJudulOverall);
        overallText.add(Box.createVerticalStrut(3));
        overallText.add(lblDetailKeseluruhan);

        JPanel overallBadges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        overallBadges.setOpaque(false);
        badgeSisaDurasi = new StudyMateTheme.PillBadge("Sisa: 0 menit", StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT);
        badgeBebanProgres = new StudyMateTheme.PillBadge("Beban Selesai: 0.00 / 0.00", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        lblPersenKeseluruhan = new JLabel("0.0%");
        lblPersenKeseluruhan.setFont(StudyMateTheme.FONT_METRIC_VALUE);
        lblPersenKeseluruhan.setForeground(StudyMateTheme.PRIMARY);
        overallBadges.add(badgeSisaDurasi);
        overallBadges.add(badgeBebanProgres);
        overallBadges.add(lblPersenKeseluruhan);

        overallHeaderRow.add(overallText, BorderLayout.CENTER);
        overallHeaderRow.add(overallBadges, BorderLayout.EAST);

        barKeseluruhan = new StudyMateTheme.ModernProgressBar(0.0, StudyMateTheme.PRIMARY);
        barKeseluruhan.setPreferredSize(new Dimension(200, 14));
        barKeseluruhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 14));
        barKeseluruhan.setAlignmentX(LEFT_ALIGNMENT);

        // Strip Sorotan Deadline Terdekat
        StudyMateTheme.RoundedPanel nearestStrip = new StudyMateTheme.RoundedPanel(
                10, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT
        );
        nearestStrip.setLayout(new BorderLayout(10, 0));
        nearestStrip.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        nearestStrip.setAlignmentX(LEFT_ALIGNMENT);
        nearestStrip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));

        JPanel nearestText = new JPanel();
        nearestText.setOpaque(false);
        nearestText.setLayout(new BoxLayout(nearestText, BoxLayout.Y_AXIS));

        lblDeadlineTerdekatJudul = new JLabel("Tenggat Terdekat: Belum ada sesi aktif");
        lblDeadlineTerdekatJudul.setFont(StudyMateTheme.FONT_LABEL);
        lblDeadlineTerdekatJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);

        lblDeadlineTerdekatInfo = new JLabel("Tambahkan sesi belajar untuk melihat prioritas terdekat.");
        lblDeadlineTerdekatInfo.setFont(StudyMateTheme.FONT_CAPTION);
        lblDeadlineTerdekatInfo.setForeground(StudyMateTheme.TEXT_MUTED);

        nearestText.add(lblDeadlineTerdekatJudul);
        nearestText.add(lblDeadlineTerdekatInfo);

        btnFokusTerdekat = new StudyMateTheme.ModernButton("Fokuskan Sesi Ini", StudyMateTheme.ButtonVariant.CHIP);
        btnFokusTerdekat.setFont(StudyMateTheme.FONT_BADGE);
        btnFokusTerdekat.setEnabled(false);
        btnFokusTerdekat.addActionListener(e -> fokuskanSesiTerdekat());

        nearestStrip.add(nearestText, BorderLayout.CENTER);
        nearestStrip.add(btnFokusTerdekat, BorderLayout.EAST);

        rightInfo.add(overallHeaderRow);
        rightInfo.add(Box.createVerticalStrut(10));
        rightInfo.add(barKeseluruhan);
        rightInfo.add(Box.createVerticalStrut(10));
        rightInfo.add(nearestStrip);

        topContent.add(ringKeseluruhan, BorderLayout.WEST);
        topContent.add(rightInfo, BorderLayout.CENTER);

        // Strip rekap jumlah & penyelesaian per jenis sesi (klik untuk memfilter)
        JPanel rekapWrap = new JPanel(new BorderLayout(0, 6));
        rekapWrap.setOpaque(false);
        rekapWrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudyMateTheme.BORDER_SOFT),
                BorderFactory.createEmptyBorder(10, 0, 0, 0)
        ));
        JLabel lblRekapTitle = new JLabel("Rekap per Jenis Sesi (klik untuk menyaring):");
        lblRekapTitle.setFont(StudyMateTheme.FONT_CAPTION);
        lblRekapTitle.setForeground(StudyMateTheme.TEXT_MUTED);
        panelRekapJenis = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        panelRekapJenis.setOpaque(false);
        rekapWrap.add(lblRekapTitle, BorderLayout.NORTH);
        rekapWrap.add(panelRekapJenis, BorderLayout.CENTER);

        overallCard.add(topContent, BorderLayout.CENTER);
        overallCard.add(rekapWrap, BorderLayout.SOUTH);
        return overallCard;
    }

    private StudyMateTheme.RoundedPanel buatKartuModeFokus() {
        StudyMateTheme.RoundedPanel focusCard = new StudyMateTheme.RoundedPanel(
                12, StudyMateTheme.BG_SURFACE, StudyMateTheme.BORDER_SOFT
        );
        focusCard.setLayout(new BorderLayout(16, 10));
        focusCard.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        focusCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 122));

        // Kiri: Judul + Pemilih Sesi + Preset Durasi
        JPanel leftBox = new JPanel();
        leftBox.setOpaque(false);
        leftBox.setLayout(new BoxLayout(leftBox, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblTitle = new JLabel("Mode Fokus Belajar (Pomodoro)");
        lblTitle.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblTitle.setForeground(StudyMateTheme.TEXT_PRIMARY);

        badgeFocusStatus = new StudyMateTheme.PillBadge("SIAP", StudyMateTheme.BG_SUBTLE, StudyMateTheme.TEXT_MUTED);
        titleRow.add(lblTitle);
        titleRow.add(badgeFocusStatus);

        JPanel selectorRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        selectorRow.setOpaque(false);
        selectorRow.setAlignmentX(LEFT_ALIGNMENT);

        cmbSesiFokus = new JComboBox<>();
        StudyMateTheme.styleComboBox(cmbSesiFokus);
        cmbSesiFokus.setPreferredSize(new Dimension(280, 32));
        cmbSesiFokus.addItem(new ItemSesiFokus(null));

        int[] presets = {15, 25, 45, 60};
        for (int menit : presets) {
            StudyMateTheme.ModernButton btnPreset = new StudyMateTheme.ModernButton(
                    menit + "m", StudyMateTheme.ButtonVariant.CHIP
            );
            btnPreset.setFont(StudyMateTheme.FONT_BADGE);
            btnPreset.setSelectedChip(menit == focusPresetMenit);
            btnPreset.addActionListener(e -> pilihPresetFokus(menit));
            presetFocusButtons.put(menit, btnPreset);
            selectorRow.add(btnPreset);
        }
        selectorRow.add(Box.createHorizontalStrut(4));
        selectorRow.add(cmbSesiFokus);

        leftBox.add(titleRow);
        leftBox.add(Box.createVerticalStrut(4));
        leftBox.add(selectorRow);

        // Kanan: Angka Countdown Fokus + Progress Bar + Tombol Mulai/Reset
        JPanel rightBox = new JPanel(new BorderLayout(12, 6));
        rightBox.setOpaque(false);

        JPanel timerAndActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        timerAndActions.setOpaque(false);

        lblFocusTimer = new JLabel(formatMenitDetik(focusSisaDetik));
        lblFocusTimer.setFont(new Font(StudyMateTheme.FONT_TIMER.getFamily(), Font.BOLD, 24));
        lblFocusTimer.setForeground(StudyMateTheme.PRIMARY);

        btnFocusMulai = new StudyMateTheme.ModernButton("Mulai Fokus", StudyMateTheme.ButtonVariant.PRIMARY);
        btnFocusMulai.setFont(StudyMateTheme.FONT_BADGE);
        btnFocusMulai.setMargin(new Insets(6, 14, 6, 14));
        btnFocusMulai.addActionListener(e -> toggleFocusTimer());

        btnFocusReset = new StudyMateTheme.ModernButton("Reset", StudyMateTheme.ButtonVariant.SECONDARY);
        btnFocusReset.setFont(StudyMateTheme.FONT_BADGE);
        btnFocusReset.setMargin(new Insets(6, 11, 6, 11));
        btnFocusReset.addActionListener(e -> resetFocusTimer());

        timerAndActions.add(lblFocusTimer);
        timerAndActions.add(btnFocusMulai);
        timerAndActions.add(btnFocusReset);

        barFocus = new StudyMateTheme.ModernProgressBar(0.0, StudyMateTheme.PRIMARY);
        barFocus.setPreferredSize(new Dimension(240, 8));

        rightBox.add(timerAndActions, BorderLayout.CENTER);
        rightBox.add(barFocus, BorderLayout.SOUTH);

        focusCard.add(leftBox, BorderLayout.CENTER);
        focusCard.add(rightBox, BorderLayout.EAST);
        return focusCard;
    }

    private JPanel buatGridBawah() {
        JPanel bottomGrid = new JPanel(new GridBagLayout());
        bottomGrid.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.weighty = 1.0;

        // Kartu kiri: Daftar progres per mata kuliah
        StudyMateTheme.RoundedPanel cardMatkul = new StudyMateTheme.RoundedPanel();
        cardMatkul.setLayout(new BorderLayout(0, 12));
        cardMatkul.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel headerMatkul = new JPanel(new BorderLayout(8, 4));
        headerMatkul.setOpaque(false);

        JPanel matkulTitleBox = new JPanel();
        matkulTitleBox.setOpaque(false);
        matkulTitleBox.setLayout(new BoxLayout(matkulTitleBox, BoxLayout.Y_AXIS));
        JLabel lblJudulMatkul = new JLabel("Progres per Mata Kuliah");
        lblJudulMatkul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulMatkul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSubMatkul = new JLabel("Klik kartu mata kuliah untuk menyaring timer di sebelah kanan.");
        lblSubMatkul.setFont(StudyMateTheme.FONT_CAPTION);
        lblSubMatkul.setForeground(StudyMateTheme.TEXT_MUTED);
        matkulTitleBox.add(lblJudulMatkul);
        matkulTitleBox.add(Box.createVerticalStrut(3));
        matkulTitleBox.add(lblSubMatkul);

        JPanel matkulControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        matkulControls.setOpaque(false);

        btnResetMatkul = new StudyMateTheme.ModernButton("Reset Filter", StudyMateTheme.ButtonVariant.CHIP);
        btnResetMatkul.setFont(StudyMateTheme.FONT_BADGE);
        btnResetMatkul.setVisible(false);
        btnResetMatkul.addActionListener(e -> {
            matkulTerpilih = null;
            renderUlangTampilan();
        });

        cmbUrutMatkul = new JComboBox<>(UrutMatkul.values());
        StudyMateTheme.styleComboBox(cmbUrutMatkul);
        cmbUrutMatkul.setPreferredSize(new Dimension(168, 32));
        cmbUrutMatkul.addActionListener(e -> {
            if (!sedangRender) renderUlangTampilan();
        });

        matkulControls.add(btnResetMatkul);
        matkulControls.add(cmbUrutMatkul);

        headerMatkul.add(matkulTitleBox, BorderLayout.CENTER);
        headerMatkul.add(matkulControls, BorderLayout.EAST);

        panelDaftarMatkul = new JPanel();
        panelDaftarMatkul.setOpaque(false);
        panelDaftarMatkul.setLayout(new BoxLayout(panelDaftarMatkul, BoxLayout.Y_AXIS));

        cardMatkul.add(headerMatkul, BorderLayout.NORTH);
        cardMatkul.add(panelDaftarMatkul, BorderLayout.CENTER);

        // Kartu kanan: Timer Realtime Sesi (Countdown & Overtime '+')
        StudyMateTheme.RoundedPanel cardTimer = new StudyMateTheme.RoundedPanel();
        cardTimer.setLayout(new BorderLayout(0, 12));
        cardTimer.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel headerTimer = new JPanel(new BorderLayout(8, 4));
        headerTimer.setOpaque(false);

        JPanel timerTitleBox = new JPanel();
        timerTitleBox.setOpaque(false);
        timerTitleBox.setLayout(new BoxLayout(timerTitleBox, BoxLayout.Y_AXIS));
        JLabel lblJudulTimer = new JLabel("Timer Realtime Tenggat & Overtime");
        lblJudulTimer.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulTimer.setForeground(StudyMateTheme.TEXT_PRIMARY);
        lblSubTimer = new JLabel("Hitung mundur aktif per detik; awalan '+' menandakan lewat tenggat.");
        lblSubTimer.setFont(StudyMateTheme.FONT_CAPTION);
        lblSubTimer.setForeground(StudyMateTheme.TEXT_MUTED);
        timerTitleBox.add(lblJudulTimer);
        timerTitleBox.add(Box.createVerticalStrut(3));
        timerTitleBox.add(lblSubTimer);

        JPanel timerControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        timerControls.setOpaque(false);

        cmbUrutTimer = new JComboBox<>(UrutTimer.values());
        StudyMateTheme.styleComboBox(cmbUrutTimer);
        cmbUrutTimer.setPreferredSize(new Dimension(145, 32));
        cmbUrutTimer.addActionListener(e -> {
            if (!sedangRender) renderUlangTampilan();
        });

        chkTampilkanSelesai = new JCheckBox("Tampilkan selesai");
        chkTampilkanSelesai.setSelected(true);
        chkTampilkanSelesai.setOpaque(false);
        chkTampilkanSelesai.setFont(StudyMateTheme.FONT_CAPTION);
        chkTampilkanSelesai.setForeground(StudyMateTheme.TEXT_SECONDARY);
        chkTampilkanSelesai.setFocusPainted(false);
        chkTampilkanSelesai.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chkTampilkanSelesai.addActionListener(e -> {
            if (!sedangRender) renderUlangTampilan();
        });

        timerControls.add(cmbUrutTimer);
        timerControls.add(chkTampilkanSelesai);

        headerTimer.add(timerTitleBox, BorderLayout.CENTER);
        headerTimer.add(timerControls, BorderLayout.EAST);

        panelTimerAktif = new JPanel();
        panelTimerAktif.setOpaque(false);
        panelTimerAktif.setLayout(new BoxLayout(panelTimerAktif, BoxLayout.Y_AXIS));

        cardTimer.add(headerTimer, BorderLayout.NORTH);
        cardTimer.add(panelTimerAktif, BorderLayout.CENTER);

        gbc.gridx = 0;
        gbc.weightx = 0.45;
        gbc.insets = new Insets(0, 0, 0, 16);
        bottomGrid.add(cardMatkul, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.55;
        gbc.insets = new Insets(0, 0, 0, 0);
        bottomGrid.add(cardTimer, gbc);

        return bottomGrid;
    }

    // === MANAJEMEN SIKLUS HIDUP SWING TIMER (MENCEGAH MEMORY LEAK) ===

    // Mengatur apakah halaman Pantau Progres sedang tampil aktif di CardLayout
    public void setHalamanAktif(boolean aktif) {
        Runnable task = () -> {
            this.halamanAktif = aktif;
            if (aktif) {
                evaluasiStatusTimer();
            } else {
                hentikanTimerRealtime();
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    // Memulai timer realtime jika halaman aktif dan terdapat sesi belum selesai
    public void mulaiTimerRealtime() {
        Runnable task = () -> {
            this.halamanAktif = true;
            evaluasiStatusTimer();
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    // Menghentikan Swing Timer secara aman pada EDT
    public void hentikanTimerRealtime() {
        Runnable task = () -> {
            if (timerRealtime.isRunning()) {
                timerRealtime.stop();
            }
            perbaruiBadgeStatusTimer();
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    // Membersihkan timer dan referensi kartu aktif saat jendela ditutup agar tidak terjadi memory leak
    public void bersihkanSumberDaya() {
        Runnable task = () -> {
            halamanAktif = false;
            focusBerjalan = false;
            if (timerRealtime.isRunning()) {
                timerRealtime.stop();
            }
            kartuAktifBerjalan.clear();
            perbaruiBadgeStatusTimer();
            perbaruiUiFocusTimer();
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    // Memeriksa apakah Swing Timer sedang berjalan (berguna untuk verifikasi siklus hidup)
    public boolean isTimerRealtimeBerjalan() {
        return timerRealtime.isRunning();
    }

    @Override
    public void removeNotify() {
        if (timerRealtime.isRunning()) {
            timerRealtime.stop();
        }
        super.removeNotify();
    }

    private void toggleJedaTimerManual() {
        timerDijedaManual = !timerDijedaManual;
        btnJedaTimer.setText(timerDijedaManual ? "Lanjut Timer" : "Jeda Timer");
        evaluasiStatusTimer();
    }

    // Menyalakan atau mematikan Swing Timer berdasarkan kondisi halaman aktif, jeda manual, & item/fokus berjalan
    private void evaluasiStatusTimer() {
        boolean perluJalan = halamanAktif && !timerDijedaManual && (!kartuAktifBerjalan.isEmpty() || focusBerjalan);
        if (perluJalan) {
            if (!timerRealtime.isRunning()) {
                timerRealtime.start();
            }
            onTickRealtime();
        } else {
            if (timerRealtime.isRunning()) {
                timerRealtime.stop();
            }
        }
        perbaruiBadgeStatusTimer();
    }

    // Handler Swing Timer setiap 1 detik di EDT untuk memperbarui semua sesi berjalan & mode fokus
    private void onTickRealtime() {
        if (!halamanAktif || timerDijedaManual || (kartuAktifBerjalan.isEmpty() && !focusBerjalan)) {
            if (timerRealtime.isRunning()) {
                timerRealtime.stop();
            }
            perbaruiBadgeStatusTimer();
            return;
        }

        LocalDateTime sekarang = LocalDateTime.now();
        boolean adaTransisiOvertime = false;

        for (KartuTimerSesi kartu : kartuAktifBerjalan) {
            if (kartu.perbaruiTampilanWaktu(sekarang)) {
                adaTransisiOvertime = true;
            }
        }

        // Tick Mode Fokus Belajar jika aktif
        if (focusBerjalan) {
            if (focusSisaDetik > 0) {
                focusSisaDetik--;
                perbaruiUiFocusTimer();
            }
            if (focusSisaDetik <= 0) {
                focusBerjalan = false;
                perbaruiUiFocusTimer();
                tanganiFocusSelesai();
            }
        }

        perbaruiBadgeStatusTimer();

        // Jika ada sesi yang baru saja melewati tenggat pada detik ini, perbarui KPI & status matkul secara langsung
        if (adaTransisiOvertime) {
            renderUlangTampilan();
        }
    }

    private void perbaruiBadgeStatusTimer() {
        if (timerDijedaManual) {
            badgeTimerStatus.setText("DIJEDA MANUAL");
            badgeTimerStatus.setBadgeColors(StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
        } else if (timerRealtime.isRunning()) {
            badgeTimerStatus.setText("LIVE • " + LocalTime.now().format(FORMAT_JAM));
            badgeTimerStatus.setBadgeColors(StudyMateTheme.SUCCESS_SOFT, StudyMateTheme.SUCCESS_TEXT);
        } else if (kartuAktifBerjalan.isEmpty() && !focusBerjalan) {
            badgeTimerStatus.setText("TIMER BERHENTI");
            badgeTimerStatus.setBadgeColors(StudyMateTheme.BG_SUBTLE, StudyMateTheme.TEXT_MUTED);
        } else {
            badgeTimerStatus.setText("TIMER DIJEDA");
            badgeTimerStatus.setBadgeColors(StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
        }
    }

    // === MODE FOKUS BELAJAR (POMODORO) ===

    private void pilihPresetFokus(int menit) {
        this.focusPresetMenit = menit;
        this.focusBerjalan = false;
        this.focusSisaDetik = menit * 60;
        for (Map.Entry<Integer, StudyMateTheme.ModernButton> entry : presetFocusButtons.entrySet()) {
            entry.getValue().setSelectedChip(entry.getKey() == menit);
        }
        perbaruiUiFocusTimer();
        evaluasiStatusTimer();
    }

    private void toggleFocusTimer() {
        if (focusSisaDetik <= 0) {
            focusSisaDetik = focusPresetMenit * 60;
        }
        focusBerjalan = !focusBerjalan;
        if (focusBerjalan && timerDijedaManual) {
            timerDijedaManual = false;
            btnJedaTimer.setText("Jeda Timer");
        }
        perbaruiUiFocusTimer();
        evaluasiStatusTimer();
    }

    private void resetFocusTimer() {
        focusBerjalan = false;
        focusSisaDetik = focusPresetMenit * 60;
        perbaruiUiFocusTimer();
        evaluasiStatusTimer();
    }

    private void perbaruiUiFocusTimer() {
        int totalDetikPreset = Math.max(1, focusPresetMenit * 60);
        double persen = ((totalDetikPreset - focusSisaDetik) * 100.0) / totalDetikPreset;
        lblFocusTimer.setText(formatMenitDetik(focusSisaDetik));

        if (focusBerjalan) {
            btnFocusMulai.setText("Jeda Fokus");
            badgeFocusStatus.setText("FOKUS BERJALAN");
            badgeFocusStatus.setBadgeColors(StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
            lblFocusTimer.setForeground(StudyMateTheme.PRIMARY);
            barFocus.setProgress(persen, StudyMateTheme.PRIMARY);
        } else if (focusSisaDetik == 0) {
            btnFocusMulai.setText("Mulai Ulang");
            badgeFocusStatus.setText("SESI FOKUS SELESAI");
            badgeFocusStatus.setBadgeColors(StudyMateTheme.SUCCESS_SOFT, StudyMateTheme.SUCCESS_TEXT);
            lblFocusTimer.setForeground(StudyMateTheme.SUCCESS);
            barFocus.setProgress(100.0, StudyMateTheme.SUCCESS);
        } else if (focusSisaDetik < totalDetikPreset) {
            btnFocusMulai.setText("Lanjut Fokus");
            badgeFocusStatus.setText("DIJEDA");
            badgeFocusStatus.setBadgeColors(StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
            lblFocusTimer.setForeground(StudyMateTheme.WARNING_TEXT);
            barFocus.setProgress(persen, StudyMateTheme.WARNING);
        } else {
            btnFocusMulai.setText("Mulai Fokus");
            badgeFocusStatus.setText("SIAP");
            badgeFocusStatus.setBadgeColors(StudyMateTheme.BG_SUBTLE, StudyMateTheme.TEXT_MUTED);
            lblFocusTimer.setForeground(StudyMateTheme.PRIMARY);
            barFocus.setProgress(0.0, StudyMateTheme.PRIMARY);
        }
    }

    private void tanganiFocusSelesai() {
        Toolkit.getDefaultToolkit().beep();
        Object terpilih = cmbSesiFokus.getSelectedItem();
        SesiBelajar sesiFokus = (terpilih instanceof ItemSesiFokus) ? ((ItemSesiFokus) terpilih).sesi : null;

        if (sesiFokus != null && !sesiFokus.isSelesai() && jadwalDAO != null) {
            int pilihan = JOptionPane.showConfirmDialog(
                    this,
                    "Waktu fokus " + focusPresetMenit + " menit telah selesai!\n"
                            + "Apakah Anda ingin menandai sesi \"" + sesiFokus.getTopik() + "\" sebagai SELESAI?",
                    "Sesi Fokus Selesai",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.INFORMATION_MESSAGE
            );
            if (pilihan == JOptionPane.YES_OPTION) {
                ubahStatusSesiCepat(sesiFokus, true, null);
            }
        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "Waktu fokus " + focusPresetMenit + " menit telah selesai! Pertahankan konsistensi belajar Anda.",
                    "Sesi Fokus Selesai",
                    JOptionPane.INFORMATION_MESSAGE
            );
        }
    }

    private void fokuskanSesiTerdekat() {
        if (sesiTerdekatSaatIni == null) {
            return;
        }
        for (int i = 0; i < cmbSesiFokus.getItemCount(); i++) {
            Object obj = cmbSesiFokus.getItemAt(i);
            if (obj instanceof ItemSesiFokus) {
                ItemSesiFokus item = (ItemSesiFokus) obj;
                if (item.sesi != null && item.sesi.getIdSesi() == sesiTerdekatSaatIni.getIdSesi()) {
                    cmbSesiFokus.setSelectedIndex(i);
                    break;
                }
            }
        }
        if (!focusBerjalan) {
            toggleFocusTimer();
        }
        statusBanner.showMessage(
                StudyMateTheme.BannerType.INFO,
                "Mode Fokus diarahkan ke: \"" + sesiTerdekatSaatIni.getTopik() + "\"."
        );
    }

    private void perbaruiDropdownSesiFokus(List<SesiBelajar> semuaSesiBelum) {
        Object terpilihSebelumnya = cmbSesiFokus.getSelectedItem();
        int idSebelumnya = (terpilihSebelumnya instanceof ItemSesiFokus && ((ItemSesiFokus) terpilihSebelumnya).sesi != null)
                ? ((ItemSesiFokus) terpilihSebelumnya).sesi.getIdSesi()
                : -1;

        cmbSesiFokus.removeAllItems();
        cmbSesiFokus.addItem(new ItemSesiFokus(null));
        int indexPilih = 0;
        for (int i = 0; i < semuaSesiBelum.size(); i++) {
            SesiBelajar s = semuaSesiBelum.get(i);
            cmbSesiFokus.addItem(new ItemSesiFokus(s));
            if (s.getIdSesi() == idSebelumnya) {
                indexPilih = i + 1;
            }
        }
        cmbSesiFokus.setSelectedIndex(indexPilih);
    }

    private static String formatMenitDetik(int totalDetik) {
        int aman = Math.max(0, totalDetik);
        int menit = aman / 60;
        int detik = aman % 60;
        return String.format("%02d:%02d", menit, detik);
    }

    // === PEMBARUAN DATA & RENDER UI ===

    // Menampilkan status loading secara aman di EDT
    public void tampilkanSedangMemuat() {
        SwingUtilities.invokeLater(() -> {
            statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Menyinkronkan data progres belajar dari database...");
            revalidate();
            repaint();
        });
    }

    // Menampilkan pesan error database secara aman di EDT
    public void tampilkanError(String pesanError) {
        SwingUtilities.invokeLater(() -> {
            statusBanner.showMessage(StudyMateTheme.BannerType.ERROR, pesanError);
            revalidate();
            repaint();
        });
    }

    // Menerima data sesi terbaru dari database dan memperbarui tampilan secara aman di EDT
    public void tampilkanDataProgres(List<SesiBelajar> daftarSesi) {
        SwingUtilities.invokeLater(() -> {
            this.semuaDataTerbaru = (daftarSesi != null) ? new ArrayList<>(daftarSesi) : new ArrayList<>();
            this.jamSyncTerakhir = LocalTime.now().format(FORMAT_JAM);
            renderUlangTampilan();
        });
    }

    // Membangun ulang seluruh KPI, ring progres, rekap jenis sesi, progres matkul, dan kartu timer realtime
    private void renderUlangTampilan() {
        sedangRender = true;
        try {
            LocalDateTime sekarang = LocalDateTime.now();
            String filterJenis = (String) cmbFilterJenis.getSelectedItem();
            if (filterJenis == null) filterJenis = FILTER_SEMUA;

            String filterStatus = (String) cmbFilterStatus.getSelectedItem();
            if (filterStatus == null) filterStatus = FILTER_SEMUA;

            String keyword = txtCari.getText() == null ? "" : txtCari.getText().trim().toLowerCase();

            // 1. Hitung rekap global untuk setiap JenisSesi (untuk strip rekap interaktif)
            Map<JenisSesi, int[]> rekapJenis = new EnumMap<>(JenisSesi.class);
            for (JenisSesi js : JenisSesi.values()) {
                rekapJenis.put(js, new int[3]); // [0]=total, [1]=selesai, [2]=terlambat
            }
            List<SesiBelajar> semuaBelumGlobal = new ArrayList<>();
            for (SesiBelajar sesi : semuaDataTerbaru) {
                JenisSesi js = sesi.getJenisSesiEnum();
                int[] stat = rekapJenis.get(js);
                stat[0]++;
                if (sesi.isSelesai()) {
                    stat[1]++;
                } else {
                    semuaBelumGlobal.add(sesi);
                    if (sesi.isTerlambat(sekarang)) {
                        stat[2]++;
                    }
                }
            }
            bangunStripRekapJenis(rekapJenis, filterJenis);
            perbaruiDropdownSesiFokus(semuaBelumGlobal);

            // 2. Saring data berdasarkan filter Jenis Sesi, Status, dan Keyword pencarian
            List<SesiBelajar> data = new ArrayList<>();
            for (SesiBelajar sesi : semuaDataTerbaru) {
                if (!FILTER_SEMUA.equalsIgnoreCase(filterJenis)
                        && !sesi.getJenisSesiEnum().getKode().equalsIgnoreCase(filterJenis)) {
                    continue;
                }
                if (!keyword.isEmpty()) {
                    String topikLower = sesi.getTopik().toLowerCase();
                    String matkulLower = sesi.getMataKuliah().toLowerCase();
                    if (!topikLower.contains(keyword) && !matkulLower.contains(keyword)) {
                        continue;
                    }
                }
                if (!FILTER_SEMUA.equalsIgnoreCase(filterStatus)) {
                    WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasi(sesi, sekarang);
                    if ("SELESAI".equals(filterStatus) && !sesi.isSelesai()) continue;
                    if ("TERLAMBAT".equals(filterStatus) && info.getStatusWaktu() != WaktuTenggatUtil.StatusWaktu.TERLAMBAT) continue;
                    if ("SEGERA".equals(filterStatus) && info.getStatusWaktu() != WaktuTenggatUtil.StatusWaktu.SEGERA) continue;
                    if ("BERJALAN".equals(filterStatus) && info.getStatusWaktu() != WaktuTenggatUtil.StatusWaktu.TERJADWAL) continue;
                }
                data.add(sesi);
            }

            // Validasi apakah matkulTerpilih masih ada di data
            if (matkulTerpilih != null) {
                boolean masihAda = false;
                for (SesiBelajar s : data) {
                    if (s.getMataKuliah().equalsIgnoreCase(matkulTerpilih)) {
                        masihAda = true;
                        break;
                    }
                }
                if (!masihAda) {
                    matkulTerpilih = null;
                }
            }
            btnResetMatkul.setVisible(matkulTerpilih != null);

            int totalSesi = data.size();
            int jumlahSelesai = 0;
            int jumlahTerlambat = 0;
            int jumlahSegera = 0;
            int jumlahTerjadwal = 0;
            int totalMenitSelesai = 0;
            int totalMenitSisa = 0;
            double totalBeban = 0.0;
            double bebanSelesai = 0.0;

            Map<String, ProgresMatkul> petaMatkul = new LinkedHashMap<>();
            List<SesiBelajar> sesiBelumAll = new ArrayList<>();
            List<SesiBelajar> sesiBelumTampil = new ArrayList<>();
            List<SesiBelajar> sesiSelesaiTampil = new ArrayList<>();

            for (SesiBelajar sesi : data) {
                DapatDipantau pantauan = sesi;
                double beban = sesi.hitungBebanBelajar();
                totalBeban += beban;

                ProgresMatkul pm = petaMatkul.computeIfAbsent(sesi.getMataKuliah(), ProgresMatkul::new);
                pm.totalSesi++;
                pm.totalDurasi += sesi.getDurasiMenit();
                pm.totalBeban += beban;

                boolean cocokMatkulTerpilih = (matkulTerpilih == null || sesi.getMataKuliah().equalsIgnoreCase(matkulTerpilih));

                if (pantauan.isSelesai()) {
                    jumlahSelesai++;
                    totalMenitSelesai += sesi.getDurasiMenit();
                    bebanSelesai += beban;
                    pm.selesai++;
                    if (cocokMatkulTerpilih) {
                        sesiSelesaiTampil.add(sesi);
                    }
                } else {
                    sesiBelumAll.add(sesi);
                    totalMenitSisa += sesi.getDurasiMenit();
                    pm.sisaDurasi += sesi.getDurasiMenit();
                    pm.daftarTopikBelum.add(sesi.getTopik());

                    WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasi(sesi, sekarang);
                    if (info.getStatusWaktu() == WaktuTenggatUtil.StatusWaktu.TERLAMBAT) {
                        jumlahTerlambat++;
                        pm.terlambat++;
                    } else if (info.getStatusWaktu() == WaktuTenggatUtil.StatusWaktu.SEGERA) {
                        jumlahSegera++;
                        jumlahTerjadwal++;
                    } else {
                        jumlahTerjadwal++;
                    }
                    if (cocokMatkulTerpilih) {
                        sesiBelumTampil.add(sesi);
                    }
                }
            }

            double persenKeseluruhan = (totalSesi == 0) ? 0.0 : (jumlahSelesai * 100.0 / totalSesi);
            Color warnaKeseluruhan = (totalSesi == 0)
                    ? StudyMateTheme.TEXT_MUTED
                    : StudyMateTheme.colorForProgress(persenKeseluruhan);

            // Perbarui KPI Cards
            cardTotalSesi.setMetric(
                    String.valueOf(totalSesi),
                    petaMatkul.size() + " mata kuliah • " + StudyMateTheme.formatDurasiJamMenit(totalMenitSelesai + totalMenitSisa)
            );
            cardSesiSelesai.setMetric(
                    String.valueOf(jumlahSelesai),
                    String.format("%.1f%% tuntas (%s)", persenKeseluruhan, StudyMateTheme.formatDurasiJamMenit(totalMenitSelesai))
            );
            cardBelumSelesai.setMetric(
                    String.valueOf(jumlahTerjadwal),
                    jumlahSegera > 0
                            ? jumlahSegera + " segera tiba (< 2 jam)"
                            : (jumlahTerjadwal == 0 ? "Tidak ada sesi menunggu" : "Countdown realtime aktif")
            );
            cardTerlambat.setMetric(
                    String.valueOf(jumlahTerlambat),
                    jumlahTerlambat == 0 ? "Semua jadwal terkendali" : "Overtime (+) belum selesai"
            );
            cardTerlambat.setAccentColor(jumlahTerlambat == 0 ? StudyMateTheme.SUCCESS : StudyMateTheme.DANGER);

            // Perbarui kartu progres keseluruhan & donut ring
            ringKeseluruhan.setProgress(persenKeseluruhan, warnaKeseluruhan);
            lblPersenKeseluruhan.setText(String.format("%.1f%%", persenKeseluruhan));
            lblPersenKeseluruhan.setForeground(warnaKeseluruhan);
            lblDetailKeseluruhan.setText(
                    jumlahSelesai + " dari " + totalSesi + " sesi selesai  |  "
                    + jumlahTerjadwal + " berjalan  |  " + jumlahTerlambat + " terlambat"
            );
            barKeseluruhan.setProgress(persenKeseluruhan, warnaKeseluruhan);
            badgeSisaDurasi.setText("Sisa Waktu: " + StudyMateTheme.formatDurasiJamMenit(totalMenitSisa));
            badgeBebanProgres.setText(String.format("Beban Selesai: %.2f / %.2f", bebanSelesai, totalBeban));

            // Perbarui Sorotan Deadline Terdekat
            perbaruiSorotanDeadlineTerdekat(sesiBelumAll, sekarang);

            // Bangun ulang daftar progres per mata kuliah
            List<ProgresMatkul> daftarUrutMatkul = renderDaftarMatkul(petaMatkul);

            // Bangun ulang panel Timer Realtime
            renderPanelTimer(sesiBelumTampil, sesiSelesaiTampil, totalSesi, sekarang);

            // Siapkan teks ringkasan clipboard
            bangunTeksRingkasanClipboard(totalSesi, jumlahSelesai, jumlahTerjadwal, jumlahTerlambat,
                    persenKeseluruhan, totalMenitSisa, bebanSelesai, totalBeban, daftarUrutMatkul);

            // Sinkronkan status Swing Timer
            evaluasiStatusTimer();

            if (semuaDataTerbaru.isEmpty()) {
                statusBanner.showMessage(
                        StudyMateTheme.BannerType.WARNING,
                        "Database belum memiliki data sesi belajar (sinkronisasi pukul " + jamSyncTerakhir + ")."
                );
            } else if (totalSesi == 0) {
                statusBanner.showMessage(
                        StudyMateTheme.BannerType.INFO,
                        "Tidak ada sesi yang cocok dengan filter/pencarian saat ini (sinkronisasi pukul " + jamSyncTerakhir + ")."
                );
            } else {
                String infoFilterMatkul = (matkulTerpilih != null) ? " • Filter Matkul: " + matkulTerpilih : "";
                statusBanner.showMessage(
                        StudyMateTheme.BannerType.SUCCESS,
                        "Memantau " + totalSesi + " sesi (" + sesiBelumAll.size() + " aktif, "
                        + jumlahTerlambat + " overtime)" + infoFilterMatkul + " • Sinkronisasi " + jamSyncTerakhir
                );
            }

            revalidate();
            repaint();
        } finally {
            sedangRender = false;
        }
    }

    private void perbaruiSorotanDeadlineTerdekat(List<SesiBelajar> sesiBelumAll, LocalDateTime sekarang) {
        if (sesiBelumAll.isEmpty()) {
            sesiTerdekatSaatIni = null;
            lblDeadlineTerdekatJudul.setText("Tenggat Terdekat: Semua sesi pada filter ini sudah tuntas!");
            lblDeadlineTerdekatJudul.setForeground(StudyMateTheme.SUCCESS_TEXT);
            lblDeadlineTerdekatInfo.setText("Kerja bagus! Tidak ada tunggakan atau timer aktif yang tersisa.");
            btnFokusTerdekat.setEnabled(false);
            return;
        }

        sesiTerdekatSaatIni = Collections.min(sesiBelumAll, Comparator
                .comparing(SesiBelajar::getTenggatWaktu)
                .thenComparingInt(SesiBelajar::getIdSesi));

        WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasi(sesiTerdekatSaatIni, sekarang);
        String prefix = info.isOvertime() ? "PALING MENDESAK (OVERTIME): " : "Tenggat Terdekat: ";
        lblDeadlineTerdekatJudul.setText(prefix + sesiTerdekatSaatIni.getTopik() + " (" + sesiTerdekatSaatIni.getMataKuliah() + ")");
        lblDeadlineTerdekatJudul.setForeground(info.isOvertime() ? StudyMateTheme.DANGER_TEXT : StudyMateTheme.TEXT_PRIMARY);
        lblDeadlineTerdekatInfo.setText(
                "Tenggat " + sesiTerdekatSaatIni.getTenggatWaktu().format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS)
                + "  •  Timer: " + info.getTeksTimer()
                + "  •  Durasi: " + sesiTerdekatSaatIni.getDurasiMenit() + " menit"
        );
        btnFokusTerdekat.setEnabled(true);
    }

    private List<ProgresMatkul> renderDaftarMatkul(Map<String, ProgresMatkul> petaMatkul) {
        panelDaftarMatkul.removeAll();
        List<ProgresMatkul> daftarUrut = new ArrayList<>(petaMatkul.values());
        if (daftarUrut.isEmpty()) {
            panelDaftarMatkul.add(buatEmptyState(
                    "Belum ada sesi belajar untuk filter ini.",
                    "Tambahkan sesi melalui Form Sesi Belajar atau ubah filter pencarian."
            ));
        } else {
            UrutMatkul urut = (UrutMatkul) cmbUrutMatkul.getSelectedItem();
            if (urut == null) urut = UrutMatkul.PERSEN_TERTINGGI;

            Comparator<ProgresMatkul> cmp;
            switch (urut) {
                case PERSEN_TERENDAH:
                    cmp = Comparator.comparingDouble(ProgresMatkul::getPersenSelesai)
                            .thenComparing(Comparator.comparingInt((ProgresMatkul p) -> p.terlambat).reversed());
                    break;
                case OVERTIME_TERBANYAK:
                    cmp = Comparator.comparingInt((ProgresMatkul p) -> p.terlambat).reversed()
                            .thenComparingDouble(ProgresMatkul::getPersenSelesai);
                    break;
                case JUMLAH_SESI:
                    cmp = Comparator.comparingInt((ProgresMatkul p) -> p.totalSesi).reversed()
                            .thenComparing(Comparator.comparingDouble(ProgresMatkul::getPersenSelesai).reversed());
                    break;
                case NAMA_AZ:
                    cmp = Comparator.comparing(p -> p.namaMatkul.toLowerCase());
                    break;
                case PERSEN_TERTINGGI:
                default:
                    cmp = Comparator.comparingDouble(ProgresMatkul::getPersenSelesai).reversed()
                            .thenComparing(Comparator.comparingInt((ProgresMatkul p) -> p.totalSesi).reversed());
                    break;
            }
            daftarUrut.sort(cmp.thenComparing(p -> p.namaMatkul.toLowerCase()));

            for (int i = 0; i < daftarUrut.size(); i++) {
                panelDaftarMatkul.add(buatItemProgresMatkul(daftarUrut.get(i)));
                if (i < daftarUrut.size() - 1) {
                    panelDaftarMatkul.add(Box.createVerticalStrut(10));
                }
            }
        }
        panelDaftarMatkul.revalidate();
        panelDaftarMatkul.repaint();
        return daftarUrut;
    }

    private void renderPanelTimer(List<SesiBelajar> sesiBelum, List<SesiBelajar> sesiSelesaiList,
                                  int totalSesi, LocalDateTime sekarang) {
        panelTimerAktif.removeAll();
        kartuAktifBerjalan.clear();

        if (totalSesi == 0) {
            lblSubTimer.setText("Belum ada sesi untuk dipantau.");
            panelTimerAktif.add(buatEmptyState(
                    "Belum ada jadwal aktif.",
                    "Tambahkan sesi belajar dengan tanggal & waktu tenggat untuk melihat timer realtime."
            ));
        } else {
            UrutTimer urut = (UrutTimer) cmbUrutTimer.getSelectedItem();
            if (urut == null) urut = UrutTimer.PALING_MENDESAK;

            Comparator<SesiBelajar> cmpBelum;
            switch (urut) {
                case DURASI_TERBESAR:
                    cmpBelum = Comparator.comparingInt(SesiBelajar::getDurasiMenit).reversed()
                            .thenComparing(SesiBelajar::getTenggatWaktu);
                    break;
                case TOPIK_AZ:
                    cmpBelum = Comparator.comparing((SesiBelajar s) -> s.getTopik().toLowerCase())
                            .thenComparing(SesiBelajar::getTenggatWaktu);
                    break;
                case PALING_MENDESAK:
                default:
                    cmpBelum = Comparator.comparing((SesiBelajar s) -> s.isTerlambat(sekarang)).reversed()
                            .thenComparing(SesiBelajar::getTenggatWaktu)
                            .thenComparingInt(SesiBelajar::getIdSesi);
                    break;
            }
            sesiBelum.sort(cmpBelum);

            String infoMatkul = (matkulTerpilih != null) ? " [" + matkulTerpilih + "]" : "";
            lblSubTimer.setText(
                    sesiBelum.size() + " sesi berjalan" + infoMatkul + "  •  "
                    + sesiSelesaiList.size() + " sesi selesai (timer dihentikan)"
            );

            if (sesiBelum.isEmpty()) {
                panelTimerAktif.add(buatEmptyState(
                        "Tidak ada sesi berjalan yang cocok!",
                        "Semua sesi pada filter ini sudah selesai atau tidak ada yang masih berjalan."
                ));
            } else {
                for (int i = 0; i < sesiBelum.size(); i++) {
                    KartuTimerSesi kartu = new KartuTimerSesi(sesiBelum.get(i), sekarang);
                    kartuAktifBerjalan.add(kartu);
                    panelTimerAktif.add(kartu);
                    if (i < sesiBelum.size() - 1) {
                        panelTimerAktif.add(Box.createVerticalStrut(10));
                    }
                }
            }

            if (chkTampilkanSelesai.isSelected() && !sesiSelesaiList.isEmpty()) {
                panelTimerAktif.add(Box.createVerticalStrut(14));
                JLabel lblDividerSelesai = new JLabel("Sesi Selesai — Timer Dihentikan (" + sesiSelesaiList.size() + ")");
                lblDividerSelesai.setFont(StudyMateTheme.FONT_LABEL);
                lblDividerSelesai.setForeground(StudyMateTheme.SUCCESS_TEXT);
                lblDividerSelesai.setAlignmentX(LEFT_ALIGNMENT);
                lblDividerSelesai.setBorder(BorderFactory.createEmptyBorder(2, 2, 6, 2));
                panelTimerAktif.add(lblDividerSelesai);

                sesiSelesaiList.sort(Comparator
                        .comparing(SesiBelajar::getTenggatWaktu).reversed()
                        .thenComparingInt(SesiBelajar::getIdSesi));

                for (int i = 0; i < sesiSelesaiList.size(); i++) {
                    KartuTimerSesi kartuSelesai = new KartuTimerSesi(sesiSelesaiList.get(i), sekarang);
                    panelTimerAktif.add(kartuSelesai);
                    if (i < sesiSelesaiList.size() - 1) {
                        panelTimerAktif.add(Box.createVerticalStrut(8));
                    }
                }
            }
        }
        panelTimerAktif.revalidate();
        panelTimerAktif.repaint();
    }

    // Membangun strip tombol rekap interaktif untuk seluruh JenisSesi
    private void bangunStripRekapJenis(Map<JenisSesi, int[]> rekapJenis, String filterAktif) {
        panelRekapJenis.removeAll();

        StudyMateTheme.ModernButton chipSemua = new StudyMateTheme.ModernButton(
                "Semua (" + semuaDataTerbaru.size() + ")", StudyMateTheme.ButtonVariant.CHIP
        );
        chipSemua.setSelectedChip(FILTER_SEMUA.equalsIgnoreCase(filterAktif));
        chipSemua.addActionListener(e -> cmbFilterJenis.setSelectedItem(FILTER_SEMUA));
        panelRekapJenis.add(chipSemua);

        for (JenisSesi js : JenisSesi.values()) {
            int[] stat = rekapJenis.get(js);
            int total = stat[0];
            int selesai = stat[1];
            int telat = stat[2];
            String teks = js.getLabelTampil() + ": " + selesai + "/" + total
                    + (telat > 0 ? " (" + telat + " telat)" : "");

            StudyMateTheme.ModernButton chip = new StudyMateTheme.ModernButton(teks, StudyMateTheme.ButtonVariant.CHIP);
            chip.setIcon(new StudyMateTheme.DotIcon(StudyMateTheme.colorForJenisSesi(js.getKode()), 8));
            chip.setIconTextGap(6);
            boolean aktif = js.getKode().equalsIgnoreCase(filterAktif);
            chip.setSelectedChip(aktif);
            chip.addActionListener(e -> {
                if (js.getKode().equalsIgnoreCase((String) cmbFilterJenis.getSelectedItem())) {
                    cmbFilterJenis.setSelectedItem(FILTER_SEMUA);
                } else {
                    cmbFilterJenis.setSelectedItem(js.getKode());
                }
            });
            panelRekapJenis.add(chip);
        }
        panelRekapJenis.revalidate();
        panelRekapJenis.repaint();
    }

    // Membangun satu kartu baris progres mata kuliah yang bisa diklik untuk menyaring timer
    private JPanel buatItemProgresMatkul(ProgresMatkul pm) {
        boolean terpilih = pm.namaMatkul.equalsIgnoreCase(matkulTerpilih);
        Color bgAwal = terpilih ? StudyMateTheme.PRIMARY_SOFT : StudyMateTheme.BG_SUBTLE;
        Color borderAwal = terpilih ? StudyMateTheme.PRIMARY : StudyMateTheme.BORDER_SOFT;

        StudyMateTheme.RoundedPanel rowCard = new StudyMateTheme.RoundedPanel(10, bgAwal, borderAwal);
        rowCard.setLayout(new BoxLayout(rowCard, BoxLayout.Y_AXIS));
        rowCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        rowCard.setAlignmentX(LEFT_ALIGNMENT);
        rowCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 102));
        rowCard.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        rowCard.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!terpilih) {
                    rowCard.setBorderColor(StudyMateTheme.BORDER_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!terpilih) {
                    rowCard.setBorderColor(StudyMateTheme.BORDER_SOFT);
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (pm.namaMatkul.equalsIgnoreCase(matkulTerpilih)) {
                    matkulTerpilih = null;
                } else {
                    matkulTerpilih = pm.namaMatkul;
                }
                renderUlangTampilan();
            }
        });

        double persen = pm.getPersenSelesai();
        Color barColor = StudyMateTheme.colorForProgress(persen);

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblNama = new JLabel(pm.namaMatkul + (terpilih ? "  (Terpilih)" : ""));
        lblNama.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblNama.setForeground(terpilih ? StudyMateTheme.PRIMARY : StudyMateTheme.TEXT_PRIMARY);

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        badges.setOpaque(false);
        if (pm.terlambat > 0) {
            badges.add(new StudyMateTheme.PillBadge(
                    pm.terlambat + " OVERTIME",
                    StudyMateTheme.DANGER_SOFT,
                    StudyMateTheme.DANGER_TEXT
            ));
        }
        badges.add(new StudyMateTheme.PillBadge(
                pm.selesai + " / " + pm.totalSesi + " sesi",
                StudyMateTheme.PRIMARY_SOFT,
                StudyMateTheme.PRIMARY
        ));
        JLabel lblPersen = new JLabel(String.format("%.0f%%", persen));
        lblPersen.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblPersen.setForeground(barColor);
        badges.add(lblPersen);

        topRow.add(lblNama, BorderLayout.CENTER);
        topRow.add(badges, BorderLayout.EAST);

        StudyMateTheme.ModernProgressBar bar = new StudyMateTheme.ModernProgressBar(persen, barColor);
        bar.setPreferredSize(new Dimension(180, 10));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        bar.setAlignmentX(LEFT_ALIGNMENT);

        String infoBawah = "Durasi: " + StudyMateTheme.formatDurasiJamMenit(pm.totalDurasi)
                + " (Sisa " + StudyMateTheme.formatDurasiJamMenit(pm.sisaDurasi) + ")"
                + "  |  Beban: " + String.format("%.2f", pm.totalBeban);
        if (!pm.daftarTopikBelum.isEmpty()) {
            String topikBerikutnya = pm.daftarTopikBelum.get(0);
            if (topikBerikutnya.length() > 30) {
                topikBerikutnya = topikBerikutnya.substring(0, 27) + "...";
            }
            infoBawah += "  |  Berikutnya: " + topikBerikutnya;
        } else {
            infoBawah += "  |  Semua topik tuntas";
        }
        JLabel lblBawah = new JLabel(infoBawah);
        lblBawah.setFont(StudyMateTheme.FONT_CAPTION);
        lblBawah.setForeground(StudyMateTheme.TEXT_MUTED);
        lblBawah.setAlignmentX(LEFT_ALIGNMENT);

        rowCard.add(topRow);
        rowCard.add(Box.createVerticalStrut(8));
        rowCard.add(bar);
        rowCard.add(Box.createVerticalStrut(8));
        rowCard.add(lblBawah);
        return rowCard;
    }

    // Mengubah status sesi (SELESAI <-> BELUM) secara cepat melalui SimpanSesiRunnable
    private void ubahStatusSesiCepat(SesiBelajar sesi, boolean jadiSelesai, StudyMateTheme.ModernButton tombol) {
        if (jadwalDAO == null || sesi == null) {
            return;
        }
        if (tombol != null) {
            tombol.setEnabled(false);
            tombol.setText("Menyimpan...");
        }
        if (jadiSelesai) {
            sesi.tandaiSelesai();
        } else {
            sesi.tandaiBelumSelesai();
        }

        SimpanSesiRunnable task = new SimpanSesiRunnable(
                jadwalDAO,
                SimpanSesiRunnable.ModeAksi.UBAH_STATUS,
                sesi.getIdSesi(),
                sesi.getStatus(),
                pesan -> SwingUtilities.invokeLater(() -> {
                    renderUlangTampilan();
                    statusBanner.showMessage(
                            StudyMateTheme.BannerType.SUCCESS,
                            jadiSelesai
                                    ? "Sesi \"" + sesi.getTopik() + "\" ditandai SELESAI dan timernya telah dihentikan."
                                    : "Sesi \"" + sesi.getTopik() + "\" dibuka kembali dan timer realtime dilanjutkan."
                    );
                    if (onStatusBerubah != null) {
                        onStatusBerubah.run();
                    }
                }),
                pesanError -> SwingUtilities.invokeLater(() -> {
                    if (jadiSelesai) {
                        sesi.tandaiBelumSelesai();
                    } else {
                        sesi.tandaiSelesai();
                    }
                    if (tombol != null) {
                        tombol.setEnabled(true);
                        tombol.setText(jadiSelesai ? "Tandai Selesai" : "Buka Lagi");
                    }
                    tampilkanError(pesanError);
                })
        );
        new Thread(task).start();
    }

    private void tampilkanDetailSesi(SesiBelajar sesi) {
        if (sesi == null) return;
        WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasi(sesi, LocalDateTime.now());
        String catatan = (sesi.getCatatanKhusus() == null || sesi.getCatatanKhusus().isEmpty())
                ? "-"
                : sesi.getCatatanKhusus();

        String pesan = "Mata Kuliah   : " + sesi.getMataKuliah() + "\n"
                + "Topik         : " + sesi.getTopik() + "\n"
                + "Jenis Sesi    : " + sesi.getJenisSesiEnum().getLabelTampil() + "\n"
                + "Tenggat       : " + sesi.getTenggatWaktu().format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS) + "\n"
                + "Durasi        : " + StudyMateTheme.formatDurasiJamMenit(sesi.getDurasiMenit()) + "\n"
                + "Beban Belajar : " + String.format("%.2f", sesi.hitungBebanBelajar()) + "\n"
                + "Status        : " + sesi.getRingkasanStatus() + " (" + info.getTeksTimer() + ")\n"
                + "Detail Khusus : " + sesi.getLabelDetailKhusus() + "\n"
                + "Catatan       : " + catatan;

        JOptionPane.showMessageDialog(
                this,
                pesan,
                "Detail Sesi Belajar",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void bangunTeksRingkasanClipboard(int totalSesi, int selesai, int berjalan, int terlambat,
                                              double persen, int sisaMenit, double bebanSelesai, double totalBeban,
                                              List<ProgresMatkul> daftarMatkul) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== RINGKASAN PANTAU PROGRES STUDYMATE ===\n");
        sb.append("Sinkronisasi : ").append(jamSyncTerakhir).append("\n");
        sb.append(String.format("Progres      : %.1f%% (%d / %d sesi selesai)\n", persen, selesai, totalSesi));
        sb.append("Berjalan     : ").append(berjalan).append(" sesi | Terlambat: ").append(terlambat).append(" sesi\n");
        sb.append("Sisa Waktu   : ").append(StudyMateTheme.formatDurasiJamMenit(sisaMenit)).append("\n");
        sb.append(String.format("Beban Belajar: %.2f / %.2f\n\n", bebanSelesai, totalBeban));

        if (!daftarMatkul.isEmpty()) {
            sb.append("--- Progres per Mata Kuliah ---\n");
            for (ProgresMatkul pm : daftarMatkul) {
                sb.append(String.format("- %s: %.0f%% (%d/%d sesi", pm.namaMatkul, pm.getPersenSelesai(), pm.selesai, pm.totalSesi));
                if (pm.terlambat > 0) {
                    sb.append(", ").append(pm.terlambat).append(" overtime");
                }
                sb.append(")\n");
            }
        }
        this.ringkasanClipboardTerakhir = sb.toString();
    }

    private void salinRingkasanKeClipboard() {
        if (ringkasanClipboardTerakhir == null || ringkasanClipboardTerakhir.isEmpty()) {
            statusBanner.showMessage(StudyMateTheme.BannerType.WARNING, "Belum ada data progres untuk disalin.");
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                new StringSelection(ringkasanClipboardTerakhir), null
        );
        statusBanner.showMessage(StudyMateTheme.BannerType.SUCCESS, "Ringkasan progres berhasil disalin ke clipboard.");
    }

    // Komponen visual Donut / Circular Progress Ring kustom dengan anti-aliasing
    private static class CircularProgressRing extends JComponent {
        private double persen;
        private Color arcColor;

        CircularProgressRing(double persen, Color arcColor) {
            this.persen = persen;
            this.arcColor = arcColor;
            setOpaque(false);
        }

        void setProgress(double persen, Color arcColor) {
            this.persen = Math.max(0.0, Math.min(100.0, persen));
            this.arcColor = arcColor != null ? arcColor : StudyMateTheme.PRIMARY;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int size = Math.min(getWidth(), getHeight());
            int strokeWidth = 10;
            int pad = strokeWidth / 2 + 4;
            int diameter = Math.max(20, size - pad * 2);
            int x = (getWidth() - diameter) / 2;
            int y = (getHeight() - diameter) / 2;

            // Track lingkaran latar
            g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(StudyMateTheme.BORDER_SOFT);
            g2.drawOval(x, y, diameter, diameter);

            // Arc progres
            if (persen > 0) {
                g2.setColor(arcColor);
                int angle = (int) Math.round(-(persen / 100.0) * 360.0);
                g2.drawArc(x, y, diameter, diameter, 90, angle);
            }

            // Teks persentase di tengah
            String teksPersen = String.format("%.0f%%", persen);
            g2.setFont(StudyMateTheme.FONT_SECTION_TITLE);
            g2.setColor(StudyMateTheme.TEXT_PRIMARY);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (getWidth() - fm.stringWidth(teksPersen)) / 2;
            int ty = (getHeight() / 2) + (fm.getAscent() / 2) - 4;
            g2.drawString(teksPersen, tx, ty);

            g2.setFont(StudyMateTheme.FONT_BADGE);
            g2.setColor(StudyMateTheme.TEXT_MUTED);
            String sub = "TUNTAS";
            FontMetrics fmSub = g2.getFontMetrics();
            g2.drawString(sub, (getWidth() - fmSub.stringWidth(sub)) / 2, ty + 14);

            g2.dispose();
        }
    }

    // Kartu sesi individual yang menampilkan timer countdown / overtime '+' secara realtime + tombol aksi cepat
    private class KartuTimerSesi extends StudyMateTheme.RoundedPanel {
        private final SesiBelajar sesi;
        private final JPanel accentBar;
        private final StudyMateTheme.PillBadge badgeStatusWaktu;
        private final JLabel lblTimer;
        private final JLabel lblKetTimer;
        private final JLabel lblMeta;
        private boolean terakhirOvertime;

        KartuTimerSesi(SesiBelajar sesi, LocalDateTime waktuAwal) {
            super(12, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
            this.sesi = sesi;
            this.terakhirOvertime = sesi.isTerlambat(waktuAwal);

            setLayout(new BorderLayout(12, 0));
            setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 14));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));

            // Garis aksen warna vertikal di sisi kiri kartu
            accentBar = new JPanel();
            accentBar.setPreferredSize(new Dimension(4, 90));
            accentBar.setOpaque(true);
            accentBar.setBackground(StudyMateTheme.PRIMARY);
            add(accentBar, BorderLayout.WEST);

            JPanel mainBody = new JPanel(new BorderLayout(0, 7));
            mainBody.setOpaque(false);

            // Baris atas: Topik + badge Jenis Sesi + badge Status Waktu
            JPanel topRow = new JPanel(new BorderLayout(8, 0));
            topRow.setOpaque(false);

            JLabel lblTopik = new JLabel(sesi.getTopik());
            lblTopik.setFont(StudyMateTheme.FONT_BODY_BOLD);
            lblTopik.setForeground(StudyMateTheme.TEXT_PRIMARY);

            JPanel badgeKanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            badgeKanan.setOpaque(false);

            JenisSesi js = sesi.getJenisSesiEnum();
            StudyMateTheme.PillBadge badgeJenis = new StudyMateTheme.PillBadge(
                    js.getLabelTampil().toUpperCase(),
                    StudyMateTheme.softColorForJenisSesi(js.getKode()),
                    StudyMateTheme.textColorForJenisSesi(js.getKode())
            );
            badgeStatusWaktu = new StudyMateTheme.PillBadge(
                    "BERJALAN", StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT
            );
            badgeKanan.add(badgeJenis);
            badgeKanan.add(badgeStatusWaktu);

            topRow.add(lblTopik, BorderLayout.CENTER);
            topRow.add(badgeKanan, BorderLayout.EAST);

            // Baris tengah: Mata Kuliah, Tenggat Tanggal+Jam, Durasi, Beban
            lblMeta = new JLabel(
                    sesi.getMataKuliah() + "  •  Tenggat: "
                    + sesi.getTenggatWaktu().format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS)
                    + "  •  " + sesi.getDurasiMenit() + " mnt"
                    + "  •  Beban " + String.format("%.2f", sesi.hitungBebanBelajar())
            );
            lblMeta.setFont(StudyMateTheme.FONT_CAPTION);
            lblMeta.setForeground(StudyMateTheme.TEXT_SECONDARY);

            // Baris bawah: Timer Realtime (kiri) + Tombol Detail & Tandai Selesai / Buka Lagi (kanan)
            JPanel bottomRow = new JPanel(new BorderLayout(10, 0));
            bottomRow.setOpaque(false);

            JPanel timerBlock = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            timerBlock.setOpaque(false);

            lblTimer = new JLabel("--:--:--");
            lblTimer.setFont(StudyMateTheme.FONT_TIMER);
            lblTimer.setForeground(StudyMateTheme.PRIMARY);

            lblKetTimer = new JLabel("");
            lblKetTimer.setFont(StudyMateTheme.FONT_CAPTION);
            lblKetTimer.setForeground(StudyMateTheme.TEXT_MUTED);

            timerBlock.add(lblTimer);
            timerBlock.add(lblKetTimer);

            JPanel actionBlock = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            actionBlock.setOpaque(false);

            StudyMateTheme.ModernButton btnDetail = new StudyMateTheme.ModernButton(
                    "Detail", StudyMateTheme.ButtonVariant.SECONDARY
            );
            btnDetail.setFont(StudyMateTheme.FONT_BADGE);
            btnDetail.setMargin(new Insets(5, 10, 5, 10));
            btnDetail.addActionListener(e -> tampilkanDetailSesi(sesi));
            actionBlock.add(btnDetail);

            if (jadwalDAO != null) {
                if (!sesi.isSelesai()) {
                    StudyMateTheme.ModernButton btnSelesai = new StudyMateTheme.ModernButton(
                            "Tandai Selesai", StudyMateTheme.ButtonVariant.SUCCESS
                    );
                    btnSelesai.setFont(StudyMateTheme.FONT_BADGE);
                    btnSelesai.setMargin(new Insets(5, 11, 5, 11));
                    btnSelesai.addActionListener(e -> ubahStatusSesiCepat(sesi, true, btnSelesai));
                    actionBlock.add(btnSelesai);
                } else {
                    StudyMateTheme.ModernButton btnBukaLagi = new StudyMateTheme.ModernButton(
                            "Buka Lagi", StudyMateTheme.ButtonVariant.CHIP
                    );
                    btnBukaLagi.setFont(StudyMateTheme.FONT_BADGE);
                    btnBukaLagi.setMargin(new Insets(5, 10, 5, 10));
                    btnBukaLagi.addActionListener(e -> ubahStatusSesiCepat(sesi, false, btnBukaLagi));
                    actionBlock.add(btnBukaLagi);
                }
            }

            bottomRow.add(timerBlock, BorderLayout.CENTER);
            bottomRow.add(actionBlock, BorderLayout.EAST);

            mainBody.add(topRow, BorderLayout.NORTH);
            mainBody.add(lblMeta, BorderLayout.CENTER);
            mainBody.add(bottomRow, BorderLayout.SOUTH);

            add(mainBody, BorderLayout.CENTER);

            // Terapkan tampilan waktu awal secara langsung
            terapkanInfoWaktu(WaktuTenggatUtil.evaluasi(sesi, waktuAwal));
        }

        // Memperbarui label timer setiap detik; mengembalikan true jika baru melewati tenggat
        boolean perbaruiTampilanWaktu(LocalDateTime sekarang) {
            if (sesi.isSelesai()) {
                return false; // Item selesai dibekukan dan tidak di-update
            }
            WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasi(sesi, sekarang);
            terapkanInfoWaktu(info);
            boolean sekarangOvertime = info.isOvertime();
            boolean transisi = (sekarangOvertime != terakhirOvertime);
            terakhirOvertime = sekarangOvertime;
            return transisi;
        }

        private void terapkanInfoWaktu(WaktuTenggatUtil.InfoWaktu info) {
            switch (info.getStatusWaktu()) {
                case SELESAI:
                    setBackground(StudyMateTheme.SUCCESS_SOFT);
                    setBorderColor(new Color(167, 243, 208));
                    accentBar.setBackground(StudyMateTheme.SUCCESS);
                    badgeStatusWaktu.setText("SELESAI");
                    badgeStatusWaktu.setBadgeColors(StudyMateTheme.SUCCESS, Color.WHITE);
                    lblTimer.setFont(StudyMateTheme.FONT_TIMER_SMALL);
                    lblTimer.setText("SELESAI");
                    lblTimer.setForeground(StudyMateTheme.SUCCESS_TEXT);
                    lblKetTimer.setText("Timer dihentikan (tuntas)");
                    lblKetTimer.setForeground(StudyMateTheme.SUCCESS_TEXT);
                    lblMeta.setForeground(StudyMateTheme.TEXT_SECONDARY);
                    break;

                case TERLAMBAT:
                    setBackground(StudyMateTheme.DANGER_SOFT);
                    setBorderColor(new Color(252, 165, 165));
                    accentBar.setBackground(StudyMateTheme.DANGER);
                    badgeStatusWaktu.setText("TERLAMBAT");
                    badgeStatusWaktu.setBadgeColors(StudyMateTheme.DANGER, Color.WHITE);
                    lblTimer.setFont(StudyMateTheme.FONT_TIMER);
                    lblTimer.setText(info.getTeksTimer());
                    lblTimer.setForeground(StudyMateTheme.DANGER);
                    lblKetTimer.setText("Overtime (melewati tenggat)");
                    lblKetTimer.setForeground(StudyMateTheme.DANGER_TEXT);
                    lblMeta.setForeground(StudyMateTheme.DANGER_TEXT);
                    break;

                case SEGERA:
                    setBackground(StudyMateTheme.WARNING_SOFT);
                    setBorderColor(new Color(252, 211, 77));
                    accentBar.setBackground(StudyMateTheme.WARNING);
                    badgeStatusWaktu.setText("SEGERA");
                    badgeStatusWaktu.setBadgeColors(StudyMateTheme.WARNING, Color.WHITE);
                    lblTimer.setFont(StudyMateTheme.FONT_TIMER);
                    lblTimer.setText(info.getTeksTimer());
                    lblTimer.setForeground(StudyMateTheme.WARNING_TEXT);
                    lblKetTimer.setText("Sisa waktu (< 2 jam)");
                    lblKetTimer.setForeground(StudyMateTheme.WARNING_TEXT);
                    lblMeta.setForeground(StudyMateTheme.TEXT_SECONDARY);
                    break;

                case TERJADWAL:
                default:
                    setBackground(StudyMateTheme.BG_SUBTLE);
                    setBorderColor(StudyMateTheme.BORDER_SOFT);
                    accentBar.setBackground(StudyMateTheme.PRIMARY);
                    badgeStatusWaktu.setText("BERJALAN");
                    badgeStatusWaktu.setBadgeColors(StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT);
                    lblTimer.setFont(StudyMateTheme.FONT_TIMER);
                    lblTimer.setText(info.getTeksTimer());
                    lblTimer.setForeground(StudyMateTheme.PRIMARY);
                    lblKetTimer.setText("Sisa waktu hingga tenggat");
                    lblKetTimer.setForeground(StudyMateTheme.TEXT_MUTED);
                    lblMeta.setForeground(StudyMateTheme.TEXT_SECONDARY);
                    break;
            }
            repaint();
        }
    }

    private JPanel buatEmptyState(String judul, String keterangan) {
        StudyMateTheme.RoundedPanel empty = new StudyMateTheme.RoundedPanel(
                10, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT
        );
        empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));
        empty.setBorder(BorderFactory.createEmptyBorder(22, 18, 22, 18));
        empty.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        lblJudul.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblKet = new JLabel("<html><body style='width:280px; color:#64748B;'>"
                + StudyMateTheme.escapeHtml(keterangan) + "</body></html>");
        lblKet.setFont(StudyMateTheme.FONT_CAPTION);
        lblKet.setAlignmentX(LEFT_ALIGNMENT);

        empty.add(lblJudul);
        empty.add(Box.createVerticalStrut(4));
        empty.add(lblKet);
        return empty;
    }
}
