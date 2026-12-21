import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.*;

// Panel halaman Pantau Progres dengan timer realtime (countdown & overtime '+'), filter, dan rekap per jenis/matkul
public class PanelPantauProgres extends JPanel {

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JadwalDAO jadwalDAO;
    private final Runnable onStatusBerubah;

    private StudyMateTheme.StatusBanner statusBanner;
    private StudyMateTheme.ModernTextField txtCari;
    private JComboBox<String> cmbFilterJenis, cmbFilterStatus;
    private StudyMateTheme.PillBadge badgeTimerStatus, badgeBebanProgres, badgeSisaWaktu;

    private StudyMateTheme.MetricCard cardTotalSesi, cardSesiSelesai, cardBelumSelesai, cardTerlambat;
    private JLabel lblPersenKeseluruhan, lblDetailKeseluruhan, lblTenggatTerdekat, lblSubTimer;
    private StudyMateTheme.ModernProgressBar barKeseluruhan;
    private JPanel panelRekapJenis, panelDaftarMatkul, panelTimerAktif;
    private StudyMateTheme.ModernButton btnResetMatkul;
    private JCheckBox chkTampilkanSelesai;

    private List<SesiBelajar> semuaDataTerbaru = new ArrayList<>();
    private String jamSyncTerakhir = "-";
    private String matkulTerpilih = null;
    private SesiBelajar sesiTerdekat = null;
    private boolean sedangRender = false, halamanAktif = false;

    private final List<KartuTimerSesi> kartuAktifBerjalan = new ArrayList<>();
    private final javax.swing.Timer timerRealtime;

    private static class ProgresMatkul {
        final String namaMatkul;
        int totalSesi, selesai, terlambat, totalDurasi, sisaDurasi;
        double totalBeban;
        final List<String> daftarTopikBelum = new ArrayList<>();

        ProgresMatkul(String namaMatkul) { this.namaMatkul = namaMatkul; }
        double getPersenSelesai() { return totalSesi == 0 ? 0.0 : (selesai * 100.0 / totalSesi); }
    }

    public PanelPantauProgres() { this(null, null); }

    public PanelPantauProgres(JadwalDAO jadwalDAO, Runnable onStatusBerubah) {
        this.jadwalDAO = jadwalDAO;
        this.onStatusBerubah = onStatusBerubah;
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

        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.setAlignmentX(LEFT_ALIGNMENT);
        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Membuka halaman Pantau Progres...");

        // Bar kontrol filter & pencarian
        StudyMateTheme.RoundedPanel controlCard = new StudyMateTheme.RoundedPanel(10, StudyMateTheme.BG_SURFACE, StudyMateTheme.BORDER_SOFT);
        controlCard.setLayout(new BorderLayout(10, 0));
        controlCard.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JPanel filterKiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filterKiri.setOpaque(false);

        txtCari = new StudyMateTheme.ModernTextField(16, "Cari topik atau matkul...");
        txtCari.setPreferredSize(new Dimension(205, 34));
        StudyMateTheme.onTextChange(txtCari, () -> { if (!sedangRender) renderUlangTampilan(); });

        cmbFilterJenis = new JComboBox<>(JenisSesi.semuaKodeDenganSemua());
        StudyMateTheme.styleComboBox(cmbFilterJenis);
        StudyMateTheme.applyJenisSesiComboRenderer(cmbFilterJenis);
        cmbFilterJenis.setPreferredSize(new Dimension(155, 34));
        cmbFilterJenis.addActionListener(e -> { if (!sedangRender) renderUlangTampilan(); });

        cmbFilterStatus = new JComboBox<>(new String[]{"SEMUA", "BERJALAN", "SEGERA", "TERLAMBAT", "SELESAI"});
        StudyMateTheme.styleComboBox(cmbFilterStatus);
        cmbFilterStatus.setPreferredSize(new Dimension(135, 34));
        cmbFilterStatus.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object val, int idx, boolean sel, boolean foc) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, val, idx, sel, foc);
                String v = (val == null) ? "SEMUA" : val.toString();
                l.setText("BERJALAN".equals(v) ? "Berjalan" : "SEGERA".equals(v) ? "Segera (< 2 jam)"
                        : "TERLAMBAT".equals(v) ? "Terlambat" : "SELESAI".equals(v) ? "Selesai" : "Semua Status");
                l.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                return l;
            }
        });
        cmbFilterStatus.addActionListener(e -> { if (!sedangRender) renderUlangTampilan(); });

        filterKiri.add(txtCari);
        filterKiri.add(buatLabelKecil("Jenis:"));
        filterKiri.add(cmbFilterJenis);
        filterKiri.add(buatLabelKecil("Status:"));
        filterKiri.add(cmbFilterStatus);

        JPanel kontrolKanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        kontrolKanan.setOpaque(false);
        badgeTimerStatus = new StudyMateTheme.PillBadge("TIMER SIAP", StudyMateTheme.BG_SUBTLE, StudyMateTheme.TEXT_MUTED);
        StudyMateTheme.ModernButton btnSegarkan = new StudyMateTheme.ModernButton("Segarkan", StudyMateTheme.ButtonVariant.SECONDARY);
        btnSegarkan.setFont(StudyMateTheme.FONT_BADGE);
        btnSegarkan.setMargin(new Insets(6, 12, 6, 12));
        btnSegarkan.addActionListener(e -> segarkanData());
        kontrolKanan.add(badgeTimerStatus);
        kontrolKanan.add(btnSegarkan);

        controlCard.add(filterKiri, BorderLayout.CENTER);
        controlCard.add(kontrolKanan, BorderLayout.EAST);

        // 4 Kartu KPI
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

        // Kartu Progres Keseluruhan + Rekap Jenis Sesi
        StudyMateTheme.RoundedPanel overallCard = buatKartuProgresUtama();

        // Bagian Bawah 2 Kolom
        JPanel bottomGrid = buatGridBawah();

        content.add(statusBanner);
        content.add(Box.createVerticalStrut(10));
        content.add(StudyMateTheme.wrapFitHeight(controlCard));
        content.add(Box.createVerticalStrut(14));
        content.add(gridKpi);
        content.add(Box.createVerticalStrut(14));
        content.add(overallCard);
        content.add(Box.createVerticalStrut(16));
        content.add(bottomGrid);

        JScrollPane sp = new JScrollPane(content);
        StudyMateTheme.stylePageScrollPane(sp);
        add(sp, BorderLayout.CENTER);
    }

    private StudyMateTheme.RoundedPanel buatKartuProgresUtama() {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        JPanel teks = new JPanel();
        teks.setOpaque(false);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        JLabel lblJudul = new JLabel("Progres Penyelesaian Keseluruhan");
        lblJudul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        lblDetailKeseluruhan = new JLabel("0 dari 0 sesi telah diselesaikan");
        lblDetailKeseluruhan.setFont(StudyMateTheme.FONT_CAPTION);
        lblDetailKeseluruhan.setForeground(StudyMateTheme.TEXT_MUTED);
        teks.add(lblJudul);
        teks.add(Box.createVerticalStrut(3));
        teks.add(lblDetailKeseluruhan);

        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        kanan.setOpaque(false);
        badgeSisaWaktu = new StudyMateTheme.PillBadge("Sisa Waktu: 0 menit", StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT);
        badgeBebanProgres = new StudyMateTheme.PillBadge("Beban Selesai: 0.00 / 0.00", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        lblPersenKeseluruhan = new JLabel("0.0%");
        lblPersenKeseluruhan.setFont(StudyMateTheme.FONT_METRIC_VALUE);
        lblPersenKeseluruhan.setForeground(StudyMateTheme.PRIMARY);
        kanan.add(badgeSisaWaktu);
        kanan.add(badgeBebanProgres);
        kanan.add(lblPersenKeseluruhan);
        top.add(teks, BorderLayout.CENTER);
        top.add(kanan, BorderLayout.EAST);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        barKeseluruhan = new StudyMateTheme.ModernProgressBar(0.0, StudyMateTheme.PRIMARY);
        barKeseluruhan.setPreferredSize(new Dimension(200, 15));
        barKeseluruhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 15));
        barKeseluruhan.setAlignmentX(LEFT_ALIGNMENT);
        lblTenggatTerdekat = new JLabel("Tenggat terdekat: -");
        lblTenggatTerdekat.setFont(StudyMateTheme.FONT_CAPTION);
        lblTenggatTerdekat.setForeground(StudyMateTheme.TEXT_SECONDARY);
        lblTenggatTerdekat.setAlignmentX(LEFT_ALIGNMENT);
        center.add(barKeseluruhan);
        center.add(Box.createVerticalStrut(8));
        center.add(lblTenggatTerdekat);

        JPanel rekapWrap = new JPanel(new BorderLayout(0, 6));
        rekapWrap.setOpaque(false);
        rekapWrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudyMateTheme.BORDER_SOFT),
                BorderFactory.createEmptyBorder(10, 0, 0, 0)));
        JLabel lblRekap = new JLabel("Rekap per Jenis Sesi (klik untuk menyaring):");
        lblRekap.setFont(StudyMateTheme.FONT_CAPTION);
        lblRekap.setForeground(StudyMateTheme.TEXT_MUTED);
        panelRekapJenis = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        panelRekapJenis.setOpaque(false);
        rekapWrap.add(lblRekap, BorderLayout.NORTH);
        rekapWrap.add(panelRekapJenis, BorderLayout.CENTER);

        card.add(top, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);
        card.add(rekapWrap, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buatGridBawah() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.setAlignmentX(LEFT_ALIGNMENT);

        // Kiri: Progres per Mata Kuliah
        StudyMateTheme.RoundedPanel cardMatkul = new StudyMateTheme.RoundedPanel();
        cardMatkul.setLayout(new BorderLayout(0, 12));
        cardMatkul.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JPanel hMatkul = new JPanel(new BorderLayout(8, 0));
        hMatkul.setOpaque(false);
        btnResetMatkul = new StudyMateTheme.ModernButton("Semua Matkul", StudyMateTheme.ButtonVariant.CHIP);
        btnResetMatkul.setFont(StudyMateTheme.FONT_BADGE);
        btnResetMatkul.setVisible(false);
        btnResetMatkul.addActionListener(e -> { matkulTerpilih = null; renderUlangTampilan(); });
        hMatkul.add(StudyMateTheme.buatHeaderKartu("Progres Penyelesaian per Mata Kuliah", "Klik kartu matkul untuk menyaring timer di kanan."), BorderLayout.CENTER);
        hMatkul.add(btnResetMatkul, BorderLayout.EAST);

        panelDaftarMatkul = new JPanel();
        panelDaftarMatkul.setOpaque(false);
        panelDaftarMatkul.setLayout(new BoxLayout(panelDaftarMatkul, BoxLayout.Y_AXIS));
        cardMatkul.add(hMatkul, BorderLayout.NORTH);
        cardMatkul.add(panelDaftarMatkul, BorderLayout.CENTER);

        // Kanan: Timer Realtime
        StudyMateTheme.RoundedPanel cardTimer = new StudyMateTheme.RoundedPanel();
        cardTimer.setLayout(new BorderLayout(0, 12));
        cardTimer.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JPanel hTimer = new JPanel(new BorderLayout(8, 4));
        hTimer.setOpaque(false);
        JPanel tTimer = new JPanel();
        tTimer.setOpaque(false);
        tTimer.setLayout(new BoxLayout(tTimer, BoxLayout.Y_AXIS));
        JLabel lJT = new JLabel("Timer Realtime Tenggat & Overtime");
        lJT.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lJT.setForeground(StudyMateTheme.TEXT_PRIMARY);
        lblSubTimer = new JLabel("Hitung mundur aktif per detik; awalan '+' menandakan lewat tenggat.");
        lblSubTimer.setFont(StudyMateTheme.FONT_CAPTION);
        lblSubTimer.setForeground(StudyMateTheme.TEXT_MUTED);
        tTimer.add(lJT);
        tTimer.add(Box.createVerticalStrut(3));
        tTimer.add(lblSubTimer);

        chkTampilkanSelesai = new JCheckBox("Tampilkan selesai", true);
        chkTampilkanSelesai.setOpaque(false);
        chkTampilkanSelesai.setFont(StudyMateTheme.FONT_CAPTION);
        chkTampilkanSelesai.setForeground(StudyMateTheme.TEXT_SECONDARY);
        chkTampilkanSelesai.setFocusPainted(false);
        chkTampilkanSelesai.addActionListener(e -> renderUlangTampilan());
        hTimer.add(tTimer, BorderLayout.CENTER);
        hTimer.add(chkTampilkanSelesai, BorderLayout.EAST);

        panelTimerAktif = new JPanel();
        panelTimerAktif.setOpaque(false);
        panelTimerAktif.setLayout(new BoxLayout(panelTimerAktif, BoxLayout.Y_AXIS));
        cardTimer.add(hTimer, BorderLayout.NORTH);
        cardTimer.add(panelTimerAktif, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0; gbc.fill = GridBagConstraints.BOTH; gbc.anchor = GridBagConstraints.NORTHWEST; gbc.weighty = 1.0;
        gbc.gridx = 0; gbc.weightx = 0.46; gbc.insets = new Insets(0, 0, 0, 16);
        grid.add(cardMatkul, gbc);
        gbc.gridx = 1; gbc.weightx = 0.54; gbc.insets = new Insets(0, 0, 0, 0);
        grid.add(cardTimer, gbc);
        return grid;
    }

    private JLabel buatLabelKecil(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(StudyMateTheme.FONT_LABEL);
        l.setForeground(StudyMateTheme.TEXT_SECONDARY);
        return l;
    }

    private void segarkanData() {
        if (onStatusBerubah != null) {
            tampilkanSedangMemuat();
            onStatusBerubah.run();
        } else {
            jamSyncTerakhir = LocalTime.now().format(FORMAT_JAM);
            renderUlangTampilan();
        }
    }

    // === SIKLUS HIDUP SWING TIMER ===

    private void jalankanDiEDT(Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) r.run(); else SwingUtilities.invokeLater(r);
    }

    public void setHalamanAktif(boolean aktif) {
        jalankanDiEDT(() -> {
            this.halamanAktif = aktif;
            if (aktif) evaluasiStatusTimer(); else hentikanTimerRealtime();
        });
    }

    public void mulaiTimerRealtime() { setHalamanAktif(true); }

    public void hentikanTimerRealtime() {
        jalankanDiEDT(() -> {
            if (timerRealtime.isRunning()) timerRealtime.stop();
            perbaruiBadgeStatusTimer();
        });
    }

    public void bersihkanSumberDaya() {
        jalankanDiEDT(() -> {
            halamanAktif = false;
            if (timerRealtime.isRunning()) timerRealtime.stop();
            kartuAktifBerjalan.clear();
            perbaruiBadgeStatusTimer();
        });
    }

    public boolean isTimerRealtimeBerjalan() { return timerRealtime.isRunning(); }

    @Override
    public void removeNotify() {
        if (timerRealtime.isRunning()) timerRealtime.stop();
        super.removeNotify();
    }

    private void evaluasiStatusTimer() {
        if (halamanAktif && !kartuAktifBerjalan.isEmpty()) {
            if (!timerRealtime.isRunning()) timerRealtime.start();
            onTickRealtime();
        } else if (timerRealtime.isRunning()) {
            timerRealtime.stop();
        }
        perbaruiBadgeStatusTimer();
    }

    private void onTickRealtime() {
        if (!halamanAktif || kartuAktifBerjalan.isEmpty()) {
            if (timerRealtime.isRunning()) timerRealtime.stop();
            perbaruiBadgeStatusTimer();
            return;
        }
        LocalDateTime sekarang = LocalDateTime.now();
        boolean adaTransisi = false;
        for (KartuTimerSesi kartu : kartuAktifBerjalan) {
            if (kartu.perbaruiTampilanWaktu(sekarang)) adaTransisi = true;
        }
        if (sesiTerdekat != null) perbaruiTeksTenggatTerdekat(sekarang, 1);
        perbaruiBadgeStatusTimer();
        if (adaTransisi) renderUlangTampilan();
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

    // === RENDER DATA ===

    public void tampilkanSedangMemuat() {
        SwingUtilities.invokeLater(() ->
                statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Menyinkronkan data progres belajar dari database..."));
    }

    public void tampilkanError(String pesanError) {
        SwingUtilities.invokeLater(() ->
                statusBanner.showMessage(StudyMateTheme.BannerType.ERROR, pesanError));
    }

    public void tampilkanDataProgres(List<SesiBelajar> daftarSesi) {
        SwingUtilities.invokeLater(() -> {
            this.semuaDataTerbaru = (daftarSesi != null) ? new ArrayList<>(daftarSesi) : new ArrayList<>();
            this.jamSyncTerakhir = LocalTime.now().format(FORMAT_JAM);
            renderUlangTampilan();
        });
    }

    private void renderUlangTampilan() {
        sedangRender = true;
        try {
            LocalDateTime sekarang = LocalDateTime.now();
            String filterJenis = cmbFilterJenis.getSelectedItem() == null ? "SEMUA" : cmbFilterJenis.getSelectedItem().toString();
            String filterStatus = cmbFilterStatus.getSelectedItem() == null ? "SEMUA" : cmbFilterStatus.getSelectedItem().toString();
            String keyword = txtCari.getText() == null ? "" : txtCari.getText().trim().toLowerCase();

            // Rekap per jenis sesi
            Map<JenisSesi, int[]> rekapJenis = new LinkedHashMap<>();
            for (JenisSesi js : JenisSesi.values()) rekapJenis.put(js, new int[3]);
            for (SesiBelajar s : semuaDataTerbaru) {
                int[] st = rekapJenis.get(s.getJenisSesiEnum());
                st[0]++;
                if (s.isSelesai()) st[1]++; else if (s.isTerlambat(sekarang)) st[2]++;
            }
            bangunStripRekapJenis(rekapJenis, filterJenis);

            // Saring data
            List<SesiBelajar> data = new ArrayList<>();
            for (SesiBelajar s : semuaDataTerbaru) {
                if (!"SEMUA".equalsIgnoreCase(filterJenis) && !s.getJenisSesiEnum().getKode().equalsIgnoreCase(filterJenis)) continue;
                if (!keyword.isEmpty() && !s.getTopik().toLowerCase().contains(keyword) && !s.getMataKuliah().toLowerCase().contains(keyword)) continue;
                if (!"SEMUA".equalsIgnoreCase(filterStatus)) {
                    String stW = WaktuTenggatUtil.evaluasi(s, sekarang).getStatusWaktu();
                    if ("SELESAI".equals(filterStatus) && !s.isSelesai()) continue;
                    if ("TERLAMBAT".equals(filterStatus) && !WaktuTenggatUtil.StatusWaktu.TERLAMBAT.equals(stW)) continue;
                    if ("SEGERA".equals(filterStatus) && !WaktuTenggatUtil.StatusWaktu.SEGERA.equals(stW)) continue;
                    if ("BERJALAN".equals(filterStatus) && !WaktuTenggatUtil.StatusWaktu.TERJADWAL.equals(stW)) continue;
                }
                data.add(s);
            }

            if (matkulTerpilih != null && data.stream().noneMatch(s -> s.getMataKuliah().equalsIgnoreCase(matkulTerpilih))) {
                matkulTerpilih = null;
            }
            btnResetMatkul.setVisible(matkulTerpilih != null);

            int totalSesi = data.size(), jSelesai = 0, jTelat = 0, jJalan = 0, sisaMenit = 0;
            double totalBeban = 0.0, bebanSelesai = 0.0;
            Map<String, ProgresMatkul> petaMatkul = new LinkedHashMap<>();
            List<SesiBelajar> belumSemua = new ArrayList<>(), belumTimer = new ArrayList<>(), selesaiList = new ArrayList<>();

            for (SesiBelajar s : data) {
                DapatDipantau p = s;
                double beban = s.hitungBebanBelajar();
                totalBeban += beban;
                ProgresMatkul pm = petaMatkul.computeIfAbsent(s.getMataKuliah(), ProgresMatkul::new);
                pm.totalSesi++;
                pm.totalDurasi += s.getDurasiMenit();
                pm.totalBeban += beban;
                boolean cocokMatkul = (matkulTerpilih == null || s.getMataKuliah().equalsIgnoreCase(matkulTerpilih));

                if (p.isSelesai()) {
                    jSelesai++; bebanSelesai += beban; pm.selesai++;
                    if (cocokMatkul) selesaiList.add(s);
                } else {
                    belumSemua.add(s); sisaMenit += s.getDurasiMenit();
                    pm.sisaDurasi += s.getDurasiMenit();
                    pm.daftarTopikBelum.add(s.getTopik());
                    if (s.isTerlambat(sekarang)) { jTelat++; pm.terlambat++; } else { jJalan++; }
                    if (cocokMatkul) belumTimer.add(s);
                }
            }

            double persen = (totalSesi == 0) ? 0.0 : (jSelesai * 100.0 / totalSesi);
            Color warna = (totalSesi == 0) ? StudyMateTheme.TEXT_MUTED : StudyMateTheme.colorForProgress(persen);

            cardTotalSesi.setMetric(String.valueOf(totalSesi), petaMatkul.size() + " mata kuliah"
                    + ("SEMUA".equals(filterJenis) ? "" : " • " + StudyMateTheme.formatNamaJenisSesi(filterJenis)));
            cardSesiSelesai.setMetric(String.valueOf(jSelesai), String.format("%.1f%% dari sesi tampil", persen));
            cardBelumSelesai.setMetric(String.valueOf(jJalan), jJalan == 0 ? "Tidak ada sesi menunggu" : "Countdown realtime aktif");
            cardTerlambat.setMetric(String.valueOf(jTelat), jTelat == 0 ? "Semua jadwal terkendali" : "Overtime (+) belum selesai");
            cardTerlambat.setAccentColor(jTelat == 0 ? StudyMateTheme.SUCCESS : StudyMateTheme.DANGER);

            lblPersenKeseluruhan.setText(String.format("%.1f%%", persen));
            lblPersenKeseluruhan.setForeground(warna);
            lblDetailKeseluruhan.setText(jSelesai + " dari " + totalSesi + " sesi selesai  |  " + jJalan + " berjalan  |  " + jTelat + " terlambat");
            barKeseluruhan.setProgress(persen, warna);
            badgeSisaWaktu.setText("Sisa Waktu: " + StudyMateTheme.formatDurasiJamMenit(sisaMenit));
            badgeBebanProgres.setText(String.format("Beban Selesai: %.2f / %.2f", bebanSelesai, totalBeban));

            sesiTerdekat = belumSemua.isEmpty() ? null : Collections.min(belumSemua,
                    Comparator.comparing(SesiBelajar::getTenggatWaktu).thenComparingInt(SesiBelajar::getIdSesi));
            perbaruiTeksTenggatTerdekat(sekarang, totalSesi);

            // Daftar per matkul
            panelDaftarMatkul.removeAll();
            if (petaMatkul.isEmpty()) {
                panelDaftarMatkul.add(StudyMateTheme.buatEmptyState("Belum ada sesi belajar.", "Tambahkan sesi atau ubah filter."));
            } else {
                List<ProgresMatkul> urut = new ArrayList<>(petaMatkul.values());
                urut.sort(Comparator.comparingDouble(ProgresMatkul::getPersenSelesai).reversed()
                        .thenComparing(Comparator.comparingInt((ProgresMatkul p) -> p.totalSesi).reversed())
                        .thenComparing(p -> p.namaMatkul));
                for (int i = 0; i < urut.size(); i++) {
                    panelDaftarMatkul.add(buatItemProgresMatkul(urut.get(i)));
                    if (i < urut.size() - 1) panelDaftarMatkul.add(Box.createVerticalStrut(10));
                }
            }
            panelDaftarMatkul.revalidate();
            panelDaftarMatkul.repaint();

            // Daftar kartu timer
            panelTimerAktif.removeAll();
            kartuAktifBerjalan.clear();
            if (totalSesi == 0) {
                lblSubTimer.setText("Belum ada sesi untuk dipantau.");
                panelTimerAktif.add(StudyMateTheme.buatEmptyState("Belum ada jadwal aktif.", "Tambahkan sesi untuk melihat timer realtime."));
            } else {
                belumTimer.sort(Comparator.comparing((SesiBelajar s) -> s.isTerlambat(sekarang)).reversed()
                        .thenComparing(SesiBelajar::getTenggatWaktu).thenComparingInt(SesiBelajar::getIdSesi));
                lblSubTimer.setText(belumTimer.size() + " sesi berjalan" + (matkulTerpilih != null ? " [" + matkulTerpilih + "]" : "")
                        + "  •  " + selesaiList.size() + " sesi selesai");
                if (belumTimer.isEmpty()) {
                    panelTimerAktif.add(StudyMateTheme.buatEmptyState("Tidak ada sesi berjalan.", "Semua sesi selesai atau terfilter."));
                } else {
                    for (int i = 0; i < belumTimer.size(); i++) {
                        KartuTimerSesi k = new KartuTimerSesi(belumTimer.get(i), sekarang);
                        kartuAktifBerjalan.add(k);
                        panelTimerAktif.add(k);
                        if (i < belumTimer.size() - 1) panelTimerAktif.add(Box.createVerticalStrut(10));
                    }
                }
                if (chkTampilkanSelesai.isSelected() && !selesaiList.isEmpty()) {
                    panelTimerAktif.add(Box.createVerticalStrut(14));
                    JLabel div = new JLabel("Sesi Selesai — Timer Dihentikan (" + selesaiList.size() + ")");
                    div.setFont(StudyMateTheme.FONT_LABEL);
                    div.setForeground(StudyMateTheme.SUCCESS_TEXT);
                    div.setAlignmentX(LEFT_ALIGNMENT);
                    panelTimerAktif.add(div);
                    panelTimerAktif.add(Box.createVerticalStrut(6));
                    selesaiList.sort(Comparator.comparing(SesiBelajar::getTenggatWaktu).reversed());
                    for (int i = 0; i < selesaiList.size(); i++) {
                        panelTimerAktif.add(new KartuTimerSesi(selesaiList.get(i), sekarang));
                        if (i < selesaiList.size() - 1) panelTimerAktif.add(Box.createVerticalStrut(8));
                    }
                }
            }
            panelTimerAktif.revalidate();
            panelTimerAktif.repaint();
            evaluasiStatusTimer();

            if (semuaDataTerbaru.isEmpty()) {
                statusBanner.showMessage(StudyMateTheme.BannerType.WARNING, "Database belum memiliki data sesi (sync " + jamSyncTerakhir + ").");
            } else if (totalSesi == 0) {
                statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Tidak ada sesi cocok dengan filter (sync " + jamSyncTerakhir + ").");
            } else {
                statusBanner.showMessage(StudyMateTheme.BannerType.SUCCESS,
                        "Memantau " + totalSesi + " sesi (" + belumSemua.size() + " timer aktif, " + jTelat + " overtime)"
                        + (matkulTerpilih != null ? " • Filter: " + matkulTerpilih : "") + " • Sync " + jamSyncTerakhir);
            }
            revalidate();
            repaint();
        } finally {
            sedangRender = false;
        }
    }

    private void perbaruiTeksTenggatTerdekat(LocalDateTime sekarang, int totalSesi) {
        if (sesiTerdekat == null) {
            lblTenggatTerdekat.setText(totalSesi == 0 ? "Tenggat terdekat: belum ada sesi." : "Tenggat terdekat: semua sesi selesai!");
            lblTenggatTerdekat.setForeground(totalSesi == 0 ? StudyMateTheme.TEXT_MUTED : StudyMateTheme.SUCCESS_TEXT);
            return;
        }
        WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasi(sesiTerdekat, sekarang);
        lblTenggatTerdekat.setText((info.isOvertime() ? "Paling mendesak (Overtime): " : "Tenggat terdekat: ")
                + sesiTerdekat.getTopik() + " (" + sesiTerdekat.getMataKuliah() + ") • "
                + sesiTerdekat.getTenggatWaktu().format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS) + " [" + info.getTeksTimer() + "]");
        lblTenggatTerdekat.setForeground(info.isOvertime() ? StudyMateTheme.DANGER_TEXT : StudyMateTheme.TEXT_SECONDARY);
    }

    private void bangunStripRekapJenis(Map<JenisSesi, int[]> rekap, String filterAktif) {
        panelRekapJenis.removeAll();
        StudyMateTheme.ModernButton chipAll = new StudyMateTheme.ModernButton("Semua (" + semuaDataTerbaru.size() + ")", StudyMateTheme.ButtonVariant.CHIP);
        chipAll.setSelectedChip("SEMUA".equalsIgnoreCase(filterAktif));
        chipAll.addActionListener(e -> cmbFilterJenis.setSelectedItem("SEMUA"));
        panelRekapJenis.add(chipAll);

        for (JenisSesi js : JenisSesi.values()) {
            int[] st = rekap.get(js);
            String teks = js.getLabelTampil() + ": " + st[1] + "/" + st[0] + (st[2] > 0 ? " (" + st[2] + " telat)" : "");
            StudyMateTheme.ModernButton chip = new StudyMateTheme.ModernButton(teks, StudyMateTheme.ButtonVariant.CHIP);
            chip.setIcon(new StudyMateTheme.DotIcon(StudyMateTheme.colorForJenisSesi(js.getKode()), 8));
            chip.setIconTextGap(6);
            chip.setSelectedChip(js.getKode().equalsIgnoreCase(filterAktif));
            chip.addActionListener(e -> cmbFilterJenis.setSelectedItem(
                    js.getKode().equalsIgnoreCase((String) cmbFilterJenis.getSelectedItem()) ? "SEMUA" : js.getKode()));
            panelRekapJenis.add(chip);
        }
        panelRekapJenis.revalidate();
        panelRekapJenis.repaint();
    }

    private JPanel buatItemProgresMatkul(ProgresMatkul pm) {
        boolean terpilih = pm.namaMatkul.equalsIgnoreCase(matkulTerpilih);
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel(10,
                terpilih ? StudyMateTheme.PRIMARY_SOFT : StudyMateTheme.BG_SUBTLE,
                terpilih ? StudyMateTheme.PRIMARY : StudyMateTheme.BORDER_SOFT);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 98));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { if (!terpilih) card.setBorderColor(StudyMateTheme.BORDER_HOVER); }
            @Override public void mouseExited(MouseEvent e) { if (!terpilih) card.setBorderColor(StudyMateTheme.BORDER_SOFT); }
            @Override public void mouseClicked(MouseEvent e) {
                matkulTerpilih = terpilih ? null : pm.namaMatkul;
                renderUlangTampilan();
            }
        });

        double persen = pm.getPersenSelesai();
        Color barColor = StudyMateTheme.colorForProgress(persen);

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        top.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lblNama = new JLabel(pm.namaMatkul + (terpilih ? " (Dipilih)" : ""));
        lblNama.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblNama.setForeground(terpilih ? StudyMateTheme.PRIMARY : StudyMateTheme.TEXT_PRIMARY);

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        badges.setOpaque(false);
        if (pm.terlambat > 0) badges.add(new StudyMateTheme.PillBadge(pm.terlambat + " OVERTIME", StudyMateTheme.DANGER_SOFT, StudyMateTheme.DANGER_TEXT));
        badges.add(new StudyMateTheme.PillBadge(pm.selesai + " / " + pm.totalSesi + " sesi", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY));
        JLabel lblP = new JLabel(String.format("%.0f%%", persen));
        lblP.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblP.setForeground(barColor);
        badges.add(lblP);
        top.add(lblNama, BorderLayout.CENTER);
        top.add(badges, BorderLayout.EAST);

        StudyMateTheme.ModernProgressBar bar = new StudyMateTheme.ModernProgressBar(persen, barColor);
        bar.setPreferredSize(new Dimension(180, 10));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        bar.setAlignmentX(LEFT_ALIGNMENT);

        String info = "Durasi: " + StudyMateTheme.formatDurasiJamMenit(pm.totalDurasi)
                + " (Sisa " + StudyMateTheme.formatDurasiJamMenit(pm.sisaDurasi) + ")  |  Beban: " + String.format("%.2f", pm.totalBeban)
                + (pm.daftarTopikBelum.isEmpty() ? "  |  Semua topik tuntas"
                        : "  |  Sisa: " + StudyMateTheme.potongTeks(pm.daftarTopikBelum.get(0), 30));
        JLabel lblBawah = new JLabel(info);
        lblBawah.setFont(StudyMateTheme.FONT_CAPTION);
        lblBawah.setForeground(StudyMateTheme.TEXT_MUTED);
        lblBawah.setAlignmentX(LEFT_ALIGNMENT);

        card.add(top);
        card.add(Box.createVerticalStrut(8));
        card.add(bar);
        card.add(Box.createVerticalStrut(8));
        card.add(lblBawah);
        return card;
    }

    private void ubahStatusSesiCepat(SesiBelajar sesi, boolean jadiSelesai, StudyMateTheme.ModernButton tombol) {
        if (jadwalDAO == null || sesi == null) return;
        tombol.setEnabled(false);
        tombol.setText("Menyimpan...");
        if (jadiSelesai) sesi.tandaiSelesai(); else sesi.tandaiBelumSelesai();

        new Thread(new SimpanSesiRunnable(
                jadwalDAO, SimpanSesiRunnable.ModeAksi.UBAH_STATUS, sesi.getIdSesi(), sesi.getStatus(),
                pesan -> SwingUtilities.invokeLater(() -> {
                    renderUlangTampilan();
                    statusBanner.showMessage(StudyMateTheme.BannerType.SUCCESS,
                            jadiSelesai ? "Sesi \"" + sesi.getTopik() + "\" ditandai SELESAI."
                                    : "Sesi \"" + sesi.getTopik() + "\" dibuka kembali.");
                    if (onStatusBerubah != null) onStatusBerubah.run();
                }),
                err -> SwingUtilities.invokeLater(() -> {
                    if (jadiSelesai) sesi.tandaiBelumSelesai(); else sesi.tandaiSelesai();
                    tombol.setEnabled(true);
                    tombol.setText(jadiSelesai ? "Tandai Selesai" : "Buka Lagi");
                    tampilkanError(err);
                })
        )).start();
    }

    private void tampilkanDetailSesi(SesiBelajar sesi) {
        if (sesi == null) return;
        WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasi(sesi, LocalDateTime.now());
        String cat = (sesi.getCatatanKhusus() == null || sesi.getCatatanKhusus().isEmpty()) ? "-" : sesi.getCatatanKhusus();
        String isi = "Mata Kuliah   : " + sesi.getMataKuliah() + "\nTopik         : " + sesi.getTopik()
                + "\nJenis Sesi    : " + sesi.getJenisSesiEnum().getLabelTampil()
                + "\nTenggat       : " + sesi.getTenggatWaktu().format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS)
                + "\nDurasi        : " + StudyMateTheme.formatDurasiJamMenit(sesi.getDurasiMenit())
                + "\nBeban Belajar : " + String.format("%.2f", sesi.hitungBebanBelajar())
                + "\nStatus        : " + sesi.getRingkasanStatus() + " (" + info.getTeksTimer() + ")"
                + "\nDetail Khusus : " + sesi.getLabelDetailKhusus() + "\nCatatan       : " + cat;
        JOptionPane.showMessageDialog(this, isi, "Detail Sesi Belajar", JOptionPane.INFORMATION_MESSAGE);
    }

    private class KartuTimerSesi extends StudyMateTheme.RoundedPanel {
        private final SesiBelajar sesi;
        private final JPanel garisStatus;
        private final StudyMateTheme.PillBadge badgeStatusWaktu;
        private final JLabel lblTimer, lblKetTimer, lblMeta;
        private boolean terakhirOvertime;

        KartuTimerSesi(SesiBelajar sesi, LocalDateTime waktuAwal) {
            super(12, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
            this.sesi = sesi;
            this.terakhirOvertime = sesi.isTerlambat(waktuAwal);
            setLayout(new BorderLayout(10, 0));
            setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 14));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 128));

            garisStatus = new JPanel();
            garisStatus.setPreferredSize(new Dimension(4, 80));
            add(garisStatus, BorderLayout.WEST);

            JPanel isi = new JPanel(new BorderLayout(0, 8));
            isi.setOpaque(false);

            JPanel top = new JPanel(new BorderLayout(8, 0));
            top.setOpaque(false);
            JLabel lblTopik = new JLabel(sesi.getTopik());
            lblTopik.setFont(StudyMateTheme.FONT_BODY_BOLD);
            lblTopik.setForeground(StudyMateTheme.TEXT_PRIMARY);

            JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            badges.setOpaque(false);
            JenisSesi js = sesi.getJenisSesiEnum();
            badges.add(new StudyMateTheme.PillBadge(js.getLabelTampil().toUpperCase(),
                    StudyMateTheme.softColorForJenisSesi(js.getKode()), StudyMateTheme.textColorForJenisSesi(js.getKode())));
            badgeStatusWaktu = new StudyMateTheme.PillBadge("BERJALAN", StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT);
            badges.add(badgeStatusWaktu);
            top.add(lblTopik, BorderLayout.CENTER);
            top.add(badges, BorderLayout.EAST);

            lblMeta = new JLabel(sesi.getMataKuliah() + "  •  Tenggat: "
                    + sesi.getTenggatWaktu().format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS) + "  •  " + sesi.getDurasiMenit() + " mnt");
            lblMeta.setFont(StudyMateTheme.FONT_CAPTION);

            JPanel bottom = new JPanel(new BorderLayout(10, 0));
            bottom.setOpaque(false);
            JPanel tBlock = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            tBlock.setOpaque(false);
            lblTimer = new JLabel("--:--:--");
            lblKetTimer = new JLabel("");
            lblKetTimer.setFont(StudyMateTheme.FONT_CAPTION);
            tBlock.add(lblTimer);
            tBlock.add(lblKetTimer);

            JPanel aBlock = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            aBlock.setOpaque(false);
            StudyMateTheme.ModernButton btnDetail = new StudyMateTheme.ModernButton("Detail", StudyMateTheme.ButtonVariant.SECONDARY);
            btnDetail.setFont(StudyMateTheme.FONT_BADGE);
            btnDetail.setMargin(new Insets(5, 10, 5, 10));
            btnDetail.addActionListener(e -> tampilkanDetailSesi(sesi));
            aBlock.add(btnDetail);

            if (jadwalDAO != null) {
                boolean selesai = sesi.isSelesai();
                StudyMateTheme.ModernButton btnAksi = new StudyMateTheme.ModernButton(
                        selesai ? "Buka Lagi" : "Tandai Selesai",
                        selesai ? StudyMateTheme.ButtonVariant.CHIP : StudyMateTheme.ButtonVariant.SUCCESS);
                btnAksi.setFont(StudyMateTheme.FONT_BADGE);
                btnAksi.setMargin(new Insets(5, 10, 5, 10));
                btnAksi.addActionListener(e -> ubahStatusSesiCepat(sesi, !selesai, btnAksi));
                aBlock.add(btnAksi);
            }

            bottom.add(tBlock, BorderLayout.CENTER);
            bottom.add(aBlock, BorderLayout.EAST);
            isi.add(top, BorderLayout.NORTH);
            isi.add(lblMeta, BorderLayout.CENTER);
            isi.add(bottom, BorderLayout.SOUTH);
            add(isi, BorderLayout.CENTER);
            terapkanInfoWaktu(WaktuTenggatUtil.evaluasi(sesi, waktuAwal));
        }

        boolean perbaruiTampilanWaktu(LocalDateTime sekarang) {
            if (sesi.isSelesai()) return false;
            WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasi(sesi, sekarang);
            terapkanInfoWaktu(info);
            boolean sekarangOver = info.isOvertime();
            boolean transisi = (sekarangOver != terakhirOvertime);
            terakhirOvertime = sekarangOver;
            return transisi;
        }

        private void terapkanInfoWaktu(WaktuTenggatUtil.InfoWaktu info) {
            String st = info.getStatusWaktu();
            if (WaktuTenggatUtil.StatusWaktu.SELESAI.equals(st)) {
                aturGaya(StudyMateTheme.SUCCESS_SOFT, new Color(167, 243, 208), StudyMateTheme.SUCCESS,
                        "SELESAI", StudyMateTheme.SUCCESS, Color.WHITE, StudyMateTheme.FONT_TIMER_SMALL,
                        "SELESAI", StudyMateTheme.SUCCESS_TEXT, "Timer dihentikan (tuntas)", StudyMateTheme.SUCCESS_TEXT, StudyMateTheme.TEXT_SECONDARY);
            } else if (WaktuTenggatUtil.StatusWaktu.TERLAMBAT.equals(st)) {
                aturGaya(StudyMateTheme.DANGER_SOFT, new Color(252, 165, 165), StudyMateTheme.DANGER,
                        "TERLAMBAT", StudyMateTheme.DANGER, Color.WHITE, StudyMateTheme.FONT_TIMER,
                        info.getTeksTimer(), StudyMateTheme.DANGER, "Overtime (melewati tenggat)", StudyMateTheme.DANGER_TEXT, StudyMateTheme.DANGER_TEXT);
            } else if (WaktuTenggatUtil.StatusWaktu.SEGERA.equals(st)) {
                aturGaya(StudyMateTheme.WARNING_SOFT, new Color(252, 211, 77), StudyMateTheme.WARNING,
                        "SEGERA", StudyMateTheme.WARNING, Color.WHITE, StudyMateTheme.FONT_TIMER,
                        info.getTeksTimer(), StudyMateTheme.WARNING_TEXT, "Sisa waktu (mendekati tenggat)", StudyMateTheme.WARNING_TEXT, StudyMateTheme.TEXT_SECONDARY);
            } else {
                aturGaya(StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT, StudyMateTheme.PRIMARY,
                        "BERJALAN", StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT, StudyMateTheme.FONT_TIMER,
                        info.getTeksTimer(), StudyMateTheme.PRIMARY, "Sisa waktu hingga tenggat", StudyMateTheme.TEXT_MUTED, StudyMateTheme.TEXT_SECONDARY);
            }
            repaint();
        }

        private void aturGaya(Color bg, Color border, Color garis, String bTxt, Color bBg, Color bFg,
                              Font fTimer, String tTxt, Color tFg, String kTxt, Color kFg, Color mFg) {
            setBackground(bg); setBorderColor(border); garisStatus.setBackground(garis);
            badgeStatusWaktu.setText(bTxt); badgeStatusWaktu.setBadgeColors(bBg, bFg);
            lblTimer.setFont(fTimer); lblTimer.setText(tTxt); lblTimer.setForeground(tFg);
            lblKetTimer.setText(kTxt); lblKetTimer.setForeground(kFg); lblMeta.setForeground(mFg);
        }
    }
}
