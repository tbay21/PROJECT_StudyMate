import java.awt.BorderLayout; // Mengimpor BorderLayout untuk tata letak panel jadwal
import java.awt.FlowLayout; // Mengimpor FlowLayout untuk bar filter dan tombol aksi
import java.awt.GridLayout; // Mengimpor GridLayout untuk panel ringkasan progres
import java.util.ArrayList; // Mengimpor ArrayList untuk menyimpan salinan daftar sesi aktif
import java.util.List; // Mengimpor List
import javax.swing.BorderFactory; // Mengimpor BorderFactory untuk border dan judul bagian
import javax.swing.JButton; // Mengimpor JButton untuk tombol aksi tabel & filter
import javax.swing.JComboBox; // Mengimpor JComboBox untuk filter jenis dan status
import javax.swing.JLabel; // Mengimpor JLabel untuk label filter & ringkasan
import javax.swing.JOptionPane; // Mengimpor JOptionPane untuk konfirmasi & informasi
import javax.swing.JPanel; // Mengimpor JPanel
import javax.swing.JScrollPane; // Mengimpor JScrollPane agar tabel bisa di-scroll
import javax.swing.JTable; // Mengimpor JTable untuk menampilkan data sesi belajar
import javax.swing.JTextField; // Mengimpor JTextField untuk pencarian kata kunci
import javax.swing.table.DefaultTableModel; // Mengimpor DefaultTableModel untuk mengelola baris & kolom JTable

// Panel utama sisi kanan/bawah yang memuat filter, JTable jadwal, tombol aksi, dan ringkasan progres
public class PanelJadwal extends JPanel {

    // Listener untuk mengirim data sesi ke form edit atau meminta muat ulang data
    public interface ListenerPanelJadwal {
        void onMintaMuatUlang(String filterJenis, String filterStatus, String keyword);
        void onPilihEditSesi(SesiBelajar sesi);
        void onAksiSelesai(String pesan);
    }

    private final JadwalDAO jadwalDAO; // DAO untuk operasi ubah status/hapus
    private final ListenerPanelJadwal listener; // Callback ke MainFrame

    private JComboBox<String> cmbFilterJenis; // Filter jenis sesi
    private JComboBox<String> cmbFilterStatus; // Filter status sesi
    private JTextField txtCari; // Input kata kunci mata kuliah atau topik
    private JButton btnFilter; // Tombol menerapkan filter
    private JButton btnResetFilter; // Tombol mengembalikan filter ke awal

    private JTable tableJadwal; // Komponen tabel jadwal
    private DefaultTableModel tableModel; // Model data tabel

    private JButton btnToggleStatus; // Tombol menandai SELESAI / BELUM lewat interface DapatDipantau
    private JButton btnEdit; // Tombol memuat baris terpilih ke PanelFormSesi
    private JButton btnHapus; // Tombol menghapus baris terpilih

    private JLabel lblTotalSesi; // Ringkasan jumlah seluruh sesi tampil
    private JLabel lblSesiSelesai; // Ringkasan jumlah sesi berstatus SELESAI
    private JLabel lblSesiTerlambat; // Ringkasan jumlah sesi yang terlambat
    private JLabel lblTotalDurasi; // Ringkasan total durasi dalam menit
    private JLabel lblTotalBeban; // Ringkasan total beban belajar polimorfik

    private List<SesiBelajar> dataSaatIni = new ArrayList<>(); // Menyimpan daftar objek SesiBelajar yang sedang tampil

    // Constructor panel jadwal
    public PanelJadwal(JadwalDAO jadwalDAO, ListenerPanelJadwal listener) {
        this.jadwalDAO = jadwalDAO;
        this.listener = listener;
        initKomponen();
    }

    // Membangun panel filter, JTable, tombol aksi, dan panel ringkasan progres
    private void initKomponen() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createTitledBorder("Daftar Jadwal & Pemantauan Progres"));

        // Bagian atas: panel filter dan pencarian
        JPanel panelFilter = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        cmbFilterJenis = new JComboBox<>(new String[]{"SEMUA", "TEORI", "PRAKTIKUM", "REVIEW_UJIAN"});
        cmbFilterStatus = new JComboBox<>(new String[]{"SEMUA", "BELUM", "SELESAI"});
        txtCari = new JTextField(14);
        btnFilter = new JButton("Terapkan Filter");
        btnResetFilter = new JButton("Reset");

        panelFilter.add(new JLabel("Jenis:"));
        panelFilter.add(cmbFilterJenis);
        panelFilter.add(new JLabel("Status:"));
        panelFilter.add(cmbFilterStatus);
        panelFilter.add(new JLabel("Cari:"));
        panelFilter.add(txtCari);
        panelFilter.add(btnFilter);
        panelFilter.add(btnResetFilter);

        add(panelFilter, BorderLayout.NORTH);

        // Bagian tengah: tabel data jadwal sesi belajar
        String[] kolom = {
            "ID", "Mata Kuliah", "Topik", "Jenis Sesi",
            "Tanggal", "Durasi (Menit)", "Beban Belajar", "Detail Khusus", "Status"
        };
        tableModel = new DefaultTableModel(kolom, 0) {
            // Membuat sel tabel tidak bisa diedit langsung lewat klik ganda agar data tetap lewat form/tombol
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableJadwal = new JTable(tableModel);
        tableJadwal.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION); // Hanya pilih 1 baris per aksi
        add(new JScrollPane(tableJadwal), BorderLayout.CENTER);

        // Bagian bawah: tombol aksi baris terpilih + ringkasan progres
        JPanel panelBawah = new JPanel(new BorderLayout(6, 6));

        JPanel panelAksi = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        btnToggleStatus = new JButton("Ubah Status (Selesai / Belum)");
        btnEdit = new JButton("Edit Terpilih");
        btnHapus = new JButton("Hapus Terpilih");

        panelAksi.add(btnToggleStatus);
        panelAksi.add(btnEdit);
        panelAksi.add(btnHapus);
        panelBawah.add(panelAksi, BorderLayout.NORTH);

        JPanel panelRingkasan = new JPanel(new GridLayout(2, 3, 8, 4));
        panelRingkasan.setBorder(BorderFactory.createTitledBorder("Ringkasan Progres Belajar"));
        lblTotalSesi = new JLabel("Total Sesi: 0");
        lblSesiSelesai = new JLabel("Sesi Selesai: 0");
        lblSesiTerlambat = new JLabel("Terlambat: 0");
        lblTotalDurasi = new JLabel("Total Durasi: 0 menit");
        lblTotalBeban = new JLabel("Total Beban Belajar: 0.0");

        panelRingkasan.add(lblTotalSesi);
        panelRingkasan.add(lblSesiSelesai);
        panelRingkasan.add(lblSesiTerlambat);
        panelRingkasan.add(lblTotalDurasi);
        panelRingkasan.add(lblTotalBeban);

        panelBawah.add(panelRingkasan, BorderLayout.CENTER);
        add(panelBawah, BorderLayout.SOUTH);

        // Event tombol filter
        btnFilter.addActionListener(e -> mintaMuatData());

        // Event reset filter ke nilai awal lalu muat ulang
        btnResetFilter.addActionListener(e -> {
            cmbFilterJenis.setSelectedIndex(0);
            cmbFilterStatus.setSelectedIndex(0);
            txtCari.setText("");
            mintaMuatData();
        });

        // Event ubah status selesai/belum pada baris yang dipilih
        btnToggleStatus.addActionListener(e -> prosesUbahStatus());

        // Event memuat baris terpilih ke form edit
        btnEdit.addActionListener(e -> prosesEdit());

        // Event menghapus baris terpilih dari database
        btnHapus.addActionListener(e -> prosesHapus());
    }

    // Meminta MainFrame menjalankan MuatJadwalThread sesuai filter aktif
    public void mintaMuatData() {
        if (listener != null) {
            String jenis = (String) cmbFilterJenis.getSelectedItem();
            String status = (String) cmbFilterStatus.getSelectedItem();
            String keyword = txtCari.getText();
            listener.onMintaMuatUlang(jenis, status, keyword);
        }
    }

    // Menampilkan daftar SesiBelajar ke JTable dan menghitung statistik secara polimorfik
    public void tampilkanDaftarSesi(List<SesiBelajar> daftarSesi) {
        this.dataSaatIni = (daftarSesi != null) ? new ArrayList<>(daftarSesi) : new ArrayList<>();
        tableModel.setRowCount(0); // Mengosongkan isi tabel sebelum diisi data baru

        int jumlahSelesai = 0;
        int jumlahTerlambat = 0;
        int totalDurasi = 0;
        double totalBeban = 0.0;

        // Iterasi menggunakan tipe induk SesiBelajar dan interface DapatDipantau (polymorphism)
        for (SesiBelajar sesi : dataSaatIni) {
            DapatDipantau pantauan = sesi; // Referensi interface DapatDipantau
            double beban = sesi.hitungBebanBelajar(); // Memanggil method override sesuai subclass

            Object[] row = {
                sesi.getIdSesi(),
                sesi.getMataKuliah(),
                sesi.getTopik(),
                sesi.getJenisSesi(),
                sesi.getTanggalJadwal().toString(),
                sesi.getDurasiMenit(),
                beban,
                sesi.getLabelDetailKhusus(),
                pantauan.getRingkasanStatus()
            };
            tableModel.addRow(row); // Menambahkan 1 baris ke JTable

            totalDurasi += sesi.getDurasiMenit();
            totalBeban += beban;
            if (pantauan.isSelesai()) {
                jumlahSelesai++;
            } else if (sesi.isTerlambat()) {
                jumlahTerlambat++;
            }
        }

        totalBeban = Math.round(totalBeban * 100.0) / 100.0; // Pembulatan 2 angka desimal

        // Memperbarui label ringkasan progres
        lblTotalSesi.setText("Total Sesi: " + dataSaatIni.size());
        lblSesiSelesai.setText("Sesi Selesai: " + jumlahSelesai);
        lblSesiTerlambat.setText("Terlambat: " + jumlahTerlambat);
        lblTotalDurasi.setText("Total Durasi: " + totalDurasi + " menit");
        lblTotalBeban.setText("Total Beban Belajar: " + totalBeban);
    }

    // Mengambil objek SesiBelajar dari baris tabel yang sedang dipilih pengguna
    private SesiBelajar ambilSesiTerpilih() {
        int barisTerpilih = tableJadwal.getSelectedRow();
        if (barisTerpilih < 0 || barisTerpilih >= dataSaatIni.size()) {
            JOptionPane.showMessageDialog(this, "Silakan pilih salah satu baris pada tabel terlebih dahulu.");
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
            pantauan.tandaiBelumSelesai(); // Mengubah status objek menjadi BELUM
        } else {
            pantauan.tandaiSelesai(); // Mengubah status objek menjadi SELESAI
        }

        SimpanSesiRunnable task = new SimpanSesiRunnable(
                jadwalDAO,
                SimpanSesiRunnable.ModeAksi.UBAH_STATUS,
                sesi.getIdSesi(),
                sesi.getStatus(),
                pesan -> {
                    if (listener != null) {
                        listener.onAksiSelesai(pesan);
                    }
                }
        );
        new Thread(task).start(); // Eksekusi update status di background thread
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
                "Hapus sesi \"" + sesi.getTopik() + "\" (" + sesi.getMataKuliah() + ")?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION
        );

        if (konfirmasi == JOptionPane.YES_OPTION) {
            SimpanSesiRunnable task = new SimpanSesiRunnable(
                    jadwalDAO,
                    SimpanSesiRunnable.ModeAksi.HAPUS,
                    sesi.getIdSesi(),
                    null,
                    pesan -> {
                        if (listener != null) {
                            listener.onAksiSelesai(pesan);
                        }
                    }
            );
            new Thread(task).start(); // Eksekusi hapus di background thread
        }
    }
}