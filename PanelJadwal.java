import java.awt.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List; // Wajib ditulis spesifik agar tidak bentrok dengan java.awt.List
import javax.swing.*;
import javax.swing.table.*;


// Panel halaman Riwayat Sesi Belajar dengan filter 5 jenis sesi, rekap jenis, pencarian, tabel modern, aksi CRUD, dan ringkasan
public class PanelJadwal extends JPanel {

    // Listener untuk mengirim data sesi ke form edit atau meminta muat ulang data
    public interface ListenerPanelJadwal {
        void onMintaMuatUlang(String filterJenis, String filterStatus, String keyword);
        void onPilihEditSesi(SesiBelajar sesi);
        void onAksiSelesai(String pesan);
    }

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JadwalDAO jadwalDAO; // DAO untuk operasi ubah status/hapus
    private final ListenerPanelJadwal listener; // Callback ke MainFrame

    private StudyMateTheme.StatusBanner statusBanner;

    private JComboBox<String> cmbFilterJenis; // Filter jenis sesi (SEMUA + 5 JenisSesi)
    private JComboBox<String> cmbFilterStatus; // Filter status sesi
    private StudyMateTheme.ModernTextField txtCari; // Input kata kunci mata kuliah atau topik
    private StudyMateTheme.ModernButton btnFilter; // Tombol menerapkan filter
    private StudyMateTheme.ModernButton btnResetFilter; // Tombol mengembalikan filter ke awal

    private JPanel panelRekapJenis; // Strip rekap jumlah sesi per jenis (Teori, Praktikum, Review Ujian, Tugas, Quiz)

    private JTable tableJadwal; // Komponen tabel riwayat sesi
    private DefaultTableModel tableModel; // Model data tabel
    private JLabel lblInfoSeleksi; // Informasi baris yang sedang dipilih

    private StudyMateTheme.ModernButton btnToggleStatus; // Tombol menandai SELESAI / BELUM lewat interface DapatDipantau
    private StudyMateTheme.ModernButton btnEdit; // Tombol memuat baris terpilih ke PanelFormSesi
    private StudyMateTheme.ModernButton btnHapus; // Tombol menghapus baris terpilih

    private StudyMateTheme.MetricCard cardTotalSesi;
    private StudyMateTheme.MetricCard cardSesiSelesai;
    private StudyMateTheme.MetricCard cardTerlambat;
    private StudyMateTheme.MetricCard cardDurasiBeban;

    private List<SesiBelajar> dataSaatIni = new ArrayList<>(); // Daftar objek SesiBelajar yang sedang tampil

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

        // Bagian atas: banner status + 4 kartu ringkasan + kartu filter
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

        // Kartu filter & pencarian
        StudyMateTheme.RoundedPanel filterCard = new StudyMateTheme.RoundedPanel();
        filterCard.setLayout(new BorderLayout(10, 0));
        filterCard.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        filterCard.setAlignmentX(LEFT_ALIGNMENT);

        JPanel filterKiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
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
        cmbFilterStatus.setPreferredSize(new Dimension(165, 38));

        JLabel lblJenis = new JLabel("Jenis:");
        lblJenis.setFont(StudyMateTheme.FONT_LABEL);
        lblJenis.setForeground(StudyMateTheme.TEXT_SECONDARY);

        JLabel lblStatus = new JLabel("Status:");
        lblStatus.setFont(StudyMateTheme.FONT_LABEL);
        lblStatus.setForeground(StudyMateTheme.TEXT_SECONDARY);

        JLabel lblCari = new JLabel("Cari:");
        lblCari.setFont(StudyMateTheme.FONT_LABEL);
        lblCari.setForeground(StudyMateTheme.TEXT_SECONDARY);

        filterKiri.add(lblJenis);
        filterKiri.add(cmbFilterJenis);
        filterKiri.add(lblStatus);
        filterKiri.add(cmbFilterStatus);
        filterKiri.add(lblCari);
        filterKiri.add(txtCari);

        JPanel filterKanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterKanan.setOpaque(false);
        btnFilter = new StudyMateTheme.ModernButton("Terapkan Filter", StudyMateTheme.ButtonVariant.PRIMARY);
        btnResetFilter = new StudyMateTheme.ModernButton("Reset", StudyMateTheme.ButtonVariant.SECONDARY);
        filterKanan.add(btnFilter);
        filterKanan.add(btnResetFilter);

        filterCard.add(filterKiri, BorderLayout.CENTER);
        filterCard.add(filterKanan, BorderLayout.EAST);

        topSection.add(statusBanner);
        topSection.add(Box.createVerticalStrut(12));
        topSection.add(gridRingkasan);
        topSection.add(Box.createVerticalStrut(12));
        topSection.add(filterCard);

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
        lblInfoSeleksi = new JLabel("Pilih satu baris untuk ubah status, edit, atau hapus.");
        lblInfoSeleksi.setFont(StudyMateTheme.FONT_CAPTION);
        lblInfoSeleksi.setForeground(StudyMateTheme.TEXT_MUTED);
        tableHeaderRow.add(lblJudulTabel, BorderLayout.WEST);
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
        tableJadwal = new JTable(tableModel) {
            @Override
            public String getToolTipText(java.awt.event.MouseEvent e) {
                int row = rowAtPoint(e.getPoint());
                int col = columnAtPoint(e.getPoint());
                if (row >= 0 && col >= 0) {
                    Object val = getValueAt(row, col);
                    return val != null ? val.toString() : null;
                }
                return super.getToolTipText(e);
            }
        };
        tableJadwal.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        StudyMateTheme.styleTable(tableJadwal);
        aturKolomTabel();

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
        btnToggleStatus = new StudyMateTheme.ModernButton("Ubah Status (Selesai / Belum)", StudyMateTheme.ButtonVariant.SUCCESS);
        btnEdit = new StudyMateTheme.ModernButton("Edit Terpilih", StudyMateTheme.ButtonVariant.SECONDARY);
        btnHapus = new StudyMateTheme.ModernButton("Hapus Terpilih", StudyMateTheme.ButtonVariant.DANGER);

        grupKiri.add(btnToggleStatus);
        grupKiri.add(btnEdit);
        grupKiri.add(btnHapus);

        panelAksi.add(grupKiri, BorderLayout.WEST);

        tableCard.add(tableHeaderWrap, BorderLayout.NORTH);
        tableCard.add(scrollTabel, BorderLayout.CENTER);
        tableCard.add(panelAksi, BorderLayout.SOUTH);

        add(tableCard, BorderLayout.CENTER);

        // Listener seleksi baris tabel untuk memperbarui keterangan seleksi
        tableJadwal.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                perbaruiStatusSeleksi();
            }
        });

        // Event filter & pencarian (termasuk tekan Enter pada kolom cari)
        btnFilter.addActionListener(e -> mintaMuatData());
        txtCari.addActionListener(e -> mintaMuatData());

        btnResetFilter.addActionListener(e -> {
            cmbFilterJenis.setSelectedIndex(0);
            cmbFilterStatus.setSelectedIndex(0);
            txtCari.setText("");
            mintaMuatData();
        });

        btnToggleStatus.addActionListener(e -> prosesUbahStatus());
        btnEdit.addActionListener(e -> prosesEdit());
        btnHapus.addActionListener(e -> prosesHapus());

        perbaruiStatusSeleksi();
    }

    // Mengatur lebar kolom dan renderer khusus badge/perataan angka
    private void aturKolomTabel() {
        TableColumnModel cm = tableJadwal.getColumnModel();
        StudyMateTheme.ZebraCellRenderer centerRenderer = new StudyMateTheme.ZebraCellRenderer(SwingConstants.CENTER);
        StudyMateTheme.ZebraCellRenderer rightRenderer = new StudyMateTheme.ZebraCellRenderer(SwingConstants.RIGHT);

        cm.getColumn(0).setPreferredWidth(44);
        cm.getColumn(0).setMaxWidth(56);
        cm.getColumn(0).setCellRenderer(centerRenderer);

        cm.getColumn(1).setPreferredWidth(150);
        cm.getColumn(2).setPreferredWidth(175);

        cm.getColumn(3).setPreferredWidth(116);
        cm.getColumn(3).setMinWidth(106);
        cm.getColumn(3).setCellRenderer(new StudyMateTheme.BadgeCellRenderer(false));

        cm.getColumn(4).setPreferredWidth(134);
        cm.getColumn(4).setMinWidth(124);
        cm.getColumn(4).setCellRenderer(centerRenderer);

        cm.getColumn(5).setPreferredWidth(84);
        cm.getColumn(5).setMinWidth(76);
        cm.getColumn(5).setCellRenderer(rightRenderer);

        cm.getColumn(6).setPreferredWidth(70);
        cm.getColumn(6).setMinWidth(64);
        cm.getColumn(6).setCellRenderer(rightRenderer);

        cm.getColumn(7).setPreferredWidth(150);

        cm.getColumn(8).setPreferredWidth(112);
        cm.getColumn(8).setMinWidth(104);
        cm.getColumn(8).setCellRenderer(new StudyMateTheme.BadgeCellRenderer(true));
    }

    private void perbaruiRekapJenis(Map<JenisSesi, Integer> hitungJenis) {
        panelRekapJenis.removeAll();
        JLabel lblJudulRekap = new JLabel("Rekap Jenis:");
        lblJudulRekap.setFont(StudyMateTheme.FONT_CAPTION);
        lblJudulRekap.setForeground(StudyMateTheme.TEXT_MUTED);
        panelRekapJenis.add(lblJudulRekap);

        for (JenisSesi js : JenisSesi.values()) {
            int jml = hitungJenis.getOrDefault(js, 0);
            StudyMateTheme.PillBadge pill = new StudyMateTheme.PillBadge(
                    js.getLabelTampil() + ": " + jml,
                    StudyMateTheme.softColorForJenisSesi(js.getKode()),
                    StudyMateTheme.textColorForJenisSesi(js.getKode())
            );
            panelRekapJenis.add(pill);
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
            statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Memuat data riwayat sesi belajar terbaru dari database...");
            revalidate();
            repaint();
        });
    }

    // Menampilkan pesan error database secara informatif pada EDT
    public void tampilkanError(String pesanError) {
        SwingUtilities.invokeLater(() -> {
            statusBanner.showMessage(StudyMateTheme.BannerType.ERROR, pesanError);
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
            this.dataSaatIni = (daftarSesi != null) ? new ArrayList<>(daftarSesi) : new ArrayList<>();
            tableModel.setRowCount(0);

            int jumlahSelesai = 0;
            int jumlahTerlambat = 0;
            int totalDurasi = 0;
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
                } else if (sesi.isTerlambat()) {
                    jumlahTerlambat++;
                }
            }

            perbaruiRekapJenis(hitungJenis);

            totalBeban = Math.round(totalBeban * 100.0) / 100.0;
            int total = dataSaatIni.size();
            double persenSelesai = (total == 0) ? 0.0 : (jumlahSelesai * 100.0 / total);

            cardTotalSesi.setMetric(String.valueOf(total), total == 0 ? "Belum ada sesi cocok" : "Sesi terdaftar pada filter ini");
            cardSesiSelesai.setMetric(String.valueOf(jumlahSelesai), String.format("%.1f%% dari sesi tampil", persenSelesai));
            cardTerlambat.setMetric(
                    String.valueOf(jumlahTerlambat),
                    jumlahTerlambat == 0 ? "Tidak ada sesi terlambat" : "Lewat tenggat & belum selesai"
            );
            cardTerlambat.setAccentColor(jumlahTerlambat == 0 ? StudyMateTheme.SUCCESS : StudyMateTheme.DANGER);
            cardDurasiBeban.setMetric(
                    totalDurasi + " mnt",
                    StudyMateTheme.formatDurasiJamMenit(totalDurasi) + " | Beban: " + String.format("%.2f", totalBeban)
            );

            String jamSync = LocalTime.now().format(FORMAT_JAM);
            if (total == 0) {
                statusBanner.showMessage(
                        StudyMateTheme.BannerType.WARNING,
                        "Tidak ditemukan sesi belajar sesuai filter saat ini (sinkronisasi pukul " + jamSync + ")."
                );
            } else {
                statusBanner.showMessage(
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
            statusBanner.showMessage(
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

        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Memperbarui status sesi #" + sesi.getIdSesi() + "...");

        SimpanSesiRunnable task = new SimpanSesiRunnable(
                jadwalDAO,
                SimpanSesiRunnable.ModeAksi.UBAH_STATUS,
                sesi.getIdSesi(),
                sesi.getStatus(),
                pesan -> SwingUtilities.invokeLater(() -> {
                    statusBanner.showMessage(StudyMateTheme.BannerType.SUCCESS, pesan);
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
            statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Menghapus sesi #" + sesi.getIdSesi() + "...");
            SimpanSesiRunnable task = new SimpanSesiRunnable(
                    jadwalDAO,
                    SimpanSesiRunnable.ModeAksi.HAPUS,
                    sesi.getIdSesi(),
                    null,
                    pesan -> SwingUtilities.invokeLater(() -> {
                        statusBanner.showMessage(StudyMateTheme.BannerType.SUCCESS, pesan);
                        if (listener != null) {
                            listener.onAksiSelesai(pesan);
                        }
                    }),
                    pesanError -> SwingUtilities.invokeLater(() -> tampilkanError(pesanError))
            );
            new Thread(task).start();
        }
    }
}
