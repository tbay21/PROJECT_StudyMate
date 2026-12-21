import java.awt.*;
import java.awt.event.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.*;

// Panel halaman Riwayat Sesi Belajar: filter jenis/status/kata kunci, rekap chip, tabel modern, aksi CRUD
public class PanelJadwal extends JPanel {

    public interface ListenerPanelJadwal {
        void onMintaMuatUlang(String filterJenis, String filterStatus, String keyword);
        void onPilihEditSesi(SesiBelajar sesi);
        void onAksiSelesai(String pesan);
    }

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String LABEL_STATUS_NETRAL = "Ubah Status";
    private static final String LABEL_TANDAI_SELESAI = "Tandai Selesai";
    private static final String LABEL_TANDAI_BELUM = "Tandai Belum Selesai";

    private final JadwalDAO jadwalDAO;
    private final ListenerPanelJadwal listener;

    private StudyMateTheme.StatusBanner statusBanner;
    private JComboBox<String> cmbFilterJenis;
    private JComboBox<String> cmbFilterStatus;
    private StudyMateTheme.ModernTextField txtCari;
    private JPanel panelRekapJenis;
    private final Map<JenisSesi, StudyMateTheme.ModernButton> chipJenisMap = new LinkedHashMap<>();

    private JTable tableJadwal;
    private DefaultTableModel tableModel;
    private JLabel lblInfoSeleksi;
    private StudyMateTheme.PillBadge pillJumlah;

    private StudyMateTheme.ModernButton btnToggleStatus;
    private StudyMateTheme.ModernButton btnEdit;
    private StudyMateTheme.ModernButton btnHapus;

    private StudyMateTheme.MetricCard cardTotalSesi;
    private StudyMateTheme.MetricCard cardSesiSelesai;
    private StudyMateTheme.MetricCard cardTerlambat;
    private StudyMateTheme.MetricCard cardDurasiBeban;

    private List<SesiBelajar> dataSaatIni = new ArrayList<>();

    public PanelJadwal(JadwalDAO jadwalDAO, ListenerPanelJadwal listener) {
        this.jadwalDAO = jadwalDAO;
        this.listener = listener;
        initKomponen();
    }

    private void initKomponen() {
        setLayout(new BorderLayout(0, 14));
        setBackground(StudyMateTheme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));

        // Bagian atas: banner + KPI + kartu filter
        JPanel topSection = new JPanel();
        topSection.setOpaque(false);
        topSection.setLayout(new BoxLayout(topSection, BoxLayout.Y_AXIS));

        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.setAlignmentX(LEFT_ALIGNMENT);
        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Mempersiapkan daftar riwayat sesi belajar...");

        JPanel gridRingkasan = new JPanel(new GridLayout(1, 4, 14, 0));
        gridRingkasan.setOpaque(false);
        gridRingkasan.setAlignmentX(LEFT_ALIGNMENT);
        cardTotalSesi = new StudyMateTheme.MetricCard("Total Sesi Tampil", "0", "Sesuai filter aktif", StudyMateTheme.PRIMARY);
        cardSesiSelesai = new StudyMateTheme.MetricCard("Sesi Selesai", "0", "0% selesai", StudyMateTheme.SUCCESS);
        cardTerlambat = new StudyMateTheme.MetricCard("Terlambat", "0", "Perlu segera diselesaikan", StudyMateTheme.DANGER);
        cardDurasiBeban = new StudyMateTheme.MetricCard("Total Durasi", "0 mnt", "Beban belajar: 0.00", StudyMateTheme.INFO);
        gridRingkasan.add(cardTotalSesi);
        gridRingkasan.add(cardSesiSelesai);
        gridRingkasan.add(cardTerlambat);
        gridRingkasan.add(cardDurasiBeban);

        topSection.add(statusBanner);
        topSection.add(Box.createVerticalStrut(12));
        topSection.add(gridRingkasan);
        topSection.add(Box.createVerticalStrut(12));
        topSection.add(buatKartuFilter());
        add(topSection, BorderLayout.NORTH);

        // Bagian tengah: kartu tabel riwayat + bar aksi
        add(buatKartuTabel(), BorderLayout.CENTER);
        perbaruiStatusSeleksi();
    }

    private JPanel buatKartuFilter() {
        StudyMateTheme.RoundedPanel filterCard = new StudyMateTheme.RoundedPanel();
        filterCard.setAlignmentX(LEFT_ALIGNMENT);
        filterCard.setLayout(new BorderLayout(10, 0));
        filterCard.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JPanel filterKiri = new JPanel();
        filterKiri.setLayout(new BoxLayout(filterKiri, BoxLayout.X_AXIS));
        filterKiri.setOpaque(false);

        cmbFilterJenis = new JComboBox<>(JenisSesi.semuaKodeDenganSemua());
        cmbFilterStatus = new JComboBox<>(new String[]{"SEMUA", "BELUM", "SELESAI"});
        txtCari = new StudyMateTheme.ModernTextField(16, "Cari mata kuliah / topik...");
        txtCari.setPreferredSize(new Dimension(210, 38));

        StudyMateTheme.styleComboBox(cmbFilterJenis);
        StudyMateTheme.applyJenisSesiComboRenderer(cmbFilterJenis);
        cmbFilterJenis.setPreferredSize(new Dimension(180, 38));

        StudyMateTheme.styleComboBox(cmbFilterStatus);
        StudyMateTheme.applyStatusComboRenderer(cmbFilterStatus);
        cmbFilterStatus.setPreferredSize(new Dimension(185, 38));

        for (JComponent k : new JComponent[]{cmbFilterJenis, cmbFilterStatus, txtCari}) {
            Dimension pref = k.getPreferredSize();
            k.setMaximumSize(pref);
            k.setMinimumSize(new Dimension(110, pref.height));
        }

        tambahLabelFilter(filterKiri, "Jenis:", cmbFilterJenis);
        filterKiri.add(Box.createHorizontalStrut(14));
        tambahLabelFilter(filterKiri, "Status:", cmbFilterStatus);
        filterKiri.add(Box.createHorizontalStrut(14));
        tambahLabelFilter(filterKiri, "Cari:", txtCari);
        filterKiri.add(Box.createHorizontalGlue());

        JPanel filterKanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterKanan.setOpaque(false);
        StudyMateTheme.ModernButton btnFilter = new StudyMateTheme.ModernButton("Terapkan Filter", StudyMateTheme.ButtonVariant.PRIMARY);
        StudyMateTheme.ModernButton btnReset = new StudyMateTheme.ModernButton("Reset", StudyMateTheme.ButtonVariant.SECONDARY);
        filterKanan.add(btnFilter);
        filterKanan.add(btnReset);

        btnFilter.addActionListener(e -> mintaMuatData());
        txtCari.addActionListener(e -> mintaMuatData());
        btnReset.addActionListener(e -> {
            cmbFilterJenis.setSelectedIndex(0);
            cmbFilterStatus.setSelectedIndex(0);
            txtCari.setText("");
            mintaMuatData();
        });

        filterCard.add(filterKiri, BorderLayout.CENTER);
        filterCard.add(filterKanan, BorderLayout.EAST);
        return filterCard;
    }

    private void tambahLabelFilter(JPanel container, String teks, JComponent input) {
        JLabel lbl = new JLabel(teks);
        lbl.setFont(StudyMateTheme.FONT_LABEL);
        lbl.setForeground(StudyMateTheme.TEXT_SECONDARY);
        container.add(lbl);
        container.add(Box.createHorizontalStrut(8));
        container.add(input);
    }

    private JPanel buatKartuTabel() {
        StudyMateTheme.RoundedPanel tableCard = new StudyMateTheme.RoundedPanel();
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.setBorder(BorderFactory.createEmptyBorder(16, 16, 14, 16));

        JPanel headerWrap = new JPanel();
        headerWrap.setOpaque(false);
        headerWrap.setLayout(new BoxLayout(headerWrap, BoxLayout.Y_AXIS));

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        headerRow.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblJudul = new JLabel("Daftar Riwayat Sesi Belajar");
        lblJudul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        pillJumlah = new StudyMateTheme.PillBadge("0 sesi", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);

        JPanel judulKiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        judulKiri.setOpaque(false);
        judulKiri.add(lblJudul);
        judulKiri.add(pillJumlah);

        lblInfoSeleksi = new JLabel("Pilih satu baris untuk ubah status, edit, atau hapus.");
        lblInfoSeleksi.setFont(StudyMateTheme.FONT_CAPTION);
        lblInfoSeleksi.setForeground(StudyMateTheme.TEXT_MUTED);
        headerRow.add(judulKiri, BorderLayout.WEST);
        headerRow.add(lblInfoSeleksi, BorderLayout.EAST);

        panelRekapJenis = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        panelRekapJenis.setOpaque(false);
        panelRekapJenis.setAlignmentX(LEFT_ALIGNMENT);
        for (JenisSesi js : JenisSesi.values()) {
            StudyMateTheme.ModernButton chip = new StudyMateTheme.ModernButton(js.getLabelTampil() + " (0)", StudyMateTheme.ButtonVariant.CHIP);
            chip.addActionListener(e -> {
                Object aktif = cmbFilterJenis.getSelectedItem();
                cmbFilterJenis.setSelectedItem(js.getKode().equals(aktif) ? "SEMUA" : js.getKode());
                mintaMuatData();
            });
            chipJenisMap.put(js, chip);
            panelRekapJenis.add(chip);
        }

        headerWrap.add(headerRow);
        headerWrap.add(Box.createVerticalStrut(6));
        headerWrap.add(panelRekapJenis);

        String[] kolom = {"ID", "Mata Kuliah", "Topik", "Jenis Sesi", "Tenggat", "Durasi", "Beban", "Detail Khusus", "Status"};
        tableModel = new DefaultTableModel(kolom, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        tableJadwal = new JTable(tableModel) {
            @Override
            public String getToolTipText(MouseEvent e) {
                int r = rowAtPoint(e.getPoint()), c = columnAtPoint(e.getPoint());
                if (r < 0 || c < 0) return null;
                Object val = getValueAt(r, c);
                return (val == null || val.toString().isEmpty()) ? null : val.toString();
            }
        };
        tableJadwal.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        StudyMateTheme.styleTable(tableJadwal);
        aturKolomTabel();

        tableJadwal.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) perbaruiStatusSeleksi();
        });
        tableJadwal.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tableJadwal.getSelectedRow() >= 0) prosesEdit();
            }
        });

        JScrollPane scrollTabel = new JScrollPane(tableJadwal);
        StudyMateTheme.styleScrollPane(scrollTabel);

        JPanel panelAksi = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        panelAksi.setOpaque(false);
        panelAksi.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudyMateTheme.BORDER_SOFT),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)
        ));
        btnToggleStatus = new StudyMateTheme.ModernButton(LABEL_STATUS_NETRAL, StudyMateTheme.ButtonVariant.SUCCESS);
        btnEdit = new StudyMateTheme.ModernButton("Edit Terpilih", StudyMateTheme.ButtonVariant.SECONDARY);
        btnHapus = new StudyMateTheme.ModernButton("Hapus Terpilih", StudyMateTheme.ButtonVariant.DANGER);

        int lebarStatus = 0;
        for (String lbl : new String[]{LABEL_STATUS_NETRAL, LABEL_TANDAI_SELESAI, LABEL_TANDAI_BELUM}) {
            btnToggleStatus.setText(lbl);
            lebarStatus = Math.max(lebarStatus, btnToggleStatus.getPreferredSize().width);
        }
        btnToggleStatus.setText(LABEL_STATUS_NETRAL);
        btnToggleStatus.setPreferredSize(new Dimension(lebarStatus, btnToggleStatus.getPreferredSize().height));

        btnToggleStatus.addActionListener(e -> prosesUbahStatus());
        btnEdit.addActionListener(e -> prosesEdit());
        btnHapus.addActionListener(e -> prosesHapus());

        panelAksi.add(btnToggleStatus);
        panelAksi.add(btnEdit);
        panelAksi.add(btnHapus);

        tableCard.add(headerWrap, BorderLayout.NORTH);
        tableCard.add(scrollTabel, BorderLayout.CENTER);
        tableCard.add(panelAksi, BorderLayout.SOUTH);
        return tableCard;
    }

    private void aturKolomTabel() {
        int[] lebar = {52, 165, 220, 125, 130, 82, 74, 210, 115};
        TableColumnModel cm = tableJadwal.getColumnModel();
        for (int i = 0; i < lebar.length; i++) {
            cm.getColumn(i).setPreferredWidth(lebar[i]);
        }
        cm.getColumn(0).setMaxWidth(64);
        cm.getColumn(0).setCellRenderer(new StudyMateTheme.ZebraCellRenderer(SwingConstants.CENTER));
        cm.getColumn(3).setCellRenderer(new StudyMateTheme.BadgeCellRenderer(false));
        cm.getColumn(4).setCellRenderer(new StudyMateTheme.ZebraCellRenderer(SwingConstants.CENTER));
        cm.getColumn(5).setCellRenderer(new StudyMateTheme.ZebraCellRenderer(SwingConstants.RIGHT));
        cm.getColumn(6).setCellRenderer(new StudyMateTheme.ZebraCellRenderer(SwingConstants.RIGHT));
        cm.getColumn(8).setCellRenderer(new StudyMateTheme.BadgeCellRenderer(true));
    }

    private void perbaruiRekapJenis(Map<JenisSesi, Integer> hitungJenis) {
        Object jenisTerpilih = cmbFilterJenis.getSelectedItem();
        for (Map.Entry<JenisSesi, StudyMateTheme.ModernButton> entry : chipJenisMap.entrySet()) {
            JenisSesi js = entry.getKey();
            int jumlah = hitungJenis.getOrDefault(js, 0);
            entry.getValue().setText(js.getLabelTampil() + " (" + jumlah + ")");
            entry.getValue().setSelectedChip(js.getKode().equals(jenisTerpilih));
        }
    }

    private void perbaruiStatusSeleksi() {
        int row = tableJadwal.getSelectedRow();
        boolean ada = (row >= 0 && row < dataSaatIni.size());
        btnToggleStatus.setEnabled(ada);
        btnEdit.setEnabled(ada);
        btnHapus.setEnabled(ada);

        if (ada) {
            SesiBelajar sesi = dataSaatIni.get(row);
            DapatDipantau pantauan = sesi;
            btnToggleStatus.setText(pantauan.isSelesai() ? LABEL_TANDAI_BELUM : LABEL_TANDAI_SELESAI);
            lblInfoSeleksi.setText("Terpilih: #" + sesi.getIdSesi() + " - " + sesi.getMataKuliah() + " (" + sesi.getTopik() + ")");
            lblInfoSeleksi.setForeground(StudyMateTheme.PRIMARY);
        } else {
            btnToggleStatus.setText(LABEL_STATUS_NETRAL);
            lblInfoSeleksi.setText("Pilih satu baris untuk ubah status, edit, atau hapus.");
            lblInfoSeleksi.setForeground(StudyMateTheme.TEXT_MUTED);
        }
    }

    public void tampilkanSedangMemuat() {
        SwingUtilities.invokeLater(() ->
                statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Memuat data riwayat sesi belajar terbaru dari database..."));
    }

    public void tampilkanError(String pesanError) {
        SwingUtilities.invokeLater(() ->
                statusBanner.showMessage(StudyMateTheme.BannerType.ERROR, pesanError));
    }

    public void mintaMuatData() {
        if (listener != null) {
            tampilkanSedangMemuat();
            listener.onMintaMuatUlang(
                    (String) cmbFilterJenis.getSelectedItem(),
                    (String) cmbFilterStatus.getSelectedItem(),
                    txtCari.getText()
            );
        }
    }

    public void tampilkanDaftarSesi(List<SesiBelajar> daftarSesi) {
        SwingUtilities.invokeLater(() -> {
            this.dataSaatIni = (daftarSesi != null) ? new ArrayList<>(daftarSesi) : new ArrayList<>();
            tableModel.setRowCount(0);

            int jumlahSelesai = 0, jumlahTerlambat = 0, jumlahBelum = 0, totalDurasi = 0, durasiSelesai = 0;
            double totalBeban = 0.0;
            Map<JenisSesi, Integer> hitungJenis = new LinkedHashMap<>();

            for (SesiBelajar sesi : dataSaatIni) {
                DapatDipantau pantauan = sesi;
                double beban = sesi.hitungBebanBelajar();
                JenisSesi js = sesi.getJenisSesiEnum();
                hitungJenis.put(js, hitungJenis.getOrDefault(js, 0) + 1);

                tableModel.addRow(new Object[]{
                    sesi.getIdSesi(),
                    sesi.getMataKuliah(),
                    sesi.getTopik(),
                    sesi.getJenisSesi(),
                    sesi.getTenggatWaktu().format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS),
                    sesi.getDurasiMenit() + " mnt",
                    String.format("%.2f", beban),
                    sesi.getLabelDetailKhusus(),
                    pantauan.getRingkasanStatus()
                });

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
            int total = dataSaatIni.size();
            double persenSelesai = (total == 0) ? 0.0 : (jumlahSelesai * 100.0 / total);

            pillJumlah.setText(total + " sesi");
            cardTotalSesi.setMetric(String.valueOf(total), total == 0 ? "Belum ada sesi cocok" : "Sesi terdaftar pada filter ini");
            cardSesiSelesai.setMetric(String.valueOf(jumlahSelesai), String.format("%.1f%% dari sesi tampil", persenSelesai));
            cardTerlambat.setMetric(String.valueOf(jumlahTerlambat),
                    jumlahTerlambat == 0 ? "Tidak ada sesi terlambat" : "Lewat tenggat & belum selesai");
            cardTerlambat.setAccentColor(jumlahTerlambat == 0 ? StudyMateTheme.SUCCESS : StudyMateTheme.DANGER);
            cardDurasiBeban.setMetric(totalDurasi + " mnt",
                    StudyMateTheme.formatDurasiJamMenit(totalDurasi) + " | Beban: " + String.format("%.2f", totalBeban));

            cardTotalSesi.setToolTipText("Selesai " + jumlahSelesai + ", belum " + jumlahBelum + ", terlambat " + jumlahTerlambat);
            cardDurasiBeban.setToolTipText("Durasi sesi selesai: " + durasiSelesai + " dari " + totalDurasi + " mnt");

            String jamSync = LocalTime.now().format(FORMAT_JAM);
            statusBanner.showMessage(
                    total == 0 ? StudyMateTheme.BannerType.WARNING : StudyMateTheme.BannerType.SUCCESS,
                    total == 0
                            ? "Tidak ditemukan sesi belajar sesuai filter saat ini (sinkronisasi pukul " + jamSync + ")."
                            : "Menampilkan " + total + " sesi belajar terbaru dari database (sinkronisasi pukul " + jamSync + ")."
            );
            perbaruiStatusSeleksi();
        });
    }

    private SesiBelajar ambilSesiTerpilih() {
        int row = tableJadwal.getSelectedRow();
        if (row < 0 || row >= dataSaatIni.size()) {
            statusBanner.showMessage(StudyMateTheme.BannerType.WARNING, "Silakan pilih salah satu baris pada tabel terlebih dahulu.");
            return null;
        }
        return dataSaatIni.get(row);
    }

    private void prosesUbahStatus() {
        SesiBelajar sesi = ambilSesiTerpilih();
        if (sesi == null) return;

        DapatDipantau pantauan = sesi;
        if (pantauan.isSelesai()) pantauan.tandaiBelumSelesai();
        else pantauan.tandaiSelesai();

        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Memperbarui status sesi #" + sesi.getIdSesi() + "...");
        new Thread(new SimpanSesiRunnable(
                jadwalDAO, SimpanSesiRunnable.ModeAksi.UBAH_STATUS, sesi.getIdSesi(), sesi.getStatus(),
                pesan -> SwingUtilities.invokeLater(() -> {
                    statusBanner.showMessage(StudyMateTheme.BannerType.SUCCESS, pesan);
                    if (listener != null) listener.onAksiSelesai(pesan);
                }),
                pesanError -> SwingUtilities.invokeLater(() -> tampilkanError(pesanError))
        )).start();
    }

    private void prosesEdit() {
        SesiBelajar sesi = ambilSesiTerpilih();
        if (sesi != null && listener != null) listener.onPilihEditSesi(sesi);
    }

    private void prosesHapus() {
        SesiBelajar sesi = ambilSesiTerpilih();
        if (sesi == null) return;
        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Hapus sesi \"" + sesi.getTopik() + "\" pada mata kuliah " + sesi.getMataKuliah() + "?",
                "Konfirmasi Hapus Sesi", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (konfirmasi != JOptionPane.YES_OPTION) return;

        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Menghapus sesi #" + sesi.getIdSesi() + "...");
        new Thread(new SimpanSesiRunnable(
                jadwalDAO, SimpanSesiRunnable.ModeAksi.HAPUS, sesi.getIdSesi(), null,
                pesan -> SwingUtilities.invokeLater(() -> {
                    statusBanner.showMessage(StudyMateTheme.BannerType.SUCCESS, pesan);
                    if (listener != null) listener.onAksiSelesai(pesan);
                }),
                pesanError -> SwingUtilities.invokeLater(() -> tampilkanError(pesanError))
        )).start();
    }
}
