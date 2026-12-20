import java.awt.*;
import java.awt.event.*; // Tambah: untuk klik & hover pada kartu mata kuliah
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List; // Wajib ditulis spesifik agar tidak bentrok dengan java.awt.List
import javax.swing.*;
import javax.swing.event.DocumentEvent; // Tambah: listener ketik langsung di kotak cari
import javax.swing.event.DocumentListener;


// Panel halaman Pantau Progres dengan timer realtime (countdown & overtime '+'), filter, dan rekap per jenis sesi
// Ubah: rapikan layout toolbar atas, tambah cari topik/matkul, filter status, tombol segarkan,
// info sisa waktu & tenggat terdekat, filter klik matkul, garis warna status kartu, serta tombol detail & buka lagi
public class PanelPantauProgres extends JPanel {

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JadwalDAO jadwalDAO; // Opsional untuk aksi cepat "Tandai Selesai"
    private final Runnable onStatusBerubah; // Callback sinkronisasi ke MainFrame

    private StudyMateTheme.StatusBanner statusBanner;
    private StudyMateTheme.ModernTextField txtCari; // Tambah: cari topik atau mata kuliah
    private JComboBox<String> cmbFilterJenis;
    private JComboBox<String> cmbFilterStatus; // Tambah: filter status (Semua, Berjalan, Segera, Terlambat, Selesai)
    private StudyMateTheme.ModernButton btnSegarkan; // Tambah: tombol segarkan data manual
    private StudyMateTheme.PillBadge badgeTimerStatus;

    private StudyMateTheme.MetricCard cardTotalSesi;
    private StudyMateTheme.MetricCard cardSesiSelesai;
    private StudyMateTheme.MetricCard cardBelumSelesai;
    private StudyMateTheme.MetricCard cardTerlambat;

    private JLabel lblPersenKeseluruhan;
    private JLabel lblDetailKeseluruhan;
    private StudyMateTheme.ModernProgressBar barKeseluruhan;
    private StudyMateTheme.PillBadge badgeBebanProgres;
    private StudyMateTheme.PillBadge badgeSisaWaktu; // Tambah: total sisa durasi belajar yang belum selesai
    private JLabel lblTenggatTerdekat; // Tambah: info satu sesi yang tenggatnya paling dekat/mendesak
    private SesiBelajar sesiTerdekat; // Tambah: acuan sesi terdekat agar timernya ikut update tiap detik
    private JPanel panelRekapJenis;

    private JPanel panelDaftarMatkul;
    private StudyMateTheme.ModernButton btnResetMatkul; // Tambah: tombol batal filter matkul terpilih
    private JPanel panelTimerAktif;
    private JCheckBox chkTampilkanSelesai;
    private JLabel lblSubTimer;

    // Data cache lokal & pengelolaan timer realtime berbasis Swing Timer (aman di EDT)
    private List<SesiBelajar> semuaDataTerbaru = new ArrayList<>();
    private String jamSyncTerakhir = "-";
    private String matkulTerpilih = null; // Tambah: nama matkul yang sedang diklik untuk filter timer
    private boolean sedangRender = false; // Tambah: penanda agar listener combo tidak memicu render berulang
    private final List<KartuTimerSesi> kartuAktifBerjalan = new ArrayList<>();
    private final javax.swing.Timer timerRealtime;
    private boolean halamanAktif = false;

    // Kelas internal untuk agregasi progres per mata kuliah
    private static class ProgresMatkul {
        final String namaMatkul;
        int totalSesi;
        int selesai;
        int terlambat;
        int totalDurasi;
        int sisaDurasi; // Tambah: hitung sisa menit yang belum selesai per matkul
        double totalBeban;
        final List<String> daftarTopikBelum = new ArrayList<>();

        ProgresMatkul(String namaMatkul) {
            this.namaMatkul = namaMatkul;
        }

        double getPersenSelesai() {
            return totalSesi == 0 ? 0.0 : (selesai * 100.0 / totalSesi);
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

        // 1. Baris atas: Ubah susunan jadi banner status di atas + bar kontrol filter & cari di bawahnya supaya lebih lega
        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.setAlignmentX(LEFT_ALIGNMENT);
        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Membuka halaman Pantau Progres...");

        StudyMateTheme.RoundedPanel controlCard = new StudyMateTheme.RoundedPanel(
                10, StudyMateTheme.BG_SURFACE, StudyMateTheme.BORDER_SOFT
        ) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        controlCard.setLayout(new BorderLayout(10, 0));
        controlCard.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        controlCard.setAlignmentX(LEFT_ALIGNMENT);

        JPanel filterKiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filterKiri.setOpaque(false);

        // Tambah: kotak pencarian topik/matkul
        txtCari = new StudyMateTheme.ModernTextField(16, "Cari topik atau matkul...");
        txtCari.setPreferredSize(new Dimension(205, 34));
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

        JLabel lblFilter = new JLabel("Jenis:");
        lblFilter.setFont(StudyMateTheme.FONT_LABEL);
        lblFilter.setForeground(StudyMateTheme.TEXT_SECONDARY);

        cmbFilterJenis = new JComboBox<>(JenisSesi.semuaKodeDenganSemua());
        StudyMateTheme.styleComboBox(cmbFilterJenis);
        StudyMateTheme.applyJenisSesiComboRenderer(cmbFilterJenis);
        cmbFilterJenis.setPreferredSize(new Dimension(155, 34));
        cmbFilterJenis.addActionListener(e -> {
            if (!sedangRender) renderUlangTampilan();
        });

        // Tambah: dropdown filter status sesi
        JLabel lblStatus = new JLabel("Status:");
        lblStatus.setFont(StudyMateTheme.FONT_LABEL);
        lblStatus.setForeground(StudyMateTheme.TEXT_SECONDARY);

        cmbFilterStatus = new JComboBox<>(new String[]{"SEMUA", "BERJALAN", "SEGERA", "TERLAMBAT", "SELESAI"});
        StudyMateTheme.styleComboBox(cmbFilterStatus);
        cmbFilterStatus.setPreferredSize(new Dimension(135, 34));
        cmbFilterStatus.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                String val = (value == null) ? "SEMUA" : value.toString();
                if ("BERJALAN".equals(val)) {
                    lbl.setText("Berjalan");
                } else if ("SEGERA".equals(val)) {
                    lbl.setText("Segera (< 2 jam)");
                } else if ("TERLAMBAT".equals(val)) {
                    lbl.setText("Terlambat");
                } else if ("SELESAI".equals(val)) {
                    lbl.setText("Selesai");
                } else {
                    lbl.setText("Semua Status");
                }
                lbl.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                return lbl;
            }
        });
        cmbFilterStatus.addActionListener(e -> {
            if (!sedangRender) renderUlangTampilan();
        });

        filterKiri.add(txtCari);
        filterKiri.add(lblFilter);
        filterKiri.add(cmbFilterJenis);
        filterKiri.add(lblStatus);
        filterKiri.add(cmbFilterStatus);

        JPanel kontrolKanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        kontrolKanan.setOpaque(false);

        badgeTimerStatus = new StudyMateTheme.PillBadge("TIMER SIAP", StudyMateTheme.BG_SUBTLE, StudyMateTheme.TEXT_MUTED);

        // Tambah: tombol segarkan data
        btnSegarkan = new StudyMateTheme.ModernButton("Segarkan", StudyMateTheme.ButtonVariant.SECONDARY);
        btnSegarkan.setFont(StudyMateTheme.FONT_BADGE);
        btnSegarkan.setMargin(new Insets(6, 12, 6, 12));
        btnSegarkan.addActionListener(e -> segarkanData());

        kontrolKanan.add(badgeTimerStatus);
        kontrolKanan.add(btnSegarkan);

        controlCard.add(filterKiri, BorderLayout.CENTER);
        controlCard.add(kontrolKanan, BorderLayout.EAST);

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

        // 3. Kartu Progres Penyelesaian Keseluruhan + Rekap Jenis Sesi
        StudyMateTheme.RoundedPanel overallCard = new StudyMateTheme.RoundedPanel();
        overallCard.setLayout(new BorderLayout(0, 12));
        overallCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        overallCard.setAlignmentX(LEFT_ALIGNMENT);

        JPanel overallTop = new JPanel(new BorderLayout(10, 0));
        overallTop.setOpaque(false);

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

        JPanel overallRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        overallRight.setOpaque(false);
        // Tambah: badge sisa waktu belajar
        badgeSisaWaktu = new StudyMateTheme.PillBadge("Sisa Waktu: 0 menit", StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT);
        badgeBebanProgres = new StudyMateTheme.PillBadge("Beban Selesai: 0.00 / 0.00", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        lblPersenKeseluruhan = new JLabel("0.0%");
        lblPersenKeseluruhan.setFont(StudyMateTheme.FONT_METRIC_VALUE);
        lblPersenKeseluruhan.setForeground(StudyMateTheme.PRIMARY);
        overallRight.add(badgeSisaWaktu);
        overallRight.add(badgeBebanProgres);
        overallRight.add(lblPersenKeseluruhan);

        overallTop.add(overallText, BorderLayout.CENTER);
        overallTop.add(overallRight, BorderLayout.EAST);

        // Ubah: bungkus bar keseluruhan + info tenggat terdekat di bagian tengah kartu
        JPanel overallCenter = new JPanel();
        overallCenter.setOpaque(false);
        overallCenter.setLayout(new BoxLayout(overallCenter, BoxLayout.Y_AXIS));

        barKeseluruhan = new StudyMateTheme.ModernProgressBar(0.0, StudyMateTheme.PRIMARY);
        barKeseluruhan.setPreferredSize(new Dimension(200, 15));
        barKeseluruhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 15));
        barKeseluruhan.setAlignmentX(LEFT_ALIGNMENT);

        // Tambah: baris info tenggat terdekat di bawah progress bar
        lblTenggatTerdekat = new JLabel("Tenggat terdekat: -");
        lblTenggatTerdekat.setFont(StudyMateTheme.FONT_CAPTION);
        lblTenggatTerdekat.setForeground(StudyMateTheme.TEXT_SECONDARY);
        lblTenggatTerdekat.setAlignmentX(LEFT_ALIGNMENT);

        overallCenter.add(barKeseluruhan);
        overallCenter.add(Box.createVerticalStrut(8));
        overallCenter.add(lblTenggatTerdekat);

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

        overallCard.add(overallTop, BorderLayout.NORTH);
        overallCard.add(overallCenter, BorderLayout.CENTER);
        overallCard.add(rekapWrap, BorderLayout.SOUTH);

        // 4. Bagian Bawah 2 Kolom: Progres per Mata Kuliah (kiri) + Timer Realtime Tenggat & Overtime (kanan)
        JPanel bottomGrid = new JPanel(new GridBagLayout());
        bottomGrid.setOpaque(false);
        bottomGrid.setAlignmentX(LEFT_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.weighty = 1.0;

        // Kartu kiri: Daftar progres per mata kuliah
        StudyMateTheme.RoundedPanel cardMatkul = new StudyMateTheme.RoundedPanel();
        cardMatkul.setLayout(new BorderLayout(0, 12));
        cardMatkul.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        // Ubah: headerMatkul ditambah tombol "Semua Matkul" saat ada matkul yang diklik
        JPanel headerMatkul = new JPanel(new BorderLayout(8, 0));
        headerMatkul.setOpaque(false);

        JPanel matkulTextBox = new JPanel();
        matkulTextBox.setOpaque(false);
        matkulTextBox.setLayout(new BoxLayout(matkulTextBox, BoxLayout.Y_AXIS));
        JLabel lblJudulMatkul = new JLabel("Progres Penyelesaian per Mata Kuliah");
        lblJudulMatkul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulMatkul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSubMatkul = new JLabel("Klik kartu matkul untuk menyaring timer di sebelah kanan.");
        lblSubMatkul.setFont(StudyMateTheme.FONT_CAPTION);
        lblSubMatkul.setForeground(StudyMateTheme.TEXT_MUTED);
        matkulTextBox.add(lblJudulMatkul);
        matkulTextBox.add(Box.createVerticalStrut(3));
        matkulTextBox.add(lblSubMatkul);

        // Tambah: tombol reset filter matkul
        btnResetMatkul = new StudyMateTheme.ModernButton("Semua Matkul", StudyMateTheme.ButtonVariant.CHIP);
        btnResetMatkul.setFont(StudyMateTheme.FONT_BADGE);
        btnResetMatkul.setVisible(false);
        btnResetMatkul.addActionListener(e -> {
            matkulTerpilih = null;
            renderUlangTampilan();
        });

        headerMatkul.add(matkulTextBox, BorderLayout.CENTER);
        headerMatkul.add(btnResetMatkul, BorderLayout.EAST);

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

        chkTampilkanSelesai = new JCheckBox("Tampilkan selesai");
        chkTampilkanSelesai.setSelected(true);
        chkTampilkanSelesai.setOpaque(false);
        chkTampilkanSelesai.setFont(StudyMateTheme.FONT_CAPTION);
        chkTampilkanSelesai.setForeground(StudyMateTheme.TEXT_SECONDARY);
        chkTampilkanSelesai.setFocusPainted(false);
        chkTampilkanSelesai.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chkTampilkanSelesai.addActionListener(e -> renderUlangTampilan());

        headerTimer.add(timerTitleBox, BorderLayout.CENTER);
        headerTimer.add(chkTampilkanSelesai, BorderLayout.EAST);

        panelTimerAktif = new JPanel();
        panelTimerAktif.setOpaque(false);
        panelTimerAktif.setLayout(new BoxLayout(panelTimerAktif, BoxLayout.Y_AXIS));

        cardTimer.add(headerTimer, BorderLayout.NORTH);
        cardTimer.add(panelTimerAktif, BorderLayout.CENTER);

        gbc.gridx = 0;
        gbc.weightx = 0.46;
        gbc.insets = new Insets(0, 0, 0, 16);
        bottomGrid.add(cardMatkul, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.54;
        gbc.insets = new Insets(0, 0, 0, 0);
        bottomGrid.add(cardTimer, gbc);

        content.add(statusBanner);
        content.add(Box.createVerticalStrut(10));
        content.add(controlCard);
        content.add(Box.createVerticalStrut(14));
        content.add(gridKpi);
        content.add(Box.createVerticalStrut(14));
        content.add(overallCard);
        content.add(Box.createVerticalStrut(16));
        content.add(bottomGrid);

        JScrollPane scrollPane = new JScrollPane(content);
        StudyMateTheme.stylePageScrollPane(scrollPane);
        add(scrollPane, BorderLayout.CENTER);
    }

    // Tambah: aksi tombol Segarkan untuk muat ulang data lewat callback MainFrame atau render ulang lokal
    private void segarkanData() {
        if (onStatusBerubah != null) {
            tampilkanSedangMemuat();
            onStatusBerubah.run();
        } else {
            jamSyncTerakhir = LocalTime.now().format(FORMAT_JAM);
            renderUlangTampilan();
        }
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
            if (timerRealtime.isRunning()) {
                timerRealtime.stop();
            }
            kartuAktifBerjalan.clear();
            perbaruiBadgeStatusTimer();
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

    // Menyalakan atau mematikan Swing Timer berdasarkan kondisi halaman aktif & jumlah item berjalan
    private void evaluasiStatusTimer() {
        if (halamanAktif && !kartuAktifBerjalan.isEmpty()) {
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

    // Handler Swing Timer setiap 1 detik di EDT untuk memperbarui semua sesi berjalan
    private void onTickRealtime() {
        if (!halamanAktif || kartuAktifBerjalan.isEmpty()) {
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

        // Tambah: perbarui juga timer pada teks tenggat terdekat tiap detik
        if (sesiTerdekat != null) {
            perbaruiTeksTenggatTerdekat(sekarang, 1);
        }

        perbaruiBadgeStatusTimer();

        // Jika ada sesi yang baru saja melewati tenggat pada detik ini, perbarui KPI & status matkul secara langsung
        if (adaTransisiOvertime) {
            renderUlangTampilan();
        }
    }

    private void perbaruiBadgeStatusTimer() {
        if (timerRealtime.isRunning()) {
            badgeTimerStatus.setText("LIVE • " + LocalTime.now().format(FORMAT_JAM));
            badgeTimerStatus.setBadgeColors(StudyMateTheme.SUCCESS_SOFT, StudyMateTheme.SUCCESS_TEXT);
        } else if (kartuAktifBerjalan.isEmpty()) {
            badgeTimerStatus.setText("TIMER BERHENTI");
            badgeTimerStatus.setBadgeColors(StudyMateTheme.BG_SUBTLE, StudyMateTheme.TEXT_MUTED);
        } else {
            badgeTimerStatus.setText("TIMER DIJEDA");
            badgeTimerStatus.setBadgeColors(StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
        }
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

    // Membangun ulang seluruh KPI, rekap jenis sesi, progres per mata kuliah, dan kartu timer realtime
    private void renderUlangTampilan() {
        sedangRender = true;
        try {
            LocalDateTime sekarang = LocalDateTime.now();
            String filterJenis = (String) cmbFilterJenis.getSelectedItem();
            if (filterJenis == null) {
                filterJenis = "SEMUA";
            }
            String filterStatus = (String) cmbFilterStatus.getSelectedItem();
            if (filterStatus == null) {
                filterStatus = "SEMUA";
            }
            String keyword = (txtCari.getText() == null) ? "" : txtCari.getText().trim().toLowerCase();

            // 1. Hitung rekap global untuk setiap JenisSesi (untuk strip rekap interaktif)
            Map<JenisSesi, int[]> rekapJenis = new EnumMap<>(JenisSesi.class);
            for (JenisSesi js : JenisSesi.values()) {
                rekapJenis.put(js, new int[3]); // [0]=total, [1]=selesai, [2]=terlambat
            }
            for (SesiBelajar sesi : semuaDataTerbaru) {
                JenisSesi js = sesi.getJenisSesiEnum();
                int[] stat = rekapJenis.get(js);
                stat[0]++;
                if (sesi.isSelesai()) {
                    stat[1]++;
                } else if (sesi.isTerlambat(sekarang)) {
                    stat[2]++;
                }
            }
            bangunStripRekapJenis(rekapJenis, filterJenis);

            // 2. Ubah: saring data berdasarkan filter Jenis Sesi, Status, dan kata kunci pencarian
            List<SesiBelajar> data = new ArrayList<>();
            for (SesiBelajar sesi : semuaDataTerbaru) {
                if (!"SEMUA".equalsIgnoreCase(filterJenis)) {
                    if (!sesi.getJenisSesiEnum().getKode().equalsIgnoreCase(filterJenis)) {
                        continue;
                    }
                }
                if (!keyword.isEmpty()) {
                    boolean cocokTopik = sesi.getTopik().toLowerCase().contains(keyword);
                    boolean cocokMatkul = sesi.getMataKuliah().toLowerCase().contains(keyword);
                    if (!cocokTopik && !cocokMatkul) {
                        continue;
                    }
                }
                if (!"SEMUA".equalsIgnoreCase(filterStatus)) {
                    WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasi(sesi, sekarang);
                    if ("SELESAI".equals(filterStatus) && !sesi.isSelesai()) continue;
                    if ("TERLAMBAT".equals(filterStatus) && info.getStatusWaktu() != WaktuTenggatUtil.StatusWaktu.TERLAMBAT) continue;
                    if ("SEGERA".equals(filterStatus) && info.getStatusWaktu() != WaktuTenggatUtil.StatusWaktu.SEGERA) continue;
                    if ("BERJALAN".equals(filterStatus) && info.getStatusWaktu() != WaktuTenggatUtil.StatusWaktu.TERJADWAL) continue;
                }
                data.add(sesi);
            }

            // Tambah: bersihkan filter matkulTerpilih kalau matkulnya sudah tidak muncul di hasil saringan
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
            int jumlahTerjadwal = 0;
            int sisaMenitBelum = 0; // Tambah: akumulasi durasi sesi yang belum selesai
            double totalBeban = 0.0;
            double bebanSelesai = 0.0;

            Map<String, ProgresMatkul> petaMatkul = new LinkedHashMap<>();
            List<SesiBelajar> sesiBelumSemua = new ArrayList<>();
            List<SesiBelajar> sesiBelumTimer = new ArrayList<>();
            List<SesiBelajar> sesiSelesaiList = new ArrayList<>();

            for (SesiBelajar sesi : data) {
                DapatDipantau pantauan = sesi;
                double beban = sesi.hitungBebanBelajar();
                totalBeban += beban;

                ProgresMatkul pm = petaMatkul.computeIfAbsent(sesi.getMataKuliah(), ProgresMatkul::new);
                pm.totalSesi++;
                pm.totalDurasi += sesi.getDurasiMenit();
                pm.totalBeban += beban;

                boolean cocokMatkul = (matkulTerpilih == null || sesi.getMataKuliah().equalsIgnoreCase(matkulTerpilih));

                if (pantauan.isSelesai()) {
                    jumlahSelesai++;
                    bebanSelesai += beban;
                    pm.selesai++;
                    if (cocokMatkul) {
                        sesiSelesaiList.add(sesi);
                    }
                } else {
                    sesiBelumSemua.add(sesi);
                    sisaMenitBelum += sesi.getDurasiMenit();
                    pm.sisaDurasi += sesi.getDurasiMenit();
                    pm.daftarTopikBelum.add(sesi.getTopik());
                    if (sesi.isTerlambat(sekarang)) {
                        jumlahTerlambat++;
                        pm.terlambat++;
                    } else {
                        jumlahTerjadwal++;
                    }
                    if (cocokMatkul) {
                        sesiBelumTimer.add(sesi);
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
                    petaMatkul.size() + " mata kuliah" + ("SEMUA".equals(filterJenis) ? "" : " • " + StudyMateTheme.formatNamaJenisSesi(filterJenis))
            );
            cardSesiSelesai.setMetric(
                    String.valueOf(jumlahSelesai),
                    String.format("%.1f%% dari sesi tampil", persenKeseluruhan)
            );
            cardBelumSelesai.setMetric(
                    String.valueOf(jumlahTerjadwal),
                    jumlahTerjadwal == 0 ? "Tidak ada sesi menunggu" : "Countdown realtime aktif"
            );
            cardTerlambat.setMetric(
                    String.valueOf(jumlahTerlambat),
                    jumlahTerlambat == 0 ? "Semua jadwal terkendali" : "Overtime (+) belum selesai"
            );
            cardTerlambat.setAccentColor(jumlahTerlambat == 0 ? StudyMateTheme.SUCCESS : StudyMateTheme.DANGER);

            // Perbarui kartu progres keseluruhan
            lblPersenKeseluruhan.setText(String.format("%.1f%%", persenKeseluruhan));
            lblPersenKeseluruhan.setForeground(warnaKeseluruhan);
            lblDetailKeseluruhan.setText(
                    jumlahSelesai + " dari " + totalSesi + " sesi selesai  |  "
                    + jumlahTerjadwal + " berjalan  |  " + jumlahTerlambat + " terlambat"
            );
            barKeseluruhan.setProgress(persenKeseluruhan, warnaKeseluruhan);
            badgeSisaWaktu.setText("Sisa Waktu: " + StudyMateTheme.formatDurasiJamMenit(sisaMenitBelum));
            badgeBebanProgres.setText(String.format("Beban Selesai: %.2f / %.2f", bebanSelesai, totalBeban));

            // Tambah: perbarui teks tenggat terdekat
            if (sesiBelumSemua.isEmpty()) {
                sesiTerdekat = null;
            } else {
                sesiTerdekat = Collections.min(sesiBelumSemua, Comparator
                        .comparing(SesiBelajar::getTenggatWaktu)
                        .thenComparingInt(SesiBelajar::getIdSesi));
            }
            perbaruiTeksTenggatTerdekat(sekarang, totalSesi);

            // Bangun ulang daftar progres per mata kuliah secara dinamis
            panelDaftarMatkul.removeAll();
            if (petaMatkul.isEmpty()) {
                panelDaftarMatkul.add(buatEmptyState(
                        "Belum ada sesi belajar untuk filter ini.",
                        "Tambahkan sesi melalui Form Sesi Belajar atau ubah filter pencarian."
                ));
            } else {
                List<ProgresMatkul> daftarUrut = new ArrayList<>(petaMatkul.values());
                daftarUrut.sort(Comparator
                        .comparingDouble(ProgresMatkul::getPersenSelesai).reversed()
                        .thenComparing(Comparator.comparingInt((ProgresMatkul p) -> p.totalSesi).reversed())
                        .thenComparing(p -> p.namaMatkul));

                for (int i = 0; i < daftarUrut.size(); i++) {
                    panelDaftarMatkul.add(buatItemProgresMatkul(daftarUrut.get(i)));
                    if (i < daftarUrut.size() - 1) {
                        panelDaftarMatkul.add(Box.createVerticalStrut(10));
                    }
                }
            }
            panelDaftarMatkul.revalidate();
            panelDaftarMatkul.repaint();

            // Bangun ulang panel Timer Realtime (sesi belum selesai dengan countdown/overtime + sesi selesai beku)
            panelTimerAktif.removeAll();
            kartuAktifBerjalan.clear();

            if (totalSesi == 0) {
                lblSubTimer.setText("Belum ada sesi untuk dipantau.");
                panelTimerAktif.add(buatEmptyState(
                        "Belum ada jadwal aktif.",
                        "Tambahkan sesi belajar dengan tanggal & waktu tenggat untuk melihat timer realtime."
                ));
            } else {
                // Urutkan sesi belum selesai: overtime terbesar / paling mendesak di atas (tenggat paling awal dulu)
                sesiBelumTimer.sort(Comparator
                        .comparing((SesiBelajar s) -> s.isTerlambat(sekarang)).reversed()
                        .thenComparing(SesiBelajar::getTenggatWaktu)
                        .thenComparingInt(SesiBelajar::getIdSesi));

                String ketMatkul = (matkulTerpilih != null) ? " [" + matkulTerpilih + "]" : "";
                lblSubTimer.setText(
                        sesiBelumTimer.size() + " sesi berjalan" + ketMatkul + "  •  "
                        + sesiSelesaiList.size() + " sesi selesai (timer dihentikan)"
                );

                if (sesiBelumTimer.isEmpty()) {
                    panelTimerAktif.add(buatEmptyState(
                            "Tidak ada sesi berjalan pada tampilan ini.",
                            "Semua sesi sudah selesai atau tidak cocok dengan filter aktif."
                    ));
                } else {
                    for (int i = 0; i < sesiBelumTimer.size(); i++) {
                        KartuTimerSesi kartu = new KartuTimerSesi(sesiBelumTimer.get(i), sekarang);
                        kartuAktifBerjalan.add(kartu);
                        panelTimerAktif.add(kartu);
                        if (i < sesiBelumTimer.size() - 1) {
                            panelTimerAktif.add(Box.createVerticalStrut(10));
                        }
                    }
                }

                // Sesi yang sudah SELESAI ditampilkan terpisah dalam keadaan timer dihentikan/beku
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
                        // Tidak dimasukkan ke kartuAktifBerjalan agar timer benar-benar beku/tidak di-tick
                        panelTimerAktif.add(kartuSelesai);
                        if (i < sesiSelesaiList.size() - 1) {
                            panelTimerAktif.add(Box.createVerticalStrut(8));
                        }
                    }
                }
            }
            panelTimerAktif.revalidate();
            panelTimerAktif.repaint();

            // Sinkronkan status Swing Timer (jalan jika halaman aktif & ada item belum selesai, berhenti jika tidak)
            evaluasiStatusTimer();

            if (semuaDataTerbaru.isEmpty()) {
                statusBanner.showMessage(
                        StudyMateTheme.BannerType.WARNING,
                        "Database belum memiliki data sesi belajar (sinkronisasi pukul " + jamSyncTerakhir + ")."
                );
            } else if (totalSesi == 0) {
                statusBanner.showMessage(
                        StudyMateTheme.BannerType.INFO,
                        "Tidak ada sesi yang cocok dengan filter saat ini (sinkronisasi pukul " + jamSyncTerakhir + ")."
                );
            } else {
                String infoMatkul = (matkulTerpilih != null) ? " • Filter: " + matkulTerpilih : "";
                statusBanner.showMessage(
                        StudyMateTheme.BannerType.SUCCESS,
                        "Memantau " + totalSesi + " sesi (" + sesiBelumSemua.size() + " timer aktif, "
                        + jumlahTerlambat + " overtime)" + infoMatkul + " • Sinkronisasi " + jamSyncTerakhir
                );
            }

            revalidate();
            repaint();
        } finally {
            sedangRender = false;
        }
    }

    // Tambah: format dan update label tenggat terdekat
    private void perbaruiTeksTenggatTerdekat(LocalDateTime sekarang, int totalSesi) {
        if (sesiTerdekat == null) {
            lblTenggatTerdekat.setText(totalSesi == 0
                    ? "Tenggat terdekat: belum ada sesi pada filter ini."
                    : "Tenggat terdekat: semua sesi pada filter ini sudah selesai!");
            lblTenggatTerdekat.setForeground(totalSesi == 0 ? StudyMateTheme.TEXT_MUTED : StudyMateTheme.SUCCESS_TEXT);
            return;
        }
        WaktuTenggatUtil.InfoWaktu infoDekat = WaktuTenggatUtil.evaluasi(sesiTerdekat, sekarang);
        String labelAwal = infoDekat.isOvertime() ? "Paling mendesak (Overtime): " : "Tenggat terdekat: ";
        lblTenggatTerdekat.setText(
                labelAwal + sesiTerdekat.getTopik() + " (" + sesiTerdekat.getMataKuliah() + ") • "
                + sesiTerdekat.getTenggatWaktu().format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS)
                + " [" + infoDekat.getTeksTimer() + "]"
        );
        lblTenggatTerdekat.setForeground(infoDekat.isOvertime() ? StudyMateTheme.DANGER_TEXT : StudyMateTheme.TEXT_SECONDARY);
    }

    // Membangun strip tombol rekap interaktif untuk seluruh JenisSesi (TEORI, PRAKTIKUM, REVIEW_UJIAN, TUGAS, QUIZ)
    private void bangunStripRekapJenis(Map<JenisSesi, int[]> rekapJenis, String filterAktif) {
        panelRekapJenis.removeAll();

        StudyMateTheme.ModernButton chipSemua = new StudyMateTheme.ModernButton(
                "Semua (" + semuaDataTerbaru.size() + ")", StudyMateTheme.ButtonVariant.CHIP
        );
        chipSemua.setSelectedChip("SEMUA".equalsIgnoreCase(filterAktif));
        chipSemua.addActionListener(e -> cmbFilterJenis.setSelectedItem("SEMUA"));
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
                    cmbFilterJenis.setSelectedItem("SEMUA");
                } else {
                    cmbFilterJenis.setSelectedItem(js.getKode());
                }
            });
            panelRekapJenis.add(chip);
        }
        panelRekapJenis.revalidate();
        panelRekapJenis.repaint();
    }

    // Membangun satu kartu baris progres mata kuliah
    // Ubah: kartu bisa diklik untuk menyaring daftar timer sebelah kanan + ada efek hover
    private JPanel buatItemProgresMatkul(ProgresMatkul pm) {
        boolean terpilih = pm.namaMatkul.equalsIgnoreCase(matkulTerpilih);
        StudyMateTheme.RoundedPanel rowCard = new StudyMateTheme.RoundedPanel(
                10,
                terpilih ? StudyMateTheme.PRIMARY_SOFT : StudyMateTheme.BG_SUBTLE,
                terpilih ? StudyMateTheme.PRIMARY : StudyMateTheme.BORDER_SOFT
        );
        rowCard.setLayout(new BoxLayout(rowCard, BoxLayout.Y_AXIS));
        rowCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        rowCard.setAlignmentX(LEFT_ALIGNMENT);
        rowCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 98));
        rowCard.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        rowCard.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!terpilih) rowCard.setBorderColor(StudyMateTheme.BORDER_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!terpilih) rowCard.setBorderColor(StudyMateTheme.BORDER_SOFT);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                matkulTerpilih = pm.namaMatkul.equalsIgnoreCase(matkulTerpilih) ? null : pm.namaMatkul;
                renderUlangTampilan();
            }
        });

        double persen = pm.getPersenSelesai();
        Color barColor = StudyMateTheme.colorForProgress(persen);

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblNama = new JLabel(pm.namaMatkul + (terpilih ? " (Dipilih)" : ""));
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
            infoBawah += "  |  Sisa: " + topikBerikutnya;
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

    // Ubah: dibuat umum agar bisa dipakai untuk "Tandai Selesai" sekaligus "Buka Lagi" (BELUM <-> SELESAI)
    private void ubahStatusSesiCepat(SesiBelajar sesi, boolean jadiSelesai, StudyMateTheme.ModernButton tombol) {
        if (jadwalDAO == null || sesi == null) {
            return;
        }
        tombol.setEnabled(false);
        tombol.setText("Menyimpan...");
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
                                    : "Sesi \"" + sesi.getTopik() + "\" dibuka kembali dan timer dilanjutkan."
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
                    tombol.setEnabled(true);
                    tombol.setText(jadiSelesai ? "Tandai Selesai" : "Buka Lagi");
                    tampilkanError(pesanError);
                })
        );
        new Thread(task).start();
    }

    // Tambah: popup detail sesi untuk melihat catatan khusus dan info lengkap sesi
    private void tampilkanDetailSesi(SesiBelajar sesi) {
        if (sesi == null) {
            return;
        }
        WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasi(sesi, LocalDateTime.now());
        String catatan = (sesi.getCatatanKhusus() == null || sesi.getCatatanKhusus().isEmpty())
                ? "-"
                : sesi.getCatatanKhusus();

        String isi = "Mata Kuliah   : " + sesi.getMataKuliah() + "\n"
                + "Topik         : " + sesi.getTopik() + "\n"
                + "Jenis Sesi    : " + sesi.getJenisSesiEnum().getLabelTampil() + "\n"
                + "Tenggat       : " + sesi.getTenggatWaktu().format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS) + "\n"
                + "Durasi        : " + StudyMateTheme.formatDurasiJamMenit(sesi.getDurasiMenit()) + "\n"
                + "Beban Belajar : " + String.format("%.2f", sesi.hitungBebanBelajar()) + "\n"
                + "Status        : " + sesi.getRingkasanStatus() + " (" + info.getTeksTimer() + ")\n"
                + "Detail Khusus : " + sesi.getLabelDetailKhusus() + "\n"
                + "Catatan       : " + catatan;

        JOptionPane.showMessageDialog(this, isi, "Detail Sesi Belajar", JOptionPane.INFORMATION_MESSAGE);
    }

    // Kartu sesi individual yang menampilkan timer countdown / overtime '+' secara realtime
    private class KartuTimerSesi extends StudyMateTheme.RoundedPanel {
        private final SesiBelajar sesi;
        private final JPanel garisStatus; // Tambah: penanda warna tipis di sisi kiri kartu
        private final StudyMateTheme.PillBadge badgeStatusWaktu;
        private final JLabel lblTimer;
        private final JLabel lblKetTimer;
        private final JLabel lblMeta;
        private boolean terakhirOvertime;

        KartuTimerSesi(SesiBelajar sesi, LocalDateTime waktuAwal) {
            super(12, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
            this.sesi = sesi;
            this.terakhirOvertime = sesi.isTerlambat(waktuAwal);

            setLayout(new BorderLayout(10, 0));
            setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 14));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 128));

            // Tambah: garis warna status di sisi kiri kartu
            garisStatus = new JPanel();
            garisStatus.setPreferredSize(new Dimension(4, 80));
            garisStatus.setBackground(StudyMateTheme.PRIMARY);
            add(garisStatus, BorderLayout.WEST);

            JPanel isiKartu = new JPanel(new BorderLayout(0, 8));
            isiKartu.setOpaque(false);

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

            // Baris tengah: Mata Kuliah, Tenggat Tanggal+Jam, Durasi
            lblMeta = new JLabel(
                    sesi.getMataKuliah() + "  •  Tenggat: "
                    + sesi.getTenggatWaktu().format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS)
                    + "  •  " + sesi.getDurasiMenit() + " mnt"
            );
            lblMeta.setFont(StudyMateTheme.FONT_CAPTION);
            lblMeta.setForeground(StudyMateTheme.TEXT_SECONDARY);

            // Baris bawah: Kotak Timer Realtime (kiri) + Tombol Detail & Tandai Selesai/Buka Lagi (kanan)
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

            JPanel aksiBlock = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            aksiBlock.setOpaque(false);

            // Tambah: tombol lihat detail catatan sesi
            StudyMateTheme.ModernButton btnDetail = new StudyMateTheme.ModernButton(
                    "Detail", StudyMateTheme.ButtonVariant.SECONDARY
            );
            btnDetail.setFont(StudyMateTheme.FONT_BADGE);
            btnDetail.setMargin(new Insets(5, 10, 5, 10));
            btnDetail.addActionListener(e -> tampilkanDetailSesi(sesi));
            aksiBlock.add(btnDetail);

            if (jadwalDAO != null) {
                if (!sesi.isSelesai()) {
                    StudyMateTheme.ModernButton btnSelesai = new StudyMateTheme.ModernButton(
                            "Tandai Selesai", StudyMateTheme.ButtonVariant.SUCCESS
                    );
                    btnSelesai.setFont(StudyMateTheme.FONT_BADGE);
                    btnSelesai.setMargin(new Insets(5, 11, 5, 11));
                    btnSelesai.addActionListener(e -> ubahStatusSesiCepat(sesi, true, btnSelesai));
                    aksiBlock.add(btnSelesai);
                } else {
                    // Tambah: tombol buka lagi untuk mengembalikan status selesai ke BELUM
                    StudyMateTheme.ModernButton btnBukaLagi = new StudyMateTheme.ModernButton(
                            "Buka Lagi", StudyMateTheme.ButtonVariant.CHIP
                    );
                    btnBukaLagi.setFont(StudyMateTheme.FONT_BADGE);
                    btnBukaLagi.setMargin(new Insets(5, 10, 5, 10));
                    btnBukaLagi.addActionListener(e -> ubahStatusSesiCepat(sesi, false, btnBukaLagi));
                    aksiBlock.add(btnBukaLagi);
                }
            }

            bottomRow.add(timerBlock, BorderLayout.CENTER);
            bottomRow.add(aksiBlock, BorderLayout.EAST);

            isiKartu.add(topRow, BorderLayout.NORTH);
            isiKartu.add(lblMeta, BorderLayout.CENTER);
            isiKartu.add(bottomRow, BorderLayout.SOUTH);

            add(isiKartu, BorderLayout.CENTER);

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
                    garisStatus.setBackground(StudyMateTheme.SUCCESS);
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
                    garisStatus.setBackground(StudyMateTheme.DANGER);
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
                    garisStatus.setBackground(StudyMateTheme.WARNING);
                    badgeStatusWaktu.setText("SEGERA");
                    badgeStatusWaktu.setBadgeColors(StudyMateTheme.WARNING, Color.WHITE);
                    lblTimer.setFont(StudyMateTheme.FONT_TIMER);
                    lblTimer.setText(info.getTeksTimer());
                    lblTimer.setForeground(StudyMateTheme.WARNING_TEXT);
                    lblKetTimer.setText("Sisa waktu (mendekati tenggat)");
                    lblKetTimer.setForeground(StudyMateTheme.WARNING_TEXT);
                    lblMeta.setForeground(StudyMateTheme.TEXT_SECONDARY);
                    break;

                case TERJADWAL:
                default:
                    setBackground(StudyMateTheme.BG_SUBTLE);
                    setBorderColor(StudyMateTheme.BORDER_SOFT);
                    garisStatus.setBackground(StudyMateTheme.PRIMARY);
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
