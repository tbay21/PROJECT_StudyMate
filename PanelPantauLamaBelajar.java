import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.*;

// Panel halaman Pantau Lama Belajar: cakupan filter chip, KPI durasi, grafik & tabel per matkul, wawasan & sorotan
public class PanelPantauLamaBelajar extends JPanel {

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String URUT_DURASI = "DURASI";
    private static final String URUT_SESI = "SESI";
    private static final String URUT_NAMA = "NAMA";
    private static final String[] DAFTAR_URUT = {URUT_DURASI, URUT_SESI, URUT_NAMA};
    private static final String[] LABEL_URUT = {"Durasi Terbesar", "Jumlah Sesi", "Nama A-Z"};

    private StudyMateTheme.StatusBanner statusBanner;
    private StudyMateTheme.PillBadge badgeSinkron, badgeCakupan, badgeJumlahMatkul;
    private StudyMateTheme.ModernButton btnSegarkan, btnLepasSorotan;
    private final Map<String, StudyMateTheme.ModernButton> chipCakupan = new LinkedHashMap<>();
    private final Map<String, StudyMateTheme.ModernButton> chipUrut = new LinkedHashMap<>();
    private StudyMateTheme.ModernTextField txtCariMatkul;
    private JLabel lblJumlahTampil;

    private StudyMateTheme.MetricCard cardTotalDurasi, cardDurasiSelesai, cardDurasiBelum, cardRataDanBeban;
    private StudyMateTheme.HorizontalBarChartPanel chartJenisSesi, chartStatusSesi, chartDurasiMatkul;
    private JTable tableDurasiMatkul;
    private DefaultTableModel modelDurasiMatkul;

    private StudyMateTheme.ModernProgressBar barRealisasi, barSorotan;
    private JLabel lblRealisasiPersen, lblRealisasiCaption, lblSorotanCaption, lblSorotanNama, lblSorotanDetail, lblSorotanPersen;
    private JLabel lblInfoJenisDominan, lblInfoMatkulTeratas, lblInfoJumlahMatkul, lblInfoTerlambat, lblInfoRataBeban;

    private List<SesiBelajar> semuaDataTerbaru = new ArrayList<>();
    private List<AkumulasiMatkul> matkulTampil = new ArrayList<>();
    private String jamSyncTerakhir = "-", cakupanAktif = "SEMUA", urutAktif = URUT_DURASI, matkulTerpilih = null, ringkasanTerakhir = "";
    private int totalMenitFilterTerakhir = 0;
    private boolean sedangRender = false;
    private Runnable aksiSegarkan;

    private static class AkumulasiMatkul {
        final String namaMatkul;
        int jumlahSesi, menitSelesai, menitBelum, totalMenit;
        double totalBeban;
        AkumulasiMatkul(String namaMatkul) { this.namaMatkul = namaMatkul; }
    }

    private static class AkumulasiJenis {
        int menit, jumlahSesi;
        double beban;
    }

    public PanelPantauLamaBelajar() {
        initKomponen();
        perbaruiHighlightChip();
        perbaruiSorotan();
    }

    public void setAksiSegarkan(Runnable aksi) { this.aksiSegarkan = aksi; }

    private void initKomponen() {
        setLayout(new BorderLayout());
        setBackground(StudyMateTheme.BG_CANVAS);

        StudyMateTheme.ScrollablePanel content = new StudyMateTheme.ScrollablePanel();
        content.setBackground(StudyMateTheme.BG_CANVAS);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));

        content.add(StudyMateTheme.wrapFitHeight(buatKartuHeader()));
        content.add(Box.createVerticalStrut(14));
        content.add(buatGridKpi());
        content.add(Box.createVerticalStrut(16));
        content.add(StudyMateTheme.wrapFitHeight(buatAreaUtama()));

        JScrollPane sp = new JScrollPane(content);
        StudyMateTheme.stylePageScrollPane(sp);
        add(sp, BorderLayout.CENTER);
    }

    private JPanel buatKartuHeader() {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel headArea = new JPanel();
        headArea.setOpaque(false);
        headArea.setLayout(new BoxLayout(headArea, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(LEFT_ALIGNMENT);
        badgeSinkron = new StudyMateTheme.PillBadge("BELUM SINKRON", StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
        StudyMateTheme.ModernButton btnSalin = new StudyMateTheme.ModernButton("Salin Ringkasan", StudyMateTheme.ButtonVariant.SECONDARY);
        btnSegarkan = new StudyMateTheme.ModernButton("Segarkan", StudyMateTheme.ButtonVariant.PRIMARY);
        btnSalin.addActionListener(e -> salinRingkasan());
        btnSegarkan.addActionListener(e -> prosesSegarkan());

        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        aksi.setOpaque(false);
        aksi.add(badgeSinkron);
        aksi.add(btnSalin);
        aksi.add(btnSegarkan);
        titleRow.add(StudyMateTheme.buatHeaderKartu("Pantau Akumulasi Lama Belajar",
                "Pantau total menit belajar per jenis sesi, status, dan mata kuliah secara terukur."), BorderLayout.CENTER);
        titleRow.add(aksi, BorderLayout.EAST);

        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.setAlignmentX(LEFT_ALIGNMENT);
        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Membuka halaman Pantau Lama Belajar...");
        headArea.add(titleRow);
        headArea.add(Box.createVerticalStrut(12));
        headArea.add(statusBanner);

        StudyMateTheme.RoundedPanel toolbar = new StudyMateTheme.RoundedPanel(12, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
        toolbar.setLayout(new BorderLayout(12, 0));
        toolbar.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));

        JPanel kiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        kiri.setOpaque(false);
        JLabel lblC = new JLabel("Cakupan Data:");
        lblC.setFont(StudyMateTheme.FONT_LABEL);
        lblC.setForeground(StudyMateTheme.TEXT_SECONDARY);
        kiri.add(lblC);
        kiri.add(buatChipCakupan("SEMUA", "Semua"));
        kiri.add(buatChipCakupan("SELESAI", "Selesai"));
        kiri.add(buatChipCakupan("BELUM", "Belum"));

        badgeCakupan = new StudyMateTheme.PillBadge("CAKUPAN: SEMUA", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        toolbar.add(kiri, BorderLayout.CENTER);
        toolbar.add(badgeCakupan, BorderLayout.EAST);

        card.add(headArea, BorderLayout.NORTH);
        card.add(toolbar, BorderLayout.CENTER);
        return card;
    }

    private StudyMateTheme.ModernButton buatChipCakupan(String kode, String teks) {
        StudyMateTheme.ModernButton chip = new StudyMateTheme.ModernButton(teks, StudyMateTheme.ButtonVariant.CHIP);
        chip.addActionListener(e -> { cakupanAktif = kode; perbaruiHighlightChip(); renderUlangAnalitik(true); });
        chipCakupan.put(kode, chip);
        return chip;
    }

    private JPanel buatGridKpi() {
        JPanel grid = new JPanel(new GridLayout(1, 4, 14, 0));
        grid.setOpaque(false);
        grid.setAlignmentX(LEFT_ALIGNMENT);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 114));
        cardTotalDurasi = new StudyMateTheme.MetricCard("Total Lama Belajar", "0 mnt", "0 menit (0 sesi)", StudyMateTheme.PRIMARY);
        cardDurasiSelesai = new StudyMateTheme.MetricCard("Durasi Selesai", "0 mnt", "0.0% terealisasi", StudyMateTheme.SUCCESS);
        cardDurasiBelum = new StudyMateTheme.MetricCard("Durasi Belum Selesai", "0 mnt", "Sisa rencana belajar", StudyMateTheme.WARNING);
        cardRataDanBeban = new StudyMateTheme.MetricCard("Rata-rata / Sesi", "0 mnt", "Total beban: 0.00", StudyMateTheme.INFO);
        grid.add(cardTotalDurasi);
        grid.add(cardDurasiSelesai);
        grid.add(cardDurasiBelum);
        grid.add(cardRataDanBeban);
        return grid;
    }

    private JPanel buatAreaUtama() {
        JPanel area = new JPanel(new GridBagLayout());
        area.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0; gbc.fill = GridBagConstraints.BOTH; gbc.anchor = GridBagConstraints.NORTHWEST; gbc.weighty = 1.0;

        gbc.gridx = 0; gbc.weightx = 0.62; gbc.insets = new Insets(0, 0, 0, 18);
        area.add(buatKartuMatkul(), gbc);

        JPanel side = buatPanelSamping();
        JScrollPane sideScroll = new JScrollPane(side);
        StudyMateTheme.stylePageScrollPane(sideScroll);
        sideScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sideScroll.setPreferredSize(new Dimension(side.getPreferredSize().width + 18, 680));
        sideScroll.setMinimumSize(new Dimension(280, 300));
        gbc.gridx = 1; gbc.weightx = 0.38; gbc.insets = new Insets(0, 0, 0, 0);
        area.add(sideScroll, gbc);
        return area;
    }

    private JPanel buatKartuMatkul() {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel headerArea = new JPanel();
        headerArea.setOpaque(false);
        headerArea.setLayout(new BoxLayout(headerArea, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(LEFT_ALIGNMENT);
        badgeJumlahMatkul = new StudyMateTheme.PillBadge("0 MATA KULIAH", StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT);
        titleRow.add(StudyMateTheme.buatHeaderKartu("Akumulasi Lama Belajar per Mata Kuliah",
                "Cari, urutkan, lalu klik baris tabel untuk menyorot satu mata kuliah."), BorderLayout.CENTER);
        titleRow.add(badgeJumlahMatkul, BorderLayout.EAST);

        StudyMateTheme.RoundedPanel toolbar = new StudyMateTheme.RoundedPanel(12, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
        toolbar.setLayout(new BorderLayout(0, 10));
        toolbar.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        toolbar.setAlignmentX(LEFT_ALIGNMENT);

        txtCariMatkul = new StudyMateTheme.ModernTextField(20, "Cari mata kuliah... (Esc untuk menghapus)");
        StudyMateTheme.onTextChange(txtCariMatkul, () -> renderUlangAnalitik(false));
        txtCariMatkul.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_ESCAPE) txtCariMatkul.setText(""); }
        });

        JPanel barisUrut = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        barisUrut.setOpaque(false);
        JLabel lU = new JLabel("Urutkan:");
        lU.setFont(StudyMateTheme.FONT_LABEL);
        lU.setForeground(StudyMateTheme.TEXT_SECONDARY);
        barisUrut.add(lU);
        for (int i = 0; i < DAFTAR_URUT.length; i++) {
            final String u = DAFTAR_URUT[i];
            StudyMateTheme.ModernButton chip = new StudyMateTheme.ModernButton(LABEL_URUT[i], StudyMateTheme.ButtonVariant.CHIP);
            chip.addActionListener(e -> { urutAktif = u; perbaruiHighlightChip(); renderUlangAnalitik(false); });
            chipUrut.put(u, chip);
            barisUrut.add(chip);
        }
        toolbar.add(txtCariMatkul, BorderLayout.NORTH);
        toolbar.add(barisUrut, BorderLayout.CENTER);

        headerArea.add(titleRow);
        headerArea.add(Box.createVerticalStrut(12));
        headerArea.add(toolbar);
        card.add(headerArea, BorderLayout.NORTH);

        chartDurasiMatkul = new StudyMateTheme.HorizontalBarChartPanel("Belum ada data durasi per mata kuliah.");
        buatTabelMatkul();

        StudyMateTheme.ScrollablePanel chartWrap = new StudyMateTheme.ScrollablePanel();
        chartWrap.setLayout(new BorderLayout());
        chartWrap.setOpaque(false);
        chartWrap.add(chartDurasiMatkul, BorderLayout.NORTH);
        JScrollPane scChart = new JScrollPane(chartWrap);
        StudyMateTheme.styleScrollPane(scChart);
        scChart.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scChart.setOpaque(false);
        scChart.getViewport().setOpaque(false);
        scChart.setPreferredSize(new Dimension(600, 210));

        JScrollPane scTabel = new JScrollPane(tableDurasiMatkul);
        StudyMateTheme.styleScrollPane(scTabel);
        scTabel.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scTabel.setPreferredSize(new Dimension(600, 240));

        JPanel isi = new JPanel(new BorderLayout(0, 14));
        isi.setOpaque(false);
        isi.add(scChart, BorderLayout.NORTH);
        isi.add(scTabel, BorderLayout.CENTER);
        card.add(isi, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudyMateTheme.BORDER_SOFT),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)));
        lblJumlahTampil = new JLabel("Menampilkan 0 dari 0 mata kuliah");
        lblJumlahTampil.setFont(StudyMateTheme.FONT_CAPTION);
        lblJumlahTampil.setForeground(StudyMateTheme.TEXT_MUTED);
        footer.add(lblJumlahTampil, BorderLayout.WEST);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private void buatTabelMatkul() {
        String[] kolom = {"Mata Kuliah", "Sesi", "Selesai (Mnt)", "Belum (Mnt)", "Total (Mnt)", "Format Jam", "Beban", "Realisasi", "Kontribusi"};
        modelDurasiMatkul = new DefaultTableModel(kolom, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
            @Override public Class<?> getColumnClass(int c) { return (c == 7 || c == 8) ? Double.class : Object.class; }
        };
        tableDurasiMatkul = new JTable(modelDurasiMatkul) {
            @Override
            public String getToolTipText(MouseEvent e) {
                int r = rowAtPoint(e.getPoint());
                if (r < 0 || r >= matkulTampil.size()) return null;
                AkumulasiMatkul am = matkulTampil.get(r);
                return "<html><b>" + StudyMateTheme.escapeHtml(am.namaMatkul) + "</b><br>"
                        + am.jumlahSesi + " sesi • " + StudyMateTheme.formatDurasiJamMenit(am.totalMenit) + "<br>"
                        + "Selesai " + am.menitSelesai + " mnt • Belum " + am.menitBelum + " mnt</html>";
            }
        };
        StudyMateTheme.styleTable(tableDurasiMatkul);
        tableDurasiMatkul.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tableDurasiMatkul.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableDurasiMatkul.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || sedangRender) return;
            int r = tableDurasiMatkul.getSelectedRow();
            matkulTerpilih = (r >= 0 && r < matkulTampil.size()) ? matkulTampil.get(r).namaMatkul : null;
            perbaruiSorotan();
        });

        int[] lebar = {170, 56, 110, 100, 100, 110, 74, 145, 145};
        TableColumnModel cm = tableDurasiMatkul.getColumnModel();
        for (int i = 0; i < lebar.length; i++) {
            cm.getColumn(i).setPreferredWidth(lebar[i]);
            cm.getColumn(i).setMinWidth(lebar[i]);
        }
        StudyMateTheme.ZebraCellRenderer center = new StudyMateTheme.ZebraCellRenderer(SwingConstants.CENTER);
        StudyMateTheme.ZebraCellRenderer right = new StudyMateTheme.ZebraCellRenderer(SwingConstants.RIGHT);
        cm.getColumn(1).setCellRenderer(center);
        cm.getColumn(2).setCellRenderer(right);
        cm.getColumn(3).setCellRenderer(right);
        cm.getColumn(4).setCellRenderer(right);
        cm.getColumn(5).setCellRenderer(center);
        cm.getColumn(6).setCellRenderer(right);
        cm.getColumn(7).setCellRenderer(new BarPersenRenderer(StudyMateTheme.SUCCESS));
        cm.getColumn(8).setCellRenderer(new BarPersenRenderer(StudyMateTheme.PRIMARY));
    }

    private JPanel buatPanelSamping() {
        StudyMateTheme.ScrollablePanel side = new StudyMateTheme.ScrollablePanel();
        side.setBackground(StudyMateTheme.BG_CANVAS);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));

        chartJenisSesi = new StudyMateTheme.HorizontalBarChartPanel("Belum ada data durasi per jenis sesi.");
        chartStatusSesi = new StudyMateTheme.HorizontalBarChartPanel("Belum ada data durasi per status.");

        side.add(StudyMateTheme.wrapFitHeight(buatKartuWawasan()));
        side.add(Box.createVerticalStrut(16));
        side.add(StudyMateTheme.wrapFitHeight(buatKartuGrafik("Durasi per Jenis Sesi", "Teori, Praktikum, Review, Tugas & Quiz.", chartJenisSesi)));
        side.add(Box.createVerticalStrut(16));
        side.add(StudyMateTheme.wrapFitHeight(buatKartuGrafik("Durasi per Status", "Selesai, terjadwal, dan terlambat.", chartStatusSesi)));
        side.add(Box.createVerticalGlue());
        return side;
    }

    private JPanel buatKartuWawasan() {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel lJudul = new JLabel("Ringkasan & Wawasan");
        lJudul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        card.add(lJudul, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        // Blok Realisasi
        StudyMateTheme.RoundedPanel bReal = new StudyMateTheme.RoundedPanel(10, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
        bReal.setLayout(new BoxLayout(bReal, BoxLayout.Y_AXIS));
        bReal.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        bReal.setAlignmentX(LEFT_ALIGNMENT);
        JPanel rRow = new JPanel(new BorderLayout());
        rRow.setOpaque(false); rRow.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lRL = new JLabel("Realisasi Durasi Belajar");
        lRL.setFont(StudyMateTheme.FONT_CAPTION); lRL.setForeground(StudyMateTheme.TEXT_MUTED);
        lblRealisasiPersen = new JLabel("0.0%");
        lblRealisasiPersen.setFont(StudyMateTheme.FONT_SECTION_TITLE); lblRealisasiPersen.setForeground(StudyMateTheme.SUCCESS_TEXT);
        rRow.add(lRL, BorderLayout.WEST); rRow.add(lblRealisasiPersen, BorderLayout.EAST);
        barRealisasi = new StudyMateTheme.ModernProgressBar(0, StudyMateTheme.SUCCESS);
        barRealisasi.setPreferredSize(new Dimension(100, 10)); barRealisasi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10)); barRealisasi.setAlignmentX(LEFT_ALIGNMENT);
        lblRealisasiCaption = new JLabel("0 dari 0 menit telah selesai");
        lblRealisasiCaption.setFont(StudyMateTheme.FONT_CAPTION); lblRealisasiCaption.setForeground(StudyMateTheme.TEXT_MUTED); lblRealisasiCaption.setAlignmentX(LEFT_ALIGNMENT);
        bReal.add(rRow); bReal.add(Box.createVerticalStrut(8)); bReal.add(barRealisasi); bReal.add(Box.createVerticalStrut(6)); bReal.add(lblRealisasiCaption);

        // Blok Sorotan
        StudyMateTheme.RoundedPanel bSorot = new StudyMateTheme.RoundedPanel(10, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
        bSorot.setLayout(new BoxLayout(bSorot, BoxLayout.Y_AXIS));
        bSorot.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        bSorot.setAlignmentX(LEFT_ALIGNMENT);
        JPanel capRow = new JPanel(new BorderLayout());
        capRow.setOpaque(false); capRow.setAlignmentX(LEFT_ALIGNMENT);
        lblSorotanCaption = new JLabel("BARIS TERATAS TABEL");
        lblSorotanCaption.setFont(StudyMateTheme.FONT_CAPTION); lblSorotanCaption.setForeground(StudyMateTheme.PRIMARY);
        btnLepasSorotan = new StudyMateTheme.ModernButton("Lepas", StudyMateTheme.ButtonVariant.CHIP);
        btnLepasSorotan.addActionListener(e -> { matkulTerpilih = null; tableDurasiMatkul.clearSelection(); perbaruiSorotan(); });
        capRow.add(lblSorotanCaption, BorderLayout.WEST); capRow.add(btnLepasSorotan, BorderLayout.EAST);

        lblSorotanNama = new JLabel("-");
        lblSorotanNama.setFont(StudyMateTheme.FONT_SECTION_TITLE); lblSorotanNama.setForeground(StudyMateTheme.TEXT_PRIMARY); lblSorotanNama.setAlignmentX(LEFT_ALIGNMENT);
        lblSorotanDetail = new JLabel("Sinkronkan data untuk melihat sorotan.");
        lblSorotanDetail.setFont(StudyMateTheme.FONT_CAPTION); lblSorotanDetail.setForeground(StudyMateTheme.TEXT_MUTED); lblSorotanDetail.setAlignmentX(LEFT_ALIGNMENT);

        JPanel pRow = new JPanel(new BorderLayout());
        pRow.setOpaque(false); pRow.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lPL = new JLabel("Realisasi mata kuliah ini");
        lPL.setFont(StudyMateTheme.FONT_CAPTION); lPL.setForeground(StudyMateTheme.TEXT_MUTED);
        lblSorotanPersen = new JLabel("0.0%");
        lblSorotanPersen.setFont(StudyMateTheme.FONT_BODY_BOLD);
        pRow.add(lPL, BorderLayout.WEST); pRow.add(lblSorotanPersen, BorderLayout.EAST);
        barSorotan = new StudyMateTheme.ModernProgressBar(0, StudyMateTheme.PRIMARY);
        barSorotan.setPreferredSize(new Dimension(100, 10)); barSorotan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10)); barSorotan.setAlignmentX(LEFT_ALIGNMENT);

        bSorot.add(capRow); bSorot.add(Box.createVerticalStrut(4)); bSorot.add(lblSorotanNama);
        bSorot.add(Box.createVerticalStrut(2)); bSorot.add(lblSorotanDetail); bSorot.add(Box.createVerticalStrut(10));
        bSorot.add(pRow); bSorot.add(Box.createVerticalStrut(6)); bSorot.add(barSorotan);

        body.add(bReal); body.add(Box.createVerticalStrut(10)); body.add(bSorot); body.add(Box.createVerticalStrut(8));
        lblInfoJenisDominan = StudyMateTheme.buatBarisInfo(body, "Jenis Sesi Dominan", "-");
        lblInfoMatkulTeratas = StudyMateTheme.buatBarisInfo(body, "Mata Kuliah Terlama", "-");
        lblInfoJumlahMatkul = StudyMateTheme.buatBarisInfo(body, "Jumlah Mata Kuliah", "0");
        lblInfoTerlambat = StudyMateTheme.buatBarisInfo(body, "Sesi Terlambat", "0 sesi");
        lblInfoRataBeban = StudyMateTheme.buatBarisInfo(body, "Rata-rata Beban / Sesi", "0.00 poin");

        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel buatKartuGrafik(String judul, String sub, StudyMateTheme.HorizontalBarChartPanel chart) {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        card.add(StudyMateTheme.buatHeaderKartu(judul, sub), BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private void perbaruiHighlightChip() {
        for (Map.Entry<String, StudyMateTheme.ModernButton> e : chipCakupan.entrySet()) e.getValue().setSelectedChip(e.getKey().equals(cakupanAktif));
        for (Map.Entry<String, StudyMateTheme.ModernButton> e : chipUrut.entrySet()) e.getValue().setSelectedChip(e.getKey().equals(urutAktif));
        if (badgeCakupan != null) badgeCakupan.setText("CAKUPAN: " + cakupanAktif);
    }

    private void prosesSegarkan() {
        if (aksiSegarkan != null) { tampilkanSedangMemuat(); aksiSegarkan.run(); }
        else renderUlangAnalitik(true);
    }

    private void salinRingkasan() {
        if (semuaDataTerbaru.isEmpty() || ringkasanTerakhir.isEmpty()) {
            statusBanner.showMessage(StudyMateTheme.BannerType.WARNING, "Belum ada data lama belajar yang bisa disalin.");
            return;
        }
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(ringkasanTerakhir), null);
            statusBanner.showMessage(StudyMateTheme.BannerType.SUCCESS, "Ringkasan lama belajar berhasil disalin ke clipboard.");
        } catch (IllegalStateException | HeadlessException ex) {
            statusBanner.showMessage(StudyMateTheme.BannerType.ERROR, "Gagal mengakses clipboard sistem.");
        }
    }

    private void perbaruiSorotan() {
        AkumulasiMatkul target = null;
        if (matkulTerpilih != null) {
            for (AkumulasiMatkul am : matkulTampil) if (am.namaMatkul.equals(matkulTerpilih)) { target = am; break; }
        }
        boolean dipilih = (target != null);
        if (!dipilih) {
            matkulTerpilih = null;
            if (!matkulTampil.isEmpty()) target = matkulTampil.get(0);
        }
        btnLepasSorotan.setVisible(dipilih);
        if (target == null) {
            lblSorotanCaption.setText("BELUM ADA DATA");
            lblSorotanNama.setText("-");
            lblSorotanDetail.setText("Tidak ada mata kuliah yang ditampilkan.");
            lblSorotanPersen.setText("0.0%");
            barSorotan.setProgress(0, StudyMateTheme.SUCCESS);
            return;
        }
        double real = target.totalMenit == 0 ? 0.0 : (target.menitSelesai * 100.0 / target.totalMenit);
        double kont = totalMenitFilterTerakhir == 0 ? 0.0 : (target.totalMenit * 100.0 / totalMenitFilterTerakhir);
        lblSorotanCaption.setText(dipilih ? "MATA KULIAH TERPILIH" : "BARIS TERATAS TABEL");
        lblSorotanNama.setText(StudyMateTheme.potongTeks(target.namaMatkul, 28));
        lblSorotanNama.setToolTipText(target.namaMatkul);
        lblSorotanDetail.setText(String.format("%d sesi • %s • %.1f%% dari cakupan",
                target.jumlahSesi, StudyMateTheme.formatDurasiJamMenit(target.totalMenit), kont));
        lblSorotanPersen.setText(String.format("%.1f%%", real));
        barSorotan.setProgress(real, real >= 100.0 ? StudyMateTheme.SUCCESS : StudyMateTheme.PRIMARY);
    }

    public void tampilkanSedangMemuat() {
        SwingUtilities.invokeLater(() -> {
            btnSegarkan.setEnabled(false);
            badgeSinkron.setText("MEMUAT...");
            badgeSinkron.setBadgeColors(StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT);
            statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Menyinkronkan akumulasi lama belajar dari database...");
        });
    }

    public void tampilkanError(String pesanError) {
        SwingUtilities.invokeLater(() -> {
            btnSegarkan.setEnabled(true);
            badgeSinkron.setText("GAGAL SINKRON");
            badgeSinkron.setBadgeColors(StudyMateTheme.DANGER_SOFT, StudyMateTheme.DANGER);
            statusBanner.showMessage(StudyMateTheme.BannerType.ERROR, pesanError);
        });
    }

    public void tampilkanDataDurasi(List<SesiBelajar> daftarSesi) {
        SwingUtilities.invokeLater(() -> {
            this.semuaDataTerbaru = (daftarSesi != null) ? new ArrayList<>(daftarSesi) : new ArrayList<>();
            this.jamSyncTerakhir = LocalTime.now().format(FORMAT_JAM);
            btnSegarkan.setEnabled(true);
            badgeSinkron.setText("SINKRON " + jamSyncTerakhir);
            badgeSinkron.setBadgeColors(StudyMateTheme.SUCCESS_SOFT, StudyMateTheme.SUCCESS_TEXT);
            renderUlangAnalitik(true);
        });
    }

    private void renderUlangAnalitik(boolean perbaruiBanner) {
        sedangRender = true;
        try {
            hitungDanTampilkan(perbaruiBanner);
        } finally {
            sedangRender = false;
        }
        perbaruiSorotan();
    }

    private void hitungDanTampilkan(boolean perbaruiBanner) {
        int totalSemua = 0, mSelesai = 0, mBelum = 0, mJadwal = 0, mTelat = 0;
        int cSelesai = 0, cJadwal = 0, cTelat = 0;
        for (SesiBelajar s : semuaDataTerbaru) {
            int d = s.getDurasiMenit();
            totalSemua += d;
            if (s.isSelesai()) { mSelesai += d; cSelesai++; }
            else {
                mBelum += d;
                if (s.isTerlambat()) { mTelat += d; cTelat++; } else { mJadwal += d; cJadwal++; }
            }
        }
        chipCakupan.get("SEMUA").setText("Semua (" + semuaDataTerbaru.size() + ")");
        chipCakupan.get("SELESAI").setText("Selesai (" + cSelesai + ")");
        chipCakupan.get("BELUM").setText("Belum (" + (cJadwal + cTelat) + ")");

        List<SesiBelajar> tersaring = new ArrayList<>();
        for (SesiBelajar s : semuaDataTerbaru) {
            if ("SELESAI".equals(cakupanAktif) && !s.isSelesai()) continue;
            if ("BELUM".equals(cakupanAktif) && s.isSelesai()) continue;
            tersaring.add(s);
        }

        int totalFilter = 0; double bebanFilter = 0.0;
        Map<JenisSesi, AkumulasiJenis> petaJenis = new LinkedHashMap<>();
        for (JenisSesi js : JenisSesi.values()) petaJenis.put(js, new AkumulasiJenis());
        Map<String, AkumulasiMatkul> petaMatkul = new LinkedHashMap<>();

        for (SesiBelajar s : tersaring) {
            int d = s.getDurasiMenit(); double b = s.hitungBebanBelajar();
            totalFilter += d; bebanFilter += b;
            AkumulasiJenis aj = petaJenis.get(s.getJenisSesiEnum());
            aj.menit += d; aj.jumlahSesi++; aj.beban += b;
            AkumulasiMatkul am = petaMatkul.computeIfAbsent(s.getMataKuliah(), AkumulasiMatkul::new);
            am.jumlahSesi++; am.totalMenit += d; am.totalBeban += b;
            if (s.isSelesai()) am.menitSelesai += d; else am.menitBelum += d;
        }
        totalMenitFilterTerakhir = totalFilter;

        double persenSelesai = (totalSemua == 0) ? 0.0 : (mSelesai * 100.0 / totalSemua);
        int rata = tersaring.isEmpty() ? 0 : (int) Math.round((double) totalFilter / tersaring.size());

        cardTotalDurasi.setMetric(totalFilter + " mnt", StudyMateTheme.formatDurasiJamMenit(totalFilter) + " (" + tersaring.size() + " sesi)");
        cardDurasiSelesai.setMetric(mSelesai + " mnt", StudyMateTheme.formatDurasiJamMenit(mSelesai) + String.format(" (%.1f%%)", persenSelesai));
        cardDurasiBelum.setMetric(mBelum + " mnt", StudyMateTheme.formatDurasiJamMenit(mBelum) + " tersisa");
        cardRataDanBeban.setMetric(rata + " mnt", "Total beban: " + String.format("%.2f poin", bebanFilter));

        // Grafik jenis sesi
        List<StudyMateTheme.BarItem> itemJenis = new ArrayList<>();
        JenisSesi dominan = null; int maxMenit = 0;
        if (totalFilter > 0) {
            for (JenisSesi js : JenisSesi.values()) {
                AkumulasiJenis aj = petaJenis.get(js);
                if (aj.menit > maxMenit) { maxMenit = aj.menit; dominan = js; }
                itemJenis.add(buatBar(js.getLabelTampil(), aj.menit, totalFilter,
                        aj.jumlahSesi + " sesi • Beban " + String.format("%.2f", aj.beban), StudyMateTheme.colorForJenisSesi(js.getKode())));
            }
        }
        chartJenisSesi.setItems(itemJenis);

        // Grafik status
        List<StudyMateTheme.BarItem> itemStatus = new ArrayList<>();
        if (totalSemua > 0) {
            itemStatus.add(buatBar("Selesai", mSelesai, totalSemua, cSelesai + " sesi selesai", StudyMateTheme.SUCCESS));
            itemStatus.add(buatBar("Belum (Terjadwal)", mJadwal, totalSemua, cJadwal + " sesi terjadwal", StudyMateTheme.WARNING));
            itemStatus.add(buatBar("Belum (Terlambat)", mTelat, totalSemua, cTelat + " sesi terlambat", StudyMateTheme.DANGER));
        }
        chartStatusSesi.setItems(itemStatus);

        // Urut & filter mata kuliah
        List<AkumulasiMatkul> lengkap = new ArrayList<>(petaMatkul.values());
        lengkap.sort(Comparator.comparingInt((AkumulasiMatkul a) -> a.totalMenit).reversed().thenComparing(a -> a.namaMatkul));

        String kata = txtCariMatkul.getText().trim().toLowerCase(Locale.ROOT);
        List<AkumulasiMatkul> daftar = new ArrayList<>();
        for (AkumulasiMatkul am : lengkap) if (kata.isEmpty() || am.namaMatkul.toLowerCase(Locale.ROOT).contains(kata)) daftar.add(am);
        if (URUT_NAMA.equals(urutAktif)) daftar.sort(Comparator.comparing((AkumulasiMatkul a) -> a.namaMatkul, String.CASE_INSENSITIVE_ORDER));
        else if (URUT_SESI.equals(urutAktif)) daftar.sort(Comparator.comparingInt((AkumulasiMatkul a) -> a.jumlahSesi).reversed().thenComparing(a -> a.namaMatkul));
        matkulTampil = daftar;

        List<StudyMateTheme.BarItem> itemMatkul = new ArrayList<>();
        modelDurasiMatkul.setRowCount(0);
        int pilihIdx = -1;
        for (int i = 0; i < daftar.size(); i++) {
            AkumulasiMatkul am = daftar.get(i);
            double kont = totalFilter == 0 ? 0.0 : (am.totalMenit * 100.0 / totalFilter);
            double real = am.totalMenit == 0 ? 0.0 : (am.menitSelesai * 100.0 / am.totalMenit);
            itemMatkul.add(new StudyMateTheme.BarItem(am.namaMatkul,
                    am.totalMenit + " mnt (" + StudyMateTheme.formatDurasiJamMenit(am.totalMenit) + ")",
                    String.format("%d sesi • Selesai %d mnt • Belum %d mnt • %.1f%%", am.jumlahSesi, am.menitSelesai, am.menitBelum, kont),
                    am.totalMenit, StudyMateTheme.PRIMARY));
            modelDurasiMatkul.addRow(new Object[]{am.namaMatkul, am.jumlahSesi, am.menitSelesai, am.menitBelum, am.totalMenit,
                    StudyMateTheme.formatDurasiJamMenit(am.totalMenit), String.format("%.2f", am.totalBeban), real, kont});
            if (am.namaMatkul.equals(matkulTerpilih)) pilihIdx = i;
        }
        chartDurasiMatkul.setItems(itemMatkul);
        if (pilihIdx >= 0) tableDurasiMatkul.setRowSelectionInterval(pilihIdx, pilihIdx);
        else { tableDurasiMatkul.clearSelection(); matkulTerpilih = null; }

        badgeJumlahMatkul.setText(petaMatkul.size() + " MATA KULIAH");
        lblJumlahTampil.setText("Menampilkan " + daftar.size() + " dari " + petaMatkul.size() + " mata kuliah");

        barRealisasi.setProgress(persenSelesai, StudyMateTheme.SUCCESS);
        lblRealisasiPersen.setText(String.format("%.1f%%", persenSelesai));
        lblRealisasiCaption.setText(mSelesai + " dari " + totalSemua + " menit telah selesai");
        lblInfoJenisDominan.setText(dominan == null ? "-" : dominan.getLabelTampil());
        lblInfoMatkulTeratas.setText(lengkap.isEmpty() ? "-" : StudyMateTheme.potongTeks(lengkap.get(0).namaMatkul, 22));
        lblInfoJumlahMatkul.setText(String.valueOf(petaMatkul.size()));
        lblInfoTerlambat.setText(cTelat + " sesi");
        lblInfoTerlambat.setForeground(cTelat > 0 ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_PRIMARY);
        lblInfoRataBeban.setText(tersaring.isEmpty() ? "0.00 poin" : String.format("%.2f poin", bebanFilter / tersaring.size()));

        StringBuilder sb = new StringBuilder("Ringkasan Lama Belajar (" + cakupanAktif + ")\n");
        sb.append("Total: ").append(totalFilter).append(" mnt (").append(StudyMateTheme.formatDurasiJamMenit(totalFilter))
                .append(") dari ").append(tersaring.size()).append(" sesi | Realisasi: ").append(String.format("%.1f%%", persenSelesai)).append("\n");
        for (AkumulasiMatkul am : lengkap) {
            sb.append("- ").append(am.namaMatkul).append(": ").append(am.totalMenit).append(" mnt (").append(am.jumlahSesi).append(" sesi)\n");
        }
        ringkasanTerakhir = sb.toString();

        if (perbaruiBanner) {
            statusBanner.showMessage(
                    semuaDataTerbaru.isEmpty() ? StudyMateTheme.BannerType.WARNING : StudyMateTheme.BannerType.SUCCESS,
                    semuaDataTerbaru.isEmpty()
                            ? "Belum ada data sesi belajar (sync " + jamSyncTerakhir + ")."
                            : "Cakupan " + cakupanAktif + ": " + totalFilter + " menit (" + StudyMateTheme.formatDurasiJamMenit(totalFilter)
                              + ") dari " + tersaring.size() + " sesi • Sync " + jamSyncTerakhir);
        }
    }

    private StudyMateTheme.BarItem buatBar(String label, int menit, int totalRef, String detail, Color c) {
        double p = (totalRef == 0) ? 0.0 : (menit * 100.0 / totalRef);
        return new StudyMateTheme.BarItem(label, menit + " mnt (" + StudyMateTheme.formatDurasiJamMenit(menit) + ") - " + String.format("%.1f%%", p), detail, menit, c);
    }

    private static class BarPersenRenderer implements TableCellRenderer {
        private final StudyMateTheme.ZebraCellRenderer dasar = new StudyMateTheme.ZebraCellRenderer(SwingConstants.LEFT);
        private final Color warna;

        BarPersenRenderer(Color warna) { this.warna = warna; }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int r, int c) {
            double p = (val instanceof Number) ? Math.max(0.0, Math.min(100.0, ((Number) val).doubleValue())) : 0.0;
            JLabel lbl = (JLabel) dasar.getTableCellRendererComponent(t, String.format("%.1f%%", p), sel, foc, r, c);
            lbl.setIcon(new Icon() {
                @Override public int getIconWidth() { return 54; }
                @Override public int getIconHeight() { return 8; }
                @Override public void paintIcon(Component comp, Graphics g, int x, int y) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(StudyMateTheme.BORDER_SOFT);
                    g2.fillRoundRect(x, y, 54, 8, 8, 8);
                    int isi = (int) Math.round(54 * p / 100.0);
                    if (isi > 0) { g2.setColor(warna); g2.fillRoundRect(x, y, Math.max(isi, 8), 8, 8, 8); }
                    g2.dispose();
                }
            });
            lbl.setIconTextGap(8);
            lbl.setHorizontalTextPosition(SwingConstants.RIGHT);
            return lbl;
        }
    }
}
