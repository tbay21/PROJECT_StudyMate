import java.awt.BorderLayout; // Mengimpor BorderLayout untuk mengatur tata letak panel
import java.awt.FlowLayout; // Mengimpor FlowLayout untuk menyusun tombol secara horizontal
import java.awt.GridBagConstraints; // Mengimpor GridBagConstraints untuk posisi tiap komponen form
import java.awt.GridBagLayout; // Mengimpor GridBagLayout untuk form rapi berbasis grid
import java.awt.Insets; // Mengimpor Insets untuk memberi jarak antar-komponen form
import java.time.LocalDate; // Mengimpor LocalDate untuk validasi format tanggal YYYY-MM-DD
import java.time.format.DateTimeParseException; // Mengimpor exception jika format tanggal salah
import javax.swing.BorderFactory; // Mengimpor BorderFactory untuk memberi judul dan padding panel
import javax.swing.JButton; // Mengimpor JButton untuk tombol aksi
import javax.swing.JComboBox; // Mengimpor JComboBox untuk pilihan dropdown
import javax.swing.JLabel; // Mengimpor JLabel untuk teks label
import javax.swing.JOptionPane; // Mengimpor JOptionPane untuk pesan validasi/peringatan
import javax.swing.JPanel; // Mengimpor JPanel sebagai wadah komponen GUI
import javax.swing.JTextField; // Mengimpor JTextField untuk input teks/angka/tanggal

// Panel form untuk menambah sesi belajar baru atau mengedit sesi yang sudah ada
public class PanelFormSesi extends JPanel {

    // Listener untuk memberi tahu MainFrame bahwa operasi simpan/update berhasil
    public interface ListenerFormSesi {
        void onSimpanSukses(String pesan);
    }

    private final JadwalDAO jadwalDAO; // DAO untuk akses database
    private final ListenerFormSesi listener; // Callback ke MainFrame

    private JTextField txtMataKuliah; // Input nama mata kuliah
    private JTextField txtTopik; // Input topik belajar
    private JComboBox<String> cmbJenisSesi; // Pilihan TEORI, PRAKTIKUM, REVIEW_UJIAN
    private JTextField txtTanggal; // Input tanggal jadwal (YYYY-MM-DD)
    private JTextField txtDurasi; // Input durasi dalam menit
    private JTextField txtCatatanKhusus; // Input detail khusus sesi
    private JComboBox<String> cmbStatus; // Pilihan status BELUM atau SELESAI
    private JLabel lblHintCatatan; // Label petunjuk detail khusus sesuai jenis sesi

    private JButton btnSimpan; // Tombol tambah sesi baru
    private JButton btnUpdate; // Tombol simpan perubahan data yang sedang diedit
    private JButton btnReset; // Tombol mengosongkan/mereset form

    private int idSesiSedangDiedit = 0; // Menyimpan ID sesi saat mode edit aktif (0 berarti mode tambah)

    // Constructor panel form sesi
    public PanelFormSesi(JadwalDAO jadwalDAO, ListenerFormSesi listener) {
        this.jadwalDAO = jadwalDAO;
        this.listener = listener;
        initKomponen(); // Membangun seluruh komponen GUI form
        perbaruiHintCatatan(); // Menyesuaikan label petunjuk awal
        aturModeTambah(); // Mengatur kondisi tombol awal (mode tambah)
    }

    // Menginisialisasi dan menyusun field input serta tombol aksi
    private void initKomponen() {
        setLayout(new BorderLayout(8, 8)); // Layout utama panel form
        setBorder(BorderFactory.createTitledBorder("Form Jadwal Sesi Belajar")); // Judul kotak panel

        JPanel panelInput = new JPanel(new GridBagLayout()); // Panel grid untuk pasangan label dan input
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6); // Jarak antar baris & kolom
        gbc.fill = GridBagConstraints.HORIZONTAL; // Input melebar mengikuti lebar kolom

        txtMataKuliah = new JTextField(18); // Kolom input mata kuliah
        txtTopik = new JTextField(18); // Kolom input topik
        cmbJenisSesi = new JComboBox<>(new String[]{"TEORI", "PRAKTIKUM", "REVIEW_UJIAN"}); // Dropdown jenis sesi
        txtTanggal = new JTextField(LocalDate.now().toString(), 12); // Default tanggal hari ini (YYYY-MM-DD)
        txtDurasi = new JTextField("60", 10); // Default durasi 60 menit
        txtCatatanKhusus = new JTextField(18); // Kolom catatan/detail khusus
        cmbStatus = new JComboBox<>(new String[]{"BELUM", "SELESAI"}); // Dropdown status sesi
        lblHintCatatan = new JLabel(); // Label petunjuk dinamis

        int baris = 0; // Penghitung nomor baris grid
        tambahBaris(panelInput, gbc, baris++, "Mata Kuliah:", txtMataKuliah);
        tambahBaris(panelInput, gbc, baris++, "Topik Belajar:", txtTopik);
        tambahBaris(panelInput, gbc, baris++, "Jenis Sesi:", cmbJenisSesi);
        tambahBaris(panelInput, gbc, baris++, "Tanggal (YYYY-MM-DD):", txtTanggal);
        tambahBaris(panelInput, gbc, baris++, "Durasi (Menit):", txtDurasi);
        tambahBaris(panelInput, gbc, baris++, "Catatan Khusus:", txtCatatanKhusus);
        tambahBaris(panelInput, gbc, baris++, "Petunjuk Catatan:", lblHintCatatan);
        tambahBaris(panelInput, gbc, baris++, "Status:", cmbStatus);

        add(panelInput, BorderLayout.CENTER); // Menempatkan area input di tengah panel

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT)); // Panel tombol di bagian bawah
        btnSimpan = new JButton("Tambah Sesi");
        btnUpdate = new JButton("Simpan Perubahan");
        btnReset = new JButton("Reset");

        panelTombol.add(btnSimpan);
        panelTombol.add(btnUpdate);
        panelTombol.add(btnReset);
        add(panelTombol, BorderLayout.SOUTH);

        // Mengubah teks petunjuk catatan khusus setiap kali jenis sesi diganti
        cmbJenisSesi.addActionListener(e -> perbaruiHintCatatan());

        // Menjalankan penyimpanan sesi baru di background thread
        btnSimpan.addActionListener(e -> prosesSimpan(SimpanSesiRunnable.ModeAksi.TAMBAH));

        // Menjalankan pembaruan sesi yang dipilih di background thread
        btnUpdate.addActionListener(e -> prosesSimpan(SimpanSesiRunnable.ModeAksi.UPDATE));

        // Mengosongkan form kembali ke mode tambah
        btnReset.addActionListener(e -> resetForm());
    }

    // Method pembantu untuk menambahkan satu baris label + komponen ke GridBagLayout
    private void tambahBaris(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridy = row; // Posisi baris
        gbc.gridx = 0; // Kolom kiri untuk label
        gbc.weightx = 0.25;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1; // Kolom kanan untuk field input
        gbc.weightx = 0.75;
        panel.add(comp, gbc);
    }

    // Menyesuaikan petunjuk catatan khusus berdasarkan pilihan jenis sesi
    private void perbaruiHintCatatan() {
        String jenis = (String) cmbJenisSesi.getSelectedItem();
        if ("PRAKTIKUM".equals(jenis)) {
            lblHintCatatan.setText("Contoh: Laptop + JDK + MySQL");
        } else if ("REVIEW_UJIAN".equals(jenis)) {
            lblHintCatatan.setText("Contoh: Tingkat kesulitan 4/5");
        } else {
            lblHintCatatan.setText("Contoh: Bab 4 (25 halaman)");
        }
    }

    // Mengatur tombol saat mode tambah aktif
    private void aturModeTambah() {
        idSesiSedangDiedit = 0;
        btnSimpan.setEnabled(true);
        btnUpdate.setEnabled(false);
    }

    // Mengisi form dengan data sesi yang dipilih dari tabel untuk keperluan edit
    public void muatDataUntukEdit(SesiBelajar sesi) {
        if (sesi == null) {
            return;
        }
        idSesiSedangDiedit = sesi.getIdSesi(); // Menyimpan ID sesi yang sedang diedit
        txtMataKuliah.setText(sesi.getMataKuliah());
        txtTopik.setText(sesi.getTopik());
        cmbJenisSesi.setSelectedItem(sesi.getJenisSesi());
        txtTanggal.setText(sesi.getTanggalJadwal().toString());
        txtDurasi.setText(String.valueOf(sesi.getDurasiMenit()));
        txtCatatanKhusus.setText(sesi.getCatatanKhusus());
        cmbStatus.setSelectedItem(sesi.getStatus());
        perbaruiHintCatatan();

        btnSimpan.setEnabled(false); // Nonaktifkan tambah saat sedang mengedit
        btnUpdate.setEnabled(true); // Aktifkan tombol simpan perubahan
    }

    // Mengosongkan input dan mengembalikan form ke mode tambah
    public void resetForm() {
        txtMataKuliah.setText("");
        txtTopik.setText("");
        cmbJenisSesi.setSelectedIndex(0);
        txtTanggal.setText(LocalDate.now().toString());
        txtDurasi.setText("60");
        txtCatatanKhusus.setText("");
        cmbStatus.setSelectedIndex(0);
        perbaruiHintCatatan();
        aturModeTambah();
    }

    // Memvalidasi input form, membuat objek subclass SesiBelajar, lalu menjalankan SimpanSesiRunnable di Thread
    private void prosesSimpan(SimpanSesiRunnable.ModeAksi mode) {
        try {
            // Jika mode UPDATE tetapi belum ada sesi yang dipilih, hentikan proses
            if (mode == SimpanSesiRunnable.ModeAksi.UPDATE && idSesiSedangDiedit <= 0) {
                JOptionPane.showMessageDialog(this, "Pilih data pada tabel lalu klik 'Edit Terpilih' terlebih dahulu.");
                return;
            }

            String mataKuliah = txtMataKuliah.getText();
            String topik = txtTopik.getText();
            String jenisSesi = (String) cmbJenisSesi.getSelectedItem();
            LocalDate tanggal = LocalDate.parse(txtTanggal.getText().trim()); // Parse format YYYY-MM-DD
            int durasi = Integer.parseInt(txtDurasi.getText().trim()); // Parse durasi menit ke int
            String catatan = txtCatatanKhusus.getText();
            String status = (String) cmbStatus.getSelectedItem();

            // Membuat objek turunan sesuai jenis sesi yang dipilih (polymorphism)
            SesiBelajar sesi;
            if ("PRAKTIKUM".equals(jenisSesi)) {
                sesi = new SesiPraktikum(idSesiSedangDiedit, mataKuliah, topik, tanggal, durasi, catatan, status);
            } else if ("REVIEW_UJIAN".equals(jenisSesi)) {
                sesi = new SesiReviewUjian(idSesiSedangDiedit, mataKuliah, topik, tanggal, durasi, catatan, status);
            } else {
                sesi = new SesiTeori(idSesiSedangDiedit, mataKuliah, topik, tanggal, durasi, catatan, status);
            }

            // Menjalankan operasi database di thread terpisah agar GUI tidak freeze
            SimpanSesiRunnable task = new SimpanSesiRunnable(jadwalDAO, mode, sesi, pesanSukses -> {
                resetForm(); // Reset form setelah berhasil simpan/update
                if (listener != null) {
                    listener.onSimpanSukses(pesanSukses); // Memicu muat ulang tabel di MainFrame
                }
            });
            new Thread(task).start(); // Memulai background thread

        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Format tanggal harus YYYY-MM-DD (contoh: 2026-12-12).", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Durasi harus berupa angka bulat (dalam menit).", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            // Menangkap pesan validasi dari setter di SesiBelajar
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Gagal", JOptionPane.WARNING_MESSAGE);
        }
    }
}