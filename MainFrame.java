import java.awt.BorderLayout; // Mengimpor BorderLayout untuk tata letak jendela utama
import javax.swing.BorderFactory; // Mengimpor BorderFactory untuk margin jendela
import javax.swing.JFrame; // Mengimpor JFrame sebagai jendela aplikasi desktop
import javax.swing.JOptionPane; // Mengimpor JOptionPane untuk pesan status operasi
import javax.swing.JPanel; // Mengimpor JPanel wadah konten utama

// Jendela utama aplikasi StudyMate yang menghubungkan form input, daftar jadwal, dan background thread
public class MainFrame extends JFrame {

    private final JadwalDAO jadwalDAO; // Instance DAO tunggal untuk dipakai bersama
    private PanelFormSesi panelForm; // Panel form tambah/edit sesi
    private PanelJadwal panelJadwal; // Panel filter, tabel, aksi, dan ringkasan

    // Constructor jendela utama StudyMate
    public MainFrame() {
        super("StudyMate: Aplikasi Penjadwalan dan Pemantauan Progres Belajar"); // Judul jendela sesuai judul final
        this.jadwalDAO = new JadwalDAO();
        initFrame(); // Mengatur properti JFrame dan panel
        muatJadwal("SEMUA", "SEMUA", ""); // Memuat data awal saat aplikasi dibuka via Thread
    }

    // Mengatur ukuran, posisi, dan tata letak panel di dalam JFrame
    private void initFrame() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Menutup aplikasi saat tombol X ditekan
        setSize(1120, 620); // Ukuran jendela desktop yang nyaman untuk form + tabel
        setLocationRelativeTo(null); // Memosisikan jendela tepat di tengah layar

        JPanel kontenUtama = new JPanel(new BorderLayout(10, 10));
        kontenUtama.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Menghubungkan callback dari PanelFormSesi ke MainFrame
        panelForm = new PanelFormSesi(jadwalDAO, pesan -> {
            JOptionPane.showMessageDialog(this, pesan, "Sukses", JOptionPane.INFORMATION_MESSAGE);
            panelJadwal.mintaMuatData(); // Memuat ulang tabel sesuai filter yang sedang aktif
        });

        // Menghubungkan callback dari PanelJadwal ke MainFrame
        panelJadwal = new PanelJadwal(jadwalDAO, new PanelJadwal.ListenerPanelJadwal() {
            @Override
            public void onMintaMuatUlang(String filterJenis, String filterStatus, String keyword) {
                muatJadwal(filterJenis, filterStatus, keyword); // Memulai MuatJadwalThread
            }

            @Override
            public void onPilihEditSesi(SesiBelajar sesi) {
                panelForm.muatDataUntukEdit(sesi); // Mengisi form sebelah kiri dengan data terpilih
            }

            @Override
            public void onAksiSelesai(String pesan) {
                JOptionPane.showMessageDialog(MainFrame.this, pesan, "Sukses", JOptionPane.INFORMATION_MESSAGE);
                panelJadwal.mintaMuatData(); // Memperbarui tampilan tabel & ringkasan
            }
        });

        kontenUtama.add(panelForm, BorderLayout.WEST); // Form di sisi kiri
        kontenUtama.add(panelJadwal, BorderLayout.CENTER); // Tabel & progres di sisi kanan/tengah

        setContentPane(kontenUtama);
    }

    // Menjalankan MuatJadwalThread untuk mengambil data dari database tanpa membekukan GUI
    public void muatJadwal(String filterJenis, String filterStatus, String keyword) {
        MuatJadwalThread thread = new MuatJadwalThread(
                jadwalDAO,
                filterJenis,
                filterStatus,
                keyword,
                daftarSesi -> panelJadwal.tampilkanDaftarSesi(daftarSesi) // Dijalankan di EDT oleh MuatJadwalThread
        );
        thread.start(); // Memulai thread baru
    }
}