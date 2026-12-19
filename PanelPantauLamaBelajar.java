import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List; // Wajib ditulis spesifik agar tidak bentrok dengan java.awt.List
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;


// Panel halaman Pantau Lama Belajar modern & interaktif: kartu header + filter chip, KPI durasi,
// grafik per mata kuliah (cari & urutkan), tabel dengan bar visual, serta panel samping wawasan & sorotan
public class PanelPantauLamaBelajar extends JPanel {

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    // Warna tambahan lokal (soft) agar badge sukses/gagal senada dengan tema
    private static final Color SUCCESS_SOFT_LOKAL = new Color(220, 252, 231);
    private static final Color DANGER_SOFT_LOKAL = new Color(254, 226, 226);
    private static final Color TRACK_BAR = new Color(226, 232, 240);

    // Pilihan pengurutan daftar mata kuliah
    private enum UrutMatkul {
        DURASI("Durasi Terbesar"),
        SESI("Jumlah Sesi"),
        NAMA("Nama A-Z");

        final String label;

        UrutMatkul(String label) {
            this.label = label;
        }
    }

    // Header & status
    private StudyMateTheme.StatusBanner statusBanner;
    private StudyMateTheme.PillBadge badgeSinkron;
    private StudyMateTheme.PillBadge badgeCakupan;
    private StudyMateTheme.PillBadge badgeJumlahMatkul;
    private StudyMateTheme.ModernButton btnSegarkan;
    private StudyMateTheme.ModernButton btnSalin;

    // Chip filter & pengurutan
    private final Map<String, StudyMateTheme.ModernButton> chipCakupan = new LinkedHashMap<>();
    private final Map<UrutMatkul, StudyMateTheme.ModernButton> chipUrut = new EnumMap<>(UrutMatkul.class);
    private StudyMateTheme.ModernTextField txtCariMatkul;
    private JLabel lblJumlahTampil;

    // KPI
    private StudyMateTheme.MetricCard cardTotalDurasi;
    private StudyMateTheme.MetricCard cardDurasiSelesai;
    private StudyMateTheme.MetricCard cardDurasiBelum;
    private StudyMateTheme.MetricCard cardRataDanBeban;

    // Grafik & tabel
    private StudyMateTheme.HorizontalBarChartPanel chartJenisSesi;
    private StudyMateTheme.HorizontalBarChartPanel chartStatusSesi;
    private StudyMateTheme.HorizontalBarChartPanel chartDurasiMatkul;
    private JTable tableDurasiMatkul;
    private DefaultTableModel modelDurasiMatkul;

    // Panel samping: wawasan & sorotan
    private ProgressBarTipis barRealisasi;
    private JLabel lblRealisasiPersen;
    private JLabel lblRealisasiCaption;
    private JLabel lblSorotanCaption;
    private JLabel lblSorotanNama;
    private JLabel lblSorotanDetail;
    private JLabel lblSorotanPersen;
    private ProgressBarTipis barSorotan;
    private StudyMateTheme.ModernButton btnLepasSorotan;
    private JLabel lblInfoJenisDominan;
    private JLabel lblInfoMatkulTeratas;
    private JLabel lblInfoJumlahMatkul;
    private JLabel lblInfoTerlambat;
    private JLabel lblInfoRataBeban;

    // State
    private List<SesiBelajar> semuaDataTerbaru = new ArrayList<>();
    private String jamSyncTerakhir = "-";
    private String cakupanAktif = "SEMUA";
    private UrutMatkul urutAktif = UrutMatkul.DURASI;
    private List<AkumulasiMatkul> matkulTampil = new ArrayList<>();
    private String matkulTerpilih = null;
    private int totalMenitFilterTerakhir = 0;
    private String ringkasanTerakhir = "";
    private boolean sedangRender = false;
    private Runnable aksiSegarkan; // Opsional: callback agar MainFrame memuat ulang data dari database

    // Kelas internal untuk akumulasi durasi per mata kuliah
    private static class AkumulasiMatkul {
        final String namaMatkul;
        int jumlahSesi;
        int menitSelesai;
        int menitBelum;
        int totalMenit;
        double totalBeban;

        AkumulasiMatkul(String namaMatkul) {
            this.namaMatkul = namaMatkul;
        }
    }

    // Kelas internal untuk akumulasi durasi per jenis sesi (TEORI, PRAKTIKUM, REVIEW_UJIAN, TUGAS, QUIZ)
    private static class AkumulasiJenis {
        int menit;
        int jumlahSesi;
        double beban;
    }

    public PanelPantauLamaBelajar() {
        initKomponen();
        perbaruiHighlightChip();
        perbaruiSorotan();
    }

    // Mendaftarkan aksi muat ulang data (dipanggil saat tombol "Segarkan" diklik).
    // Aksi ini sebaiknya memanggil ulang query database lalu tampilkanDataDurasi(...)
    public void setAksiSegarkan(Runnable aksi) {
        this.aksiSegarkan = aksi;
    }

    // ================= MEMBANGUN TATA LETAK =================

    private void initKomponen() {
        setLayout(new BorderLayout());
        setBackground(StudyMateTheme.BG_CANVAS);

        StudyMateTheme.ScrollablePanel content = new StudyMateTheme.ScrollablePanel();
        content.setBackground(StudyMateTheme.BG_CANVAS);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));

        content.add(bungkusTinggiPas(buatKartuHeader()));
        content.add(Box.createVerticalStrut(14));
        content.add(buatGridKpi());
        content.add(Box.createVerticalStrut(16));
        content.add(bungkusTinggiPas(buatAreaUtama()));

        JScrollPane scrollPane = new JScrollPane(content);
        StudyMateTheme.stylePageScrollPane(scrollPane);
        add(scrollPane, BorderLayout.CENTER);
    }

    // Membungkus komponen agar tingginya selalu pas dengan isi (tidak melar di dalam BoxLayout)
    private JPanel bungkusTinggiPas(JComponent isi) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.add(isi, BorderLayout.CENTER);
        return p;
    }

    // Kartu header: judul, badge sinkronisasi, tombol aksi, banner status, dan chip cakupan data
    private JPanel buatKartuHeader() {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel headerArea = new JPanel();
        headerArea.setOpaque(false);
        headerArea.setLayout(new BoxLayout(headerArea, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(LEFT_ALIGNMENT);

        JPanel titleText = new JPanel();
        titleText.setOpaque(false);
        titleText.setLayout(new BoxLayout(titleText, BoxLayout.Y_AXIS));
        JLabel lblJudul = new JLabel("Pantau Akumulasi Lama Belajar");
        lblJudul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSub = new JLabel("Pantau total menit belajar per jenis sesi, status, dan mata kuliah secara terukur.");
        lblSub.setFont(StudyMateTheme.FONT_CAPTION);
        lblSub.setForeground(StudyMateTheme.TEXT_MUTED);
        titleText.add(lblJudul);
        titleText.add(Box.createVerticalStrut(3));
        titleText.add(lblSub);

        badgeSinkron = new StudyMateTheme.PillBadge("BELUM SINKRON", StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
        btnSalin = new StudyMateTheme.ModernButton("Salin Ringkasan", StudyMateTheme.ButtonVariant.SECONDARY);
        btnSegarkan = new StudyMateTheme.ModernButton("Segarkan", StudyMateTheme.ButtonVariant.PRIMARY);
        btnSalin.setToolTipText("Salin ringkasan lama belajar (sesuai cakupan aktif) ke clipboard");
        btnSegarkan.setToolTipText("Muat ulang data lama belajar dari database");
        btnSalin.addActionListener(e -> salinRingkasan());
        btnSegarkan.addActionListener(e -> prosesSegarkan());

        JPanel aksiWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        aksiWrap.setOpaque(false);
        aksiWrap.add(badgeSinkron);
        aksiWrap.add(btnSalin);
        aksiWrap.add(btnSegarkan);

        titleRow.add(titleText, BorderLayout.CENTER);
        titleRow.add(aksiWrap, BorderLayout.EAST);

        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.setAlignmentX(LEFT_ALIGNMENT);
        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Membuka halaman Pantau Lama Belajar...");

        headerArea.add(titleRow);
        headerArea.add(Box.createVerticalStrut(12));
        headerArea.add(statusBanner);
        card.add(headerArea, BorderLayout.NORTH);

        // Sub-bagian: chip cakupan data (menggantikan combo box agar lebih cepat diklik)
        StudyMateTheme.RoundedPanel toolbar = new StudyMateTheme.RoundedPanel(
                12, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT
        );
        toolbar.setLayout(new BorderLayout(12, 0));
        toolbar.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));

        JPanel kiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        kiri.setOpaque(false);
        JLabel lblCakupan = new JLabel("Cakupan Data:");
        lblCakupan.setFont(StudyMateTheme.FONT_LABEL);
        lblCakupan.setForeground(StudyMateTheme.TEXT_SECONDARY);
        kiri.add(lblCakupan);
        kiri.add(buatChipCakupan("SEMUA", "Semua", "Tampilkan akumulasi seluruh sesi"));
        kiri.add(buatChipCakupan("SELESAI", "Selesai", "Hanya sesi yang sudah diselesaikan"));
        kiri.add(buatChipCakupan("BELUM", "Belum", "Hanya sesi yang belum selesai (terjadwal & terlambat)"));

        badgeCakupan = new StudyMateTheme.PillBadge("CAKUPAN: SEMUA", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        kanan.setOpaque(false);
        kanan.add(badgeCakupan);

        toolbar.add(kiri, BorderLayout.CENTER);
        toolbar.add(kanan, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.CENTER);

        return card;
    }

    private StudyMateTheme.ModernButton buatChipCakupan(String kode, String teks, String tooltip) {
        StudyMateTheme.ModernButton chip = new StudyMateTheme.ModernButton(teks, StudyMateTheme.ButtonVariant.CHIP);
        chip.setToolTipText(tooltip);
        chip.addActionListener(e -> {
            cakupanAktif = kode;
            perbaruiHighlightChip();
            renderUlangAnalitik(true);
        });
        chipCakupan.put(kode, chip);
        return chip;
    }

    // Grid 4 kartu KPI durasi
    private JPanel buatGridKpi() {
        JPanel gridKpi = new JPanel(new GridLayout(1, 4, 14, 0));
        gridKpi.setOpaque(false);
        gridKpi.setAlignmentX(LEFT_ALIGNMENT);
        gridKpi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 114));

        cardTotalDurasi = new StudyMateTheme.MetricCard("Total Lama Belajar", "0 mnt", "0 menit (0 sesi)", StudyMateTheme.PRIMARY);
        cardDurasiSelesai = new StudyMateTheme.MetricCard("Durasi Selesai", "0 mnt", "0.0% terealisasi", StudyMateTheme.SUCCESS);
        cardDurasiBelum = new StudyMateTheme.MetricCard("Durasi Belum Selesai", "0 mnt", "Sisa rencana belajar", StudyMateTheme.WARNING);
        cardRataDanBeban = new StudyMateTheme.MetricCard("Rata-rata / Sesi", "0 mnt", "Total beban: 0.00", StudyMateTheme.INFO);

        gridKpi.add(cardTotalDurasi);
        gridKpi.add(cardDurasiSelesai);
        gridKpi.add(cardDurasiBelum);
        gridKpi.add(cardRataDanBeban);
        return gridKpi;
    }

    // Area utama 2 kolom: kiri = kartu mata kuliah (cari, urutkan, grafik, tabel); kanan = wawasan & grafik jenis/status
    private JPanel buatAreaUtama() {
        JPanel area = new JPanel(new GridBagLayout());
        area.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.62;
        gbc.insets = new Insets(0, 0, 0, 18);
        area.add(buatKartuMatkul(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.38;
        gbc.insets = new Insets(0, 0, 0, 0);
        area.add(buatPanelSampingScroll(), gbc);

        return area;
    }

    // Panel samping (Ringkasan & Wawasan, Top 3, Panduan Durasi) yang bisa digeser atas-bawah
    // dengan tinggi tetap, sehingga tinggi halaman tetap seimbang dengan kartu mata kuliah di kiri
    private JScrollPane buatPanelSampingScroll() {
        JPanel side = buatPanelSamping();

        JScrollPane scroll = new JScrollPane(side);
        StudyMateTheme.stylePageScrollPane(scroll);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.setPreferredSize(new Dimension(side.getPreferredSize().width + 18, 680));
        scroll.setMinimumSize(new Dimension(280, 300));
        return scroll;
    }

    // Kartu akumulasi per mata kuliah: pencarian, chip urutan, grafik batang, dan tabel dengan bar visual
    private JPanel buatKartuMatkul() {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // Header + badge jumlah mata kuliah + toolbar pencarian/urutan
        JPanel headerArea = new JPanel();
        headerArea.setOpaque(false);
        headerArea.setLayout(new BoxLayout(headerArea, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(LEFT_ALIGNMENT);

        JPanel titleText = new JPanel();
        titleText.setOpaque(false);
        titleText.setLayout(new BoxLayout(titleText, BoxLayout.Y_AXIS));
        JLabel lblJudul = new JLabel("Akumulasi Lama Belajar per Mata Kuliah");
        lblJudul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSub = new JLabel("Cari, urutkan, lalu klik baris tabel untuk menyorot satu mata kuliah.");
        lblSub.setFont(StudyMateTheme.FONT_CAPTION);
        lblSub.setForeground(StudyMateTheme.TEXT_MUTED);
        titleText.add(lblJudul);
        titleText.add(Box.createVerticalStrut(3));
        titleText.add(lblSub);

        badgeJumlahMatkul = new StudyMateTheme.PillBadge("0 MATA KULIAH", StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT);
        JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        badgeWrap.setOpaque(false);
        badgeWrap.add(badgeJumlahMatkul);

        titleRow.add(titleText, BorderLayout.CENTER);
        titleRow.add(badgeWrap, BorderLayout.EAST);

        // Sub-bagian toolbar: kolom pencarian + chip pengurutan
        StudyMateTheme.RoundedPanel toolbar = new StudyMateTheme.RoundedPanel(
                12, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT
        );
        toolbar.setLayout(new BorderLayout(0, 10));
        toolbar.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        toolbar.setAlignmentX(LEFT_ALIGNMENT);

        txtCariMatkul = new StudyMateTheme.ModernTextField(20, "Cari mata kuliah... (Esc untuk menghapus)");
        txtCariMatkul.setToolTipText("Ketik sebagian nama mata kuliah untuk menyaring grafik & tabel");
        txtCariMatkul.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                renderUlangAnalitik(false);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                renderUlangAnalitik(false);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                renderUlangAnalitik(false);
            }
        });
        txtCariMatkul.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    txtCariMatkul.setText("");
                }
            }
        });

        JPanel barisUrut = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        barisUrut.setOpaque(false);
        JLabel lblUrut = new JLabel("Urutkan:");
        lblUrut.setFont(StudyMateTheme.FONT_LABEL);
        lblUrut.setForeground(StudyMateTheme.TEXT_SECONDARY);
        barisUrut.add(lblUrut);
        for (UrutMatkul u : UrutMatkul.values()) {
            StudyMateTheme.ModernButton chip = new StudyMateTheme.ModernButton(u.label, StudyMateTheme.ButtonVariant.CHIP);
            chip.addActionListener(e -> {
                urutAktif = u;
                perbaruiHighlightChip();
                renderUlangAnalitik(false);
            });
            chipUrut.put(u, chip);
            barisUrut.add(chip);
        }

        toolbar.add(txtCariMatkul, BorderLayout.NORTH);
        toolbar.add(barisUrut, BorderLayout.CENTER);

        headerArea.add(titleRow);
        headerArea.add(Box.createVerticalStrut(12));
        headerArea.add(toolbar);
        card.add(headerArea, BorderLayout.NORTH);

        // Isi: grafik batang + tabel
        chartDurasiMatkul = new StudyMateTheme.HorizontalBarChartPanel("Belum ada data durasi per mata kuliah.");
        buatTabelMatkul();

        JScrollPane scrollTabel = new JScrollPane(tableDurasiMatkul);
        StudyMateTheme.styleScrollPane(scrollTabel);
        scrollTabel.setPreferredSize(new Dimension(600, 240));
        scrollTabel.getViewport().setBackground(StudyMateTheme.BG_SURFACE);

        // Grafik durasi per mata kuliah: tinggi tetap & bisa digeser atas-bawah jika mata kuliahnya banyak
        StudyMateTheme.ScrollablePanel chartWrap = new StudyMateTheme.ScrollablePanel();
        chartWrap.setLayout(new BorderLayout());
        chartWrap.setOpaque(false);
        chartWrap.add(chartDurasiMatkul, BorderLayout.NORTH);

        JScrollPane scrollChart = new JScrollPane(chartWrap);
        StudyMateTheme.styleScrollPane(scrollChart);
        scrollChart.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollChart.getVerticalScrollBar().setUnitIncrement(16);
        scrollChart.getViewport().setOpaque(false);
        scrollChart.setOpaque(false);
        scrollChart.setPreferredSize(new Dimension(600, 210));

        JPanel isi = new JPanel(new BorderLayout(0, 14));
        isi.setOpaque(false);
        isi.add(scrollChart, BorderLayout.NORTH);
        isi.add(scrollTabel, BorderLayout.CENTER);
        card.add(isi, BorderLayout.CENTER);

        // Footer: info jumlah yang tampil + petunjuk interaksi
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudyMateTheme.BORDER_SOFT),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)
        ));
        lblJumlahTampil = new JLabel("Menampilkan 0 dari 0 mata kuliah");
        lblJumlahTampil.setFont(StudyMateTheme.FONT_CAPTION);
        lblJumlahTampil.setForeground(StudyMateTheme.TEXT_MUTED);
        JLabel lblHint = new JLabel("Arahkan kursor ke baris untuk melihat detail");
        lblHint.setFont(StudyMateTheme.FONT_CAPTION);
        lblHint.setForeground(StudyMateTheme.TEXT_MUTED);
        footer.add(lblJumlahTampil, BorderLayout.WEST);
        footer.add(lblHint, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);

        return card;
    }

    private void buatTabelMatkul() {
        String[] kolom = {
            "Mata Kuliah", "Sesi", "Selesai (Mnt)", "Belum (Mnt)", "Total (Mnt)",
            "Format Jam", "Beban", "Realisasi", "Kontribusi"
        };
        modelDurasiMatkul = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return (columnIndex == 7 || columnIndex == 8) ? Double.class : Object.class;
            }
        };

        tableDurasiMatkul = new JTable(modelDurasiMatkul) {
            // Tooltip rinci per baris saat kursor diarahkan
            @Override
            public String getToolTipText(MouseEvent e) {
                int r = rowAtPoint(e.getPoint());
                if (r < 0 || r >= matkulTampil.size()) {
                    return null;
                }
                AkumulasiMatkul am = matkulTampil.get(r);
                return "<html><b>" + StudyMateTheme.escapeHtml(am.namaMatkul) + "</b><br>"
                        + am.jumlahSesi + " sesi &bull; " + StudyMateTheme.formatDurasiJamMenit(am.totalMenit) + "<br>"
                        + "Selesai " + am.menitSelesai + " mnt &bull; Belum " + am.menitBelum + " mnt</html>";
            }
        };
        StudyMateTheme.styleTable(tableDurasiMatkul);
        tableDurasiMatkul.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableDurasiMatkul.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || sedangRender) {
                return;
            }
            int r = tableDurasiMatkul.getSelectedRow();
            matkulTerpilih = (r >= 0 && r < matkulTampil.size()) ? matkulTampil.get(r).namaMatkul : null;
            perbaruiSorotan();
        });
        aturKolomTabel();
    }

    private void aturKolomTabel() {
        TableColumnModel cm = tableDurasiMatkul.getColumnModel();
        StudyMateTheme.ZebraCellRenderer center = new StudyMateTheme.ZebraCellRenderer(SwingConstants.CENTER);
        StudyMateTheme.ZebraCellRenderer right = new StudyMateTheme.ZebraCellRenderer(SwingConstants.RIGHT);

        cm.getColumn(0).setPreferredWidth(170);
        cm.getColumn(1).setPreferredWidth(50);
        cm.getColumn(1).setCellRenderer(center);
        cm.getColumn(2).setPreferredWidth(95);
        cm.getColumn(2).setCellRenderer(right);
        cm.getColumn(3).setPreferredWidth(90);
        cm.getColumn(3).setCellRenderer(right);
        cm.getColumn(4).setPreferredWidth(90);
        cm.getColumn(4).setCellRenderer(right);
        cm.getColumn(5).setPreferredWidth(90);
        cm.getColumn(5).setCellRenderer(center);
        cm.getColumn(6).setPreferredWidth(65);
        cm.getColumn(6).setCellRenderer(right);
        cm.getColumn(7).setPreferredWidth(125);
        cm.getColumn(7).setCellRenderer(new BarPersenRenderer(StudyMateTheme.SUCCESS));
        cm.getColumn(8).setPreferredWidth(125);
        cm.getColumn(8).setCellRenderer(new BarPersenRenderer(StudyMateTheme.PRIMARY));
    }

    // Panel kanan: kartu wawasan & sorotan + grafik jenis sesi + grafik status (bisa digeser atas-bawah)
    private JPanel buatPanelSamping() {
        StudyMateTheme.ScrollablePanel side = new StudyMateTheme.ScrollablePanel();
        side.setBackground(StudyMateTheme.BG_CANVAS);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));

        chartJenisSesi = new StudyMateTheme.HorizontalBarChartPanel("Belum ada data durasi per jenis sesi.");
        chartStatusSesi = new StudyMateTheme.HorizontalBarChartPanel("Belum ada data durasi per status.");

        side.add(bungkusTinggiPas(buatKartuWawasan()));
        side.add(Box.createVerticalStrut(16));
        side.add(bungkusTinggiPas(buatKartuGrafik(
                "Durasi per Jenis Sesi",
                "Teori, Praktikum, Review, Tugas & Quiz.",
                chartJenisSesi
        )));
        side.add(Box.createVerticalStrut(16));
        side.add(bungkusTinggiPas(buatKartuGrafik(
                "Durasi per Status",
                "Selesai, terjadwal, dan terlambat.",
                chartStatusSesi
        )));
        side.add(Box.createVerticalGlue());
        return side;
    }

    // Kartu "Ringkasan & Wawasan": progres realisasi global, sorotan mata kuliah, dan insight cepat
    private JPanel buatKartuWawasan() {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel lblJudul = new JLabel("Ringkasan & Wawasan");
        lblJudul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSub = new JLabel("Diperbarui otomatis mengikuti cakupan data.");
        lblSub.setFont(StudyMateTheme.FONT_CAPTION);
        lblSub.setForeground(StudyMateTheme.TEXT_MUTED);
        head.add(lblJudul);
        head.add(Box.createVerticalStrut(2));
        head.add(lblSub);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        // Blok 1: realisasi durasi global
        StudyMateTheme.RoundedPanel blokRealisasi = new StudyMateTheme.RoundedPanel(
                10, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT
        );
        blokRealisasi.setLayout(new BoxLayout(blokRealisasi, BoxLayout.Y_AXIS));
        blokRealisasi.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        blokRealisasi.setAlignmentX(LEFT_ALIGNMENT);

        JPanel rowReal = new JPanel(new BorderLayout(8, 0));
        rowReal.setOpaque(false);
        rowReal.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lblRealLabel = new JLabel("Realisasi Durasi Belajar");
        lblRealLabel.setFont(StudyMateTheme.FONT_CAPTION);
        lblRealLabel.setForeground(StudyMateTheme.TEXT_MUTED);
        lblRealisasiPersen = new JLabel("0.0%");
        lblRealisasiPersen.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblRealisasiPersen.setForeground(StudyMateTheme.SUCCESS_TEXT);
        rowReal.add(lblRealLabel, BorderLayout.WEST);
        rowReal.add(lblRealisasiPersen, BorderLayout.EAST);

        barRealisasi = new ProgressBarTipis();
        lblRealisasiCaption = new JLabel("0 dari 0 menit telah selesai");
        lblRealisasiCaption.setFont(StudyMateTheme.FONT_CAPTION);
        lblRealisasiCaption.setForeground(StudyMateTheme.TEXT_MUTED);
        lblRealisasiCaption.setAlignmentX(LEFT_ALIGNMENT);

        blokRealisasi.add(rowReal);
        blokRealisasi.add(Box.createVerticalStrut(8));
        blokRealisasi.add(barRealisasi);
        blokRealisasi.add(Box.createVerticalStrut(6));
        blokRealisasi.add(lblRealisasiCaption);

        // Blok 2: sorotan mata kuliah (otomatis baris teratas atau sesuai klik pada tabel)
        StudyMateTheme.RoundedPanel blokSorotan = new StudyMateTheme.RoundedPanel(
                10, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT
        );
        blokSorotan.setLayout(new BoxLayout(blokSorotan, BoxLayout.Y_AXIS));
        blokSorotan.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        blokSorotan.setAlignmentX(LEFT_ALIGNMENT);

        JPanel rowCap = new JPanel(new BorderLayout(8, 0));
        rowCap.setOpaque(false);
        rowCap.setAlignmentX(LEFT_ALIGNMENT);
        lblSorotanCaption = new JLabel("BARIS TERATAS TABEL");
        lblSorotanCaption.setFont(StudyMateTheme.FONT_CAPTION);
        lblSorotanCaption.setForeground(StudyMateTheme.PRIMARY);
        btnLepasSorotan = new StudyMateTheme.ModernButton("Lepas", StudyMateTheme.ButtonVariant.CHIP);
        btnLepasSorotan.setToolTipText("Kembali ke sorotan otomatis");
        btnLepasSorotan.addActionListener(e -> {
            matkulTerpilih = null;
            tableDurasiMatkul.clearSelection();
            perbaruiSorotan();
        });
        rowCap.add(lblSorotanCaption, BorderLayout.WEST);
        rowCap.add(btnLepasSorotan, BorderLayout.EAST);

        lblSorotanNama = new JLabel("-");
        lblSorotanNama.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblSorotanNama.setForeground(StudyMateTheme.TEXT_PRIMARY);
        lblSorotanNama.setAlignmentX(LEFT_ALIGNMENT);

        lblSorotanDetail = new JLabel("Sinkronkan data untuk melihat sorotan.");
        lblSorotanDetail.setFont(StudyMateTheme.FONT_CAPTION);
        lblSorotanDetail.setForeground(StudyMateTheme.TEXT_MUTED);
        lblSorotanDetail.setAlignmentX(LEFT_ALIGNMENT);

        JPanel rowPersen = new JPanel(new BorderLayout(8, 0));
        rowPersen.setOpaque(false);
        rowPersen.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lblPersenLabel = new JLabel("Realisasi mata kuliah ini");
        lblPersenLabel.setFont(StudyMateTheme.FONT_CAPTION);
        lblPersenLabel.setForeground(StudyMateTheme.TEXT_MUTED);
        lblSorotanPersen = new JLabel("0.0%");
        lblSorotanPersen.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblSorotanPersen.setForeground(StudyMateTheme.TEXT_PRIMARY);
        rowPersen.add(lblPersenLabel, BorderLayout.WEST);
        rowPersen.add(lblSorotanPersen, BorderLayout.EAST);
        barSorotan = new ProgressBarTipis();

        blokSorotan.add(rowCap);
        blokSorotan.add(Box.createVerticalStrut(4));
        blokSorotan.add(lblSorotanNama);
        blokSorotan.add(Box.createVerticalStrut(2));
        blokSorotan.add(lblSorotanDetail);
        blokSorotan.add(Box.createVerticalStrut(10));
        blokSorotan.add(rowPersen);
        blokSorotan.add(Box.createVerticalStrut(6));
        blokSorotan.add(barSorotan);

        body.add(blokRealisasi);
        body.add(Box.createVerticalStrut(10));
        body.add(blokSorotan);
        body.add(Box.createVerticalStrut(8));

        lblInfoJenisDominan = buatBarisInfo(body, "Jenis Sesi Dominan", "-");
        lblInfoMatkulTeratas = buatBarisInfo(body, "Mata Kuliah Terlama", "-");
        lblInfoJumlahMatkul = buatBarisInfo(body, "Jumlah Mata Kuliah", "0");
        lblInfoTerlambat = buatBarisInfo(body, "Sesi Terlambat", "0 sesi");
        lblInfoRataBeban = buatBarisInfo(body, "Rata-rata Beban / Sesi", "0.00 poin");

        JLabel lblTips = new JLabel(
                "<html><body style='color:#64748B;'><b>Tips:</b> klik baris tabel untuk menyorot mata kuliah, "
                + "atau ganti chip cakupan untuk membandingkan sesi selesai vs belum.</body></html>"
        );
        lblTips.setFont(StudyMateTheme.FONT_CAPTION);
        lblTips.setAlignmentX(LEFT_ALIGNMENT);
        body.add(Box.createVerticalStrut(8));
        body.add(lblTips);

        card.add(head, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JLabel buatBarisInfo(JPanel container, String label, String nilaiAwal) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(241, 245, 249)),
                BorderFactory.createEmptyBorder(6, 0, 6, 0)
        ));
        row.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblKiri = new JLabel(label);
        lblKiri.setFont(StudyMateTheme.FONT_CAPTION);
        lblKiri.setForeground(StudyMateTheme.TEXT_MUTED);

        JLabel lblKanan = new JLabel(nilaiAwal);
        lblKanan.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblKanan.setForeground(StudyMateTheme.TEXT_PRIMARY);
        lblKanan.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 2));

        row.add(lblKiri, BorderLayout.WEST);
        row.add(lblKanan, BorderLayout.EAST);
        container.add(row);
        return lblKanan;
    }

    private JPanel buatKartuGrafik(String judul, String subjudul, StudyMateTheme.HorizontalBarChartPanel chart) {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSub = new JLabel(subjudul);
        lblSub.setFont(StudyMateTheme.FONT_CAPTION);
        lblSub.setForeground(StudyMateTheme.TEXT_MUTED);
        header.add(lblJudul);
        header.add(Box.createVerticalStrut(3));
        header.add(lblSub);

        card.add(header, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    // ================= INTERAKSI =================

    // Menandai chip yang sedang aktif (cakupan data & urutan) sekaligus memperbarui badge cakupan
    private void perbaruiHighlightChip() {
        for (Map.Entry<String, StudyMateTheme.ModernButton> entry : chipCakupan.entrySet()) {
            entry.getValue().setSelectedChip(entry.getKey().equals(cakupanAktif));
        }
        for (Map.Entry<UrutMatkul, StudyMateTheme.ModernButton> entry : chipUrut.entrySet()) {
            entry.getValue().setSelectedChip(entry.getKey() == urutAktif);
        }
        if (badgeCakupan != null) {
            badgeCakupan.setText("CAKUPAN: " + cakupanAktif);
        }
    }

    private void prosesSegarkan() {
        if (aksiSegarkan != null) {
            tampilkanSedangMemuat();
            aksiSegarkan.run();
        } else {
            renderUlangAnalitik(true);
        }
    }

    // Menyalin ringkasan teks lama belajar ke clipboard sistem
    private void salinRingkasan() {
        if (semuaDataTerbaru.isEmpty() || ringkasanTerakhir.isEmpty()) {
            statusBanner.showMessage(StudyMateTheme.BannerType.WARNING, "Belum ada data lama belajar yang bisa disalin.");
            return;
        }
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(ringkasanTerakhir), null);
            statusBanner.showMessage(
                    StudyMateTheme.BannerType.SUCCESS,
                    "Ringkasan lama belajar (cakupan " + cakupanAktif + ") berhasil disalin ke clipboard."
            );
        } catch (IllegalStateException | HeadlessException ex) {
            statusBanner.showMessage(StudyMateTheme.BannerType.ERROR, "Gagal mengakses clipboard sistem.");
        }
    }

    private AkumulasiMatkul cariMatkulTampil(String nama) {
        if (nama == null) {
            return null;
        }
        for (AkumulasiMatkul am : matkulTampil) {
            if (am.namaMatkul.equals(nama)) {
                return am;
            }
        }
        return null;
    }

    // Memperbarui blok sorotan: mata kuliah yang diklik pada tabel, atau baris teratas jika belum ada pilihan
    private void perbaruiSorotan() {
        AkumulasiMatkul target = cariMatkulTampil(matkulTerpilih);
        boolean dipilih = target != null;
        if (!dipilih) {
            matkulTerpilih = null;
            if (!matkulTampil.isEmpty()) {
                target = matkulTampil.get(0);
            }
        }
        btnLepasSorotan.setVisible(dipilih);

        if (target == null) {
            lblSorotanCaption.setText("BELUM ADA DATA");
            lblSorotanNama.setText("-");
            lblSorotanNama.setToolTipText(null);
            lblSorotanDetail.setText("Tidak ada mata kuliah yang ditampilkan.");
            lblSorotanPersen.setText("0.0%");
            barSorotan.setTarget(0, StudyMateTheme.SUCCESS);
            return;
        }

        double realisasi = (target.totalMenit == 0) ? 0.0 : (target.menitSelesai * 100.0 / target.totalMenit);
        double kontribusi = (totalMenitFilterTerakhir == 0) ? 0.0 : (target.totalMenit * 100.0 / totalMenitFilterTerakhir);

        lblSorotanCaption.setText(dipilih ? "MATA KULIAH TERPILIH" : "BARIS TERATAS TABEL");
        lblSorotanNama.setText(potong(target.namaMatkul, 28));
        lblSorotanNama.setToolTipText(target.namaMatkul);
        lblSorotanDetail.setText(String.format("%d sesi  •  %s  •  %.1f%% dari cakupan",
                target.jumlahSesi, StudyMateTheme.formatDurasiJamMenit(target.totalMenit), kontribusi));
        lblSorotanPersen.setText(String.format("%.1f%%", realisasi));
        barSorotan.setTarget(realisasi, realisasi >= 100.0 ? StudyMateTheme.SUCCESS : StudyMateTheme.PRIMARY);
    }

    private static String potong(String teks, int maks) {
        if (teks == null) {
            return "-";
        }
        return teks.length() <= maks ? teks : teks.substring(0, maks - 1) + "…";
    }

    // ================= API PUBLIK (aman untuk dipanggil dari thread mana pun) =================

    // Menampilkan status loading secara aman di EDT
    public void tampilkanSedangMemuat() {
        SwingUtilities.invokeLater(() -> {
            btnSegarkan.setEnabled(false);
            badgeSinkron.setText("MEMUAT...");
            badgeSinkron.setBadgeColors(StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT);
            statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Menyinkronkan akumulasi lama belajar dari database...");
            revalidate();
            repaint();
        });
    }

    // Menampilkan pesan error database secara aman di EDT
    public void tampilkanError(String pesanError) {
        SwingUtilities.invokeLater(() -> {
            btnSegarkan.setEnabled(true);
            badgeSinkron.setText("GAGAL SINKRON");
            badgeSinkron.setBadgeColors(DANGER_SOFT_LOKAL, StudyMateTheme.DANGER);
            statusBanner.showMessage(StudyMateTheme.BannerType.ERROR, pesanError);
            revalidate();
            repaint();
        });
    }

    // Menerima daftar sesi terbaru dari database dan memperbarui visualisasi pada EDT
    public void tampilkanDataDurasi(List<SesiBelajar> daftarSesi) {
        SwingUtilities.invokeLater(() -> {
            this.semuaDataTerbaru = (daftarSesi != null) ? new ArrayList<>(daftarSesi) : new ArrayList<>();
            this.jamSyncTerakhir = LocalTime.now().format(FORMAT_JAM);
            btnSegarkan.setEnabled(true);
            badgeSinkron.setText("SINKRON " + jamSyncTerakhir);
            badgeSinkron.setBadgeColors(SUCCESS_SOFT_LOKAL, StudyMateTheme.SUCCESS_TEXT);
            renderUlangAnalitik(true);
        });
    }

    // ================= PERHITUNGAN & RENDER =================

    // Menghitung ulang KPI, grafik, tabel, dan wawasan berdasarkan cakupan status, kata pencarian, dan urutan aktif.
    // perbaruiBanner = false dipakai saat hanya mencari/mengurutkan agar pesan banner penting tidak tertimpa.
    private void renderUlangAnalitik(boolean perbaruiBanner) {
        sedangRender = true;
        try {
            hitungDanTampilkan(perbaruiBanner);
        } finally {
            sedangRender = false;
        }
        perbaruiSorotan();

        tableDurasiMatkul.revalidate();
        tableDurasiMatkul.repaint();
        revalidate();
        repaint();
    }

    private void hitungDanTampilkan(boolean perbaruiBanner) {
        String cakupan = cakupanAktif;

        // KPI global selalu menghitung total selesai vs belum dari keseluruhan data
        int totalMenitSemua = 0;
        int menitSelesaiSemua = 0;
        int menitBelumSemua = 0;
        int menitTerjadwalSemua = 0;
        int menitTerlambatSemua = 0;
        int countSelesaiSemua = 0;
        int countTerjadwalSemua = 0;
        int countTerlambatSemua = 0;

        for (SesiBelajar sesi : semuaDataTerbaru) {
            int durasi = sesi.getDurasiMenit();
            totalMenitSemua += durasi;
            if (sesi.isSelesai()) {
                menitSelesaiSemua += durasi;
                countSelesaiSemua++;
            } else {
                menitBelumSemua += durasi;
                if (sesi.isTerlambat()) {
                    menitTerlambatSemua += durasi;
                    countTerlambatSemua++;
                } else {
                    menitTerjadwalSemua += durasi;
                    countTerjadwalSemua++;
                }
            }
        }

        // Perbarui label chip cakupan dengan jumlah sesi
        int countBelumSemua = countTerjadwalSemua + countTerlambatSemua;
        chipCakupan.get("SEMUA").setText("Semua (" + semuaDataTerbaru.size() + ")");
        chipCakupan.get("SELESAI").setText("Selesai (" + countSelesaiSemua + ")");
        chipCakupan.get("BELUM").setText("Belum (" + countBelumSemua + ")");

        // Filter data untuk grafik jenis sesi & mata kuliah sesuai cakupan
        List<SesiBelajar> dataTersaring = new ArrayList<>();
        for (SesiBelajar sesi : semuaDataTerbaru) {
            if ("SELESAI".equals(cakupan) && !sesi.isSelesai()) {
                continue;
            }
            if ("BELUM".equals(cakupan) && sesi.isSelesai()) {
                continue;
            }
            dataTersaring.add(sesi);
        }

        int totalMenitFilter = 0;
        double totalBebanFilter = 0.0;

        Map<JenisSesi, AkumulasiJenis> petaJenis = new EnumMap<>(JenisSesi.class);
        for (JenisSesi js : JenisSesi.values()) {
            petaJenis.put(js, new AkumulasiJenis());
        }

        Map<String, AkumulasiMatkul> petaMatkul = new LinkedHashMap<>();

        for (SesiBelajar sesi : dataTersaring) {
            int durasi = sesi.getDurasiMenit();
            double beban = sesi.hitungBebanBelajar();
            totalMenitFilter += durasi;
            totalBebanFilter += beban;

            AkumulasiJenis aj = petaJenis.get(sesi.getJenisSesiEnum());
            aj.menit += durasi;
            aj.jumlahSesi++;
            aj.beban += beban;

            AkumulasiMatkul am = petaMatkul.computeIfAbsent(sesi.getMataKuliah(), AkumulasiMatkul::new);
            am.jumlahSesi++;
            am.totalMenit += durasi;
            am.totalBeban += beban;
            if (sesi.isSelesai()) {
                am.menitSelesai += durasi;
            } else {
                am.menitBelum += durasi;
            }
        }
        totalMenitFilterTerakhir = totalMenitFilter;

        // Perbarui 4 KPI Card
        double persenSelesaiDurasi = (totalMenitSemua == 0) ? 0.0 : (menitSelesaiSemua * 100.0 / totalMenitSemua);
        int rataMenit = dataTersaring.isEmpty() ? 0 : (int) Math.round((double) totalMenitFilter / dataTersaring.size());

        cardTotalDurasi.setMetric(
                totalMenitFilter + " mnt",
                StudyMateTheme.formatDurasiJamMenit(totalMenitFilter) + " (" + dataTersaring.size() + " sesi)"
        );
        cardDurasiSelesai.setMetric(
                menitSelesaiSemua + " mnt",
                StudyMateTheme.formatDurasiJamMenit(menitSelesaiSemua) + String.format(" (%.1f%%)", persenSelesaiDurasi)
        );
        cardDurasiBelum.setMetric(
                menitBelumSemua + " mnt",
                StudyMateTheme.formatDurasiJamMenit(menitBelumSemua) + " tersisa"
        );
        cardRataDanBeban.setMetric(
                rataMenit + " mnt",
                "Total beban: " + String.format("%.2f poin", totalBebanFilter)
        );

        // Grafik 1: Seluruh 5 Jenis Sesi (TEORI, PRAKTIKUM, REVIEW_UJIAN, TUGAS, QUIZ)
        List<StudyMateTheme.BarItem> itemJenis = new ArrayList<>();
        JenisSesi jenisDominan = null;
        int menitDominan = 0;
        if (totalMenitFilter > 0) {
            for (JenisSesi js : JenisSesi.values()) {
                AkumulasiJenis aj = petaJenis.get(js);
                if (aj.menit > menitDominan) {
                    menitDominan = aj.menit;
                    jenisDominan = js;
                }
                itemJenis.add(buatBarItem(
                        js.getLabelTampil(),
                        aj.menit,
                        totalMenitFilter,
                        aj.jumlahSesi + " sesi  •  Beban " + String.format("%.2f", aj.beban),
                        StudyMateTheme.colorForJenisSesi(js.getKode())
                ));
            }
        }
        chartJenisSesi.setItems(itemJenis);

        // Grafik 2: Status Sesi (selalu menampilkan perbandingan status dari semua data)
        List<StudyMateTheme.BarItem> itemStatus = new ArrayList<>();
        if (totalMenitSemua > 0) {
            itemStatus.add(buatBarItem(
                    "Selesai", menitSelesaiSemua, totalMenitSemua,
                    countSelesaiSemua + " sesi telah diselesaikan",
                    StudyMateTheme.SUCCESS
            ));
            itemStatus.add(buatBarItem(
                    "Belum (Terjadwal)", menitTerjadwalSemua, totalMenitSemua,
                    countTerjadwalSemua + " sesi sesuai jadwal",
                    StudyMateTheme.WARNING
            ));
            itemStatus.add(buatBarItem(
                    "Belum (Terlambat)", menitTerlambatSemua, totalMenitSemua,
                    countTerlambatSemua + " sesi melewati tenggat waktu",
                    StudyMateTheme.DANGER
            ));
        }
        chartStatusSesi.setItems(itemStatus);

        // Daftar mata kuliah lengkap (urut durasi) untuk insight & ringkasan salin
        List<AkumulasiMatkul> daftarLengkap = new ArrayList<>(petaMatkul.values());
        daftarLengkap.sort(Comparator
                .comparingInt((AkumulasiMatkul a) -> a.totalMenit).reversed()
                .thenComparing(a -> a.namaMatkul));

        // Saring berdasarkan kata pencarian lalu urutkan sesuai chip aktif
        String kata = txtCariMatkul.getText().trim().toLowerCase(Locale.ROOT);
        List<AkumulasiMatkul> daftarMatkul = new ArrayList<>();
        for (AkumulasiMatkul am : daftarLengkap) {
            if (kata.isEmpty() || am.namaMatkul.toLowerCase(Locale.ROOT).contains(kata)) {
                daftarMatkul.add(am);
            }
        }
        switch (urutAktif) {
            case NAMA:
                daftarMatkul.sort(Comparator.comparing((AkumulasiMatkul a) -> a.namaMatkul, String.CASE_INSENSITIVE_ORDER));
                break;
            case SESI:
                daftarMatkul.sort(Comparator
                        .comparingInt((AkumulasiMatkul a) -> a.jumlahSesi).reversed()
                        .thenComparing(a -> a.namaMatkul));
                break;
            case DURASI:
            default:
                // Sudah terurut berdasarkan durasi terbesar
                break;
        }
        matkulTampil = daftarMatkul;

        // Grafik 3 + Tabel: Per Mata Kuliah
        List<StudyMateTheme.BarItem> itemMatkul = new ArrayList<>();
        modelDurasiMatkul.setRowCount(0);
        int barisTerpilih = -1;

        for (int i = 0; i < daftarMatkul.size(); i++) {
            AkumulasiMatkul am = daftarMatkul.get(i);
            double kontribusi = (totalMenitFilter == 0) ? 0.0 : (am.totalMenit * 100.0 / totalMenitFilter);
            double realisasi = (am.totalMenit == 0) ? 0.0 : (am.menitSelesai * 100.0 / am.totalMenit);

            itemMatkul.add(new StudyMateTheme.BarItem(
                    am.namaMatkul,
                    am.totalMenit + " mnt (" + StudyMateTheme.formatDurasiJamMenit(am.totalMenit) + ")",
                    String.format("%d sesi  •  Selesai %d mnt  •  Belum %d mnt  •  %.1f%% dari total",
                            am.jumlahSesi, am.menitSelesai, am.menitBelum, kontribusi),
                    am.totalMenit,
                    StudyMateTheme.PRIMARY
            ));

            modelDurasiMatkul.addRow(new Object[]{
                am.namaMatkul,
                am.jumlahSesi,
                am.menitSelesai,
                am.menitBelum,
                am.totalMenit,
                StudyMateTheme.formatDurasiJamMenit(am.totalMenit),
                String.format("%.2f", am.totalBeban),
                realisasi,
                kontribusi
            });

            if (am.namaMatkul.equals(matkulTerpilih)) {
                barisTerpilih = i;
            }
        }
        chartDurasiMatkul.setItems(itemMatkul);

        // Pulihkan pilihan baris setelah tabel diisi ulang
        if (barisTerpilih >= 0) {
            tableDurasiMatkul.setRowSelectionInterval(barisTerpilih, barisTerpilih);
        } else {
            tableDurasiMatkul.clearSelection();
            matkulTerpilih = null;
        }

        // Info jumlah yang tampil
        badgeJumlahMatkul.setText(petaMatkul.size() + " MATA KULIAH");
        lblJumlahTampil.setText("Menampilkan " + daftarMatkul.size() + " dari " + petaMatkul.size() + " mata kuliah"
                + (kata.isEmpty() ? "" : "  •  filter \"" + txtCariMatkul.getText().trim() + "\""));

        // Panel wawasan
        barRealisasi.setTarget(persenSelesaiDurasi, StudyMateTheme.SUCCESS);
        lblRealisasiPersen.setText(String.format("%.1f%%", persenSelesaiDurasi));
        lblRealisasiCaption.setText(menitSelesaiSemua + " dari " + totalMenitSemua + " menit telah selesai");

        lblInfoJenisDominan.setText(jenisDominan == null ? "-" : jenisDominan.getLabelTampil());
        lblInfoMatkulTeratas.setText(daftarLengkap.isEmpty() ? "-" : potong(daftarLengkap.get(0).namaMatkul, 22));
        lblInfoMatkulTeratas.setToolTipText(daftarLengkap.isEmpty() ? null : daftarLengkap.get(0).namaMatkul);
        lblInfoJumlahMatkul.setText(String.valueOf(petaMatkul.size()));
        lblInfoTerlambat.setText(countTerlambatSemua + " sesi");
        lblInfoTerlambat.setForeground(countTerlambatSemua > 0 ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_PRIMARY);
        lblInfoRataBeban.setText(dataTersaring.isEmpty()
                ? "0.00 poin"
                : String.format("%.2f poin", totalBebanFilter / dataTersaring.size()));

        // Teks ringkasan untuk tombol "Salin Ringkasan"
        StringBuilder sb = new StringBuilder();
        sb.append("Ringkasan Lama Belajar (cakupan ").append(cakupan).append(")\n");
        sb.append("Total: ").append(totalMenitFilter).append(" menit (")
                .append(StudyMateTheme.formatDurasiJamMenit(totalMenitFilter)).append(") dari ")
                .append(dataTersaring.size()).append(" sesi\n");
        sb.append("Selesai: ").append(menitSelesaiSemua).append(" menit | Belum: ").append(menitBelumSemua)
                .append(" menit | Realisasi: ").append(String.format("%.1f%%", persenSelesaiDurasi)).append("\n");
        sb.append("Total beban: ").append(String.format("%.2f", totalBebanFilter)).append(" poin\n");
        sb.append("Per mata kuliah:\n");
        for (AkumulasiMatkul am : daftarLengkap) {
            sb.append("- ").append(am.namaMatkul).append(": ").append(am.totalMenit).append(" menit (")
                    .append(StudyMateTheme.formatDurasiJamMenit(am.totalMenit)).append("), ")
                    .append(am.jumlahSesi).append(" sesi\n");
        }
        ringkasanTerakhir = sb.toString();

        // Banner informasi hasil sinkronisasi
        if (perbaruiBanner) {
            if (semuaDataTerbaru.isEmpty()) {
                statusBanner.showMessage(
                        StudyMateTheme.BannerType.WARNING,
                        "Belum ada data sesi belajar untuk dihitung durasinya (sinkronisasi pukul " + jamSyncTerakhir + ")."
                );
            } else {
                statusBanner.showMessage(
                        StudyMateTheme.BannerType.SUCCESS,
                        "Cakupan " + cakupan + ": " + totalMenitFilter + " menit ("
                        + StudyMateTheme.formatDurasiJamMenit(totalMenitFilter) + ") dari "
                        + dataTersaring.size() + " sesi • Sinkronisasi " + jamSyncTerakhir
                );
            }
        }
    }

    private StudyMateTheme.BarItem buatBarItem(String label, int menit, int totalReferensi,
                                               String detail, Color color) {
        double persen = (totalReferensi == 0) ? 0.0 : (menit * 100.0 / totalReferensi);
        String valueText = menit + " mnt (" + StudyMateTheme.formatDurasiJamMenit(menit) + ") - "
                + String.format("%.1f%%", persen);
        return new StudyMateTheme.BarItem(label, valueText, detail, menit, color);
    }

    // ================= KOMPONEN VISUAL INTERNAL =================

    // Progress bar tipis dengan animasi halus saat nilai berubah
    private static class ProgressBarTipis extends JComponent {
        private double tampil = 0.0;
        private double target = 0.0;
        private Color warna = StudyMateTheme.SUCCESS;
        private final javax.swing.Timer animasi;

        ProgressBarTipis() {
            setOpaque(false);
            setPreferredSize(new Dimension(100, 10));
            setMinimumSize(new Dimension(20, 10));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
            setAlignmentX(LEFT_ALIGNMENT);
            animasi = new javax.swing.Timer(16, e -> {
                double selisih = target - tampil;
                if (Math.abs(selisih) < 0.2) {
                    tampil = target;
                    ((javax.swing.Timer) e.getSource()).stop();
                } else {
                    tampil += selisih * 0.18;
                }
                repaint();
            });
        }

        void setTarget(double persen, Color warnaBaru) {
            this.target = Math.max(0.0, Math.min(100.0, persen));
            this.warna = warnaBaru;
            if (!animasi.isRunning()) {
                animasi.start();
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(TRACK_BAR);
            g2.fillRoundRect(0, 0, w, h, h, h);
            int lebar = (int) Math.round(w * tampil / 100.0);
            if (lebar > 0) {
                g2.setColor(warna);
                g2.fillRoundRect(0, 0, Math.max(lebar, h), h, h, h);
            }
            g2.dispose();
        }
    }

    // Ikon bar mini untuk sel tabel (dipadukan dengan teks persen)
    private static class BarIcon implements Icon {
        private static final int LEBAR = 54;
        private static final int TINGGI = 8;
        private final double persen;
        private final Color warna;

        BarIcon(double persen, Color warna) {
            this.persen = Math.max(0.0, Math.min(100.0, persen));
            this.warna = warna;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(TRACK_BAR);
            g2.fillRoundRect(x, y, LEBAR, TINGGI, TINGGI, TINGGI);
            int isi = (int) Math.round(LEBAR * persen / 100.0);
            if (isi > 0) {
                g2.setColor(warna);
                g2.fillRoundRect(x, y, Math.max(isi, TINGGI), TINGGI, TINGGI, TINGGI);
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return LEBAR;
        }

        @Override
        public int getIconHeight() {
            return TINGGI;
        }
    }

    // Renderer sel persen: memakai ZebraCellRenderer agar warna baris & seleksi tetap konsisten, lalu menambah bar mini
    private static class BarPersenRenderer implements TableCellRenderer {
        private final StudyMateTheme.ZebraCellRenderer dasar =
                new StudyMateTheme.ZebraCellRenderer(SwingConstants.LEFT);
        private final Color warna;

        BarPersenRenderer(Color warna) {
            this.warna = warna;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            double persen = (value instanceof Number) ? ((Number) value).doubleValue() : 0.0;
            Component c = dasar.getTableCellRendererComponent(
                    table, String.format("%.1f%%", persen), isSelected, hasFocus, row, column
            );
            if (c instanceof JLabel) {
                JLabel lbl = (JLabel) c;
                lbl.setIcon(new BarIcon(persen, warna));
                lbl.setIconTextGap(8);
                lbl.setHorizontalAlignment(SwingConstants.LEFT);
                lbl.setHorizontalTextPosition(SwingConstants.RIGHT);
            }
            return c;
        }
    }
}