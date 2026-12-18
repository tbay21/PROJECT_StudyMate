import java.awt.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List; // Wajib ditulis spesifik agar tidak bentrok dengan java.awt.List
import javax.swing.*;


// Panel halaman Pantau Progres dengan timer realtime (countdown & overtime '+'), filter, dan rekap per jenis sesi
public class PanelPantauProgres extends JPanel {

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JadwalDAO jadwalDAO; // Opsional untuk aksi cepat "Tandai Selesai"
    private final Runnable onStatusBerubah; // Callback sinkronisasi ke MainFrame

    private StudyMateTheme.StatusBanner statusBanner;
    private JComboBox<String> cmbFilterJenis;
    private StudyMateTheme.PillBadge badgeTimerStatus;

    private StudyMateTheme.MetricCard cardTotalSesi;
    private StudyMateTheme.MetricCard cardSesiSelesai;
    private StudyMateTheme.MetricCard cardBelumSelesai;
    private StudyMateTheme.MetricCard cardTerlambat;

    private JLabel lblPersenKeseluruhan;
    private JLabel lblDetailKeseluruhan;
    private StudyMateTheme.ModernProgressBar barKeseluruhan;
    private StudyMateTheme.PillBadge badgeBebanProgres;
    private JPanel panelRekapJenis;

    private JPanel panelDaftarMatkul;
    private JPanel panelTimerAktif;
    private JCheckBox chkTampilkanSelesai;
    private JLabel lblSubTimer;

    // Data cache lokal & pengelolaan timer realtime berbasis Swing Timer (aman di EDT)
    private List<SesiBelajar> semuaDataTerbaru = new ArrayList<>();
    private String jamSyncTerakhir = "-";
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

        // 1. Baris atas: Banner status + filter jenis sesi + indikator live timer
        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(LEFT_ALIGNMENT);
        topRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Membuka halaman Pantau Progres...");

        StudyMateTheme.RoundedPanel controlCard = new StudyMateTheme.RoundedPanel(
                10, StudyMateTheme.BG_SURFACE, StudyMateTheme.BORDER_SOFT
        );
        controlCard.setLayout(new FlowLayout(FlowLayout.RIGHT, 8, 6));

        JLabel lblFilter = new JLabel("Jenis Sesi:");
        lblFilter.setFont(StudyMateTheme.FONT_LABEL);
        lblFilter.setForeground(StudyMateTheme.TEXT_SECONDARY);

        cmbFilterJenis = new JComboBox<>(JenisSesi.semuaKodeDenganSemua());
        StudyMateTheme.styleComboBox(cmbFilterJenis);
        StudyMateTheme.applyJenisSesiComboRenderer(cmbFilterJenis);
        cmbFilterJenis.setPreferredSize(new Dimension(175, 34));
        cmbFilterJenis.addActionListener(e -> renderUlangTampilan());

        badgeTimerStatus = new StudyMateTheme.PillBadge("TIMER SIAP", StudyMateTheme.BG_SUBTLE, StudyMateTheme.TEXT_MUTED);

        controlCard.add(lblFilter);
        controlCard.add(cmbFilterJenis);
        controlCard.add(badgeTimerStatus);

        topRow.add(statusBanner, BorderLayout.CENTER);
        topRow.add(controlCard, BorderLayout.EAST);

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

        JPanel overallRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        overallRight.setOpaque(false);
        badgeBebanProgres = new StudyMateTheme.PillBadge("Beban Selesai: 0.00 / 0.00", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        lblPersenKeseluruhan = new JLabel("0.0%");
        lblPersenKeseluruhan.setFont(StudyMateTheme.FONT_METRIC_VALUE);
        lblPersenKeseluruhan.setForeground(StudyMateTheme.PRIMARY);
        overallRight.add(badgeBebanProgres);
        overallRight.add(lblPersenKeseluruhan);

        overallTop.add(overallText, BorderLayout.CENTER);
        overallTop.add(overallRight, BorderLayout.EAST);

        barKeseluruhan = new StudyMateTheme.ModernProgressBar(0.0, StudyMateTheme.PRIMARY);
        barKeseluruhan.setPreferredSize(new Dimension(200, 15));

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
        overallCard.add(barKeseluruhan, BorderLayout.CENTER);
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

        JPanel headerMatkul = new JPanel();
        headerMatkul.setOpaque(false);
        headerMatkul.setLayout(new BoxLayout(headerMatkul, BoxLayout.Y_AXIS));
        JLabel lblJudulMatkul = new JLabel("Progres Penyelesaian per Mata Kuliah");
        lblJudulMatkul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulMatkul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSubMatkul = new JLabel("Diurutkan berdasarkan persentase penyelesaian dan jumlah sesi.");
        lblSubMatkul.setFont(StudyMateTheme.FONT_CAPTION);
        lblSubMatkul.setForeground(StudyMateTheme.TEXT_MUTED);
        headerMatkul.add(lblJudulMatkul);
        headerMatkul.add(Box.createVerticalStrut(3));
        headerMatkul.add(lblSubMatkul);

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
        gbc.weightx = 0.48;
        gbc.insets = new Insets(0, 0, 0, 16);
        bottomGrid.add(cardMatkul, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.52;
        gbc.insets = new Insets(0, 0, 0, 0);
        bottomGrid.add(cardTimer, gbc);

        content.add(topRow);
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
        LocalDateTime sekarang = LocalDateTime.now();
        String filterJenis = (String) cmbFilterJenis.getSelectedItem();
        if (filterJenis == null) {
            filterJenis = "SEMUA";
        }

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

        // 2. Saring data berdasarkan filter Jenis Sesi aktif
        List<SesiBelajar> data = new ArrayList<>();
        for (SesiBelajar sesi : semuaDataTerbaru) {
            if (!"SEMUA".equalsIgnoreCase(filterJenis)) {
                if (!sesi.getJenisSesiEnum().getKode().equalsIgnoreCase(filterJenis)) {
                    continue;
                }
            }
            data.add(sesi);
        }

        int totalSesi = data.size();
        int jumlahSelesai = 0;
        int jumlahTerlambat = 0;
        int jumlahTerjadwal = 0;
        double totalBeban = 0.0;
        double bebanSelesai = 0.0;

        Map<String, ProgresMatkul> petaMatkul = new LinkedHashMap<>();
        List<SesiBelajar> sesiBelum = new ArrayList<>();
        List<SesiBelajar> sesiSelesaiList = new ArrayList<>();

        for (SesiBelajar sesi : data) {
            DapatDipantau pantauan = sesi;
            double beban = sesi.hitungBebanBelajar();
            totalBeban += beban;

            ProgresMatkul pm = petaMatkul.computeIfAbsent(sesi.getMataKuliah(), ProgresMatkul::new);
            pm.totalSesi++;
            pm.totalDurasi += sesi.getDurasiMenit();
            pm.totalBeban += beban;

            if (pantauan.isSelesai()) {
                jumlahSelesai++;
                bebanSelesai += beban;
                pm.selesai++;
                sesiSelesaiList.add(sesi);
            } else {
                sesiBelum.add(sesi);
                pm.daftarTopikBelum.add(sesi.getTopik());
                if (sesi.isTerlambat(sekarang)) {
                    jumlahTerlambat++;
                    pm.terlambat++;
                } else {
                    jumlahTerjadwal++;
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
        badgeBebanProgres.setText(String.format("Beban Selesai: %.2f / %.2f", bebanSelesai, totalBeban));

        // Bangun ulang daftar progres per mata kuliah secara dinamis
        panelDaftarMatkul.removeAll();
        if (petaMatkul.isEmpty()) {
            panelDaftarMatkul.add(buatEmptyState(
                    "Belum ada sesi belajar untuk filter ini.",
                    "Tambahkan sesi melalui Form Sesi Belajar atau ubah filter Jenis Sesi ke Semua."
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
            sesiBelum.sort(Comparator
                    .comparing((SesiBelajar s) -> s.isTerlambat(sekarang)).reversed()
                    .thenComparing(SesiBelajar::getTenggatWaktu)
                    .thenComparingInt(SesiBelajar::getIdSesi));

            lblSubTimer.setText(
                    sesiBelum.size() + " sesi berjalan (update/detik)  •  "
                    + sesiSelesaiList.size() + " sesi selesai (timer dihentikan)"
            );

            if (sesiBelum.isEmpty()) {
                panelTimerAktif.add(buatEmptyState(
                        "Semua sesi pada filter ini sudah selesai!",
                        "Timer realtime otomatis dihentikan karena tidak ada sesi yang masih berjalan."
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

            // Sesi yang sudah SELESAI ditampilkan terpisah dalam keadaan timer dihentikan/beku
            if (chkTampilkanSelesai.isSelected() && !sesiSelesaiList.isEmpty()) {
                if (!sesiBelum.isEmpty() || totalSesi > 0) {
                    panelTimerAktif.add(Box.createVerticalStrut(14));
                }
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
                    "Tidak ada sesi untuk jenis " + StudyMateTheme.formatNamaJenisSesi(filterJenis)
                    + " (sinkronisasi pukul " + jamSyncTerakhir + ")."
            );
        } else {
            statusBanner.showMessage(
                    StudyMateTheme.BannerType.SUCCESS,
                    "Memantau " + totalSesi + " sesi (" + sesiBelum.size() + " timer aktif, "
                    + jumlahTerlambat + " overtime) • Sinkronisasi " + jamSyncTerakhir
            );
        }

        revalidate();
        repaint();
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
    private JPanel buatItemProgresMatkul(ProgresMatkul pm) {
        StudyMateTheme.RoundedPanel rowCard = new StudyMateTheme.RoundedPanel(
                10, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT
        );
        rowCard.setLayout(new BoxLayout(rowCard, BoxLayout.Y_AXIS));
        rowCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        rowCard.setAlignmentX(LEFT_ALIGNMENT);
        rowCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        double persen = pm.getPersenSelesai();
        Color barColor = StudyMateTheme.colorForProgress(persen);

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblNama = new JLabel(pm.namaMatkul);
        lblNama.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblNama.setForeground(StudyMateTheme.TEXT_PRIMARY);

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
                + "  |  Beban: " + String.format("%.2f", pm.totalBeban);
        if (!pm.daftarTopikBelum.isEmpty()) {
            String topikBerikutnya = pm.daftarTopikBelum.get(0);
            if (topikBerikutnya.length() > 34) {
                topikBerikutnya = topikBerikutnya.substring(0, 31) + "...";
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

    // Menandai satu sesi menjadi SELESAI langsung dari kartu timer dan menghentikan timernya
    private void tandaiSesiSelesaiCepat(SesiBelajar sesi, StudyMateTheme.ModernButton tombol) {
        if (jadwalDAO == null || sesi == null || sesi.isSelesai()) {
            return;
        }
        tombol.setEnabled(false);
        tombol.setText("Menyimpan...");
        sesi.tandaiSelesai();

        SimpanSesiRunnable task = new SimpanSesiRunnable(
                jadwalDAO,
                SimpanSesiRunnable.ModeAksi.UBAH_STATUS,
                sesi.getIdSesi(),
                sesi.getStatus(),
                pesan -> SwingUtilities.invokeLater(() -> {
                    renderUlangTampilan();
                    statusBanner.showMessage(
                            StudyMateTheme.BannerType.SUCCESS,
                            "Sesi \"" + sesi.getTopik() + "\" ditandai SELESAI dan timernya telah dihentikan."
                    );
                    if (onStatusBerubah != null) {
                        onStatusBerubah.run();
                    }
                }),
                pesanError -> SwingUtilities.invokeLater(() -> {
                    sesi.tandaiBelumSelesai();
                    tombol.setEnabled(true);
                    tombol.setText("Tandai Selesai");
                    tampilkanError(pesanError);
                })
        );
        new Thread(task).start();
    }

    // Kartu sesi individual yang menampilkan timer countdown / overtime '+' secara realtime
    private class KartuTimerSesi extends StudyMateTheme.RoundedPanel {
        private final SesiBelajar sesi;
        private final StudyMateTheme.PillBadge badgeStatusWaktu;
        private final JLabel lblTimer;
        private final JLabel lblKetTimer;
        private final JLabel lblMeta;
        private boolean terakhirOvertime;

        KartuTimerSesi(SesiBelajar sesi, LocalDateTime waktuAwal) {
            super(12, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
            this.sesi = sesi;
            this.terakhirOvertime = sesi.isTerlambat(waktuAwal);

            setLayout(new BorderLayout(0, 8));
            setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 124));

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

            // Baris bawah: Kotak Timer Realtime (kiri) + Tombol Tandai Selesai cepat (kanan)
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

            bottomRow.add(timerBlock, BorderLayout.CENTER);

            if (!sesi.isSelesai() && jadwalDAO != null) {
                StudyMateTheme.ModernButton btnSelesai = new StudyMateTheme.ModernButton(
                        "Tandai Selesai", StudyMateTheme.ButtonVariant.SUCCESS
                );
                btnSelesai.setFont(StudyMateTheme.FONT_BADGE);
                btnSelesai.setMargin(new Insets(5, 11, 5, 11));
                btnSelesai.addActionListener(e -> tandaiSesiSelesaiCepat(sesi, btnSelesai));
                bottomRow.add(btnSelesai, BorderLayout.EAST);
            }

            add(topRow, BorderLayout.NORTH);
            add(lblMeta, BorderLayout.CENTER);
            add(bottomRow, BorderLayout.SOUTH);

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
