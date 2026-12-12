import java.sql.SQLException; // Mengimpor SQLException untuk menangani kegagalan operasi tulis database
import javax.swing.JOptionPane; // Mengimpor JOptionPane untuk notifikasi sukses atau gagal
import javax.swing.SwingUtilities; // Mengimpor SwingUtilities untuk eksekusi aman di Event Dispatch Thread

// Kelas Runnable untuk menjalankan proses tambah, edit, ubah status, atau hapus sesi di latar belakang
public class SimpanSesiRunnable implements Runnable {

    // Jenis aksi database yang akan dijalankan oleh runnable ini
    public enum ModeAksi {
        TAMBAH, // Menambah sesi belajar baru
        UPDATE, // Memperbarui sesi belajar yang sudah ada
        UBAH_STATUS, // Mengubah status BELUM <-> SELESAI
        HAPUS // Menghapus sesi berdasarkan ID
    }

    // Callback opsional setelah operasi berhasil untuk menyegarkan tabel/form di UI
    public interface CallbackSelesai {
        void onOperasiBerhasil(String pesanSukses);
    }

    // Callback opsional saat operasi database gagal agar UI bisa memulihkan state tombol dan menampilkan pesan
    public interface CallbackGagal {
        void onOperasiGagal(String pesanError);
    }

    private final JadwalDAO jadwalDAO; // DAO untuk mengeksekusi perintah SQL
    private final ModeAksi modeAksi; // Jenis aksi yang sedang dijalankan
    private final SesiBelajar sesiTarget; // Objek sesi (dipakai untuk TAMBAH dan UPDATE)
    private final int idTarget; // ID sesi (dipakai untuk UBAH_STATUS dan HAPUS)
    private final String statusBaru; // Status tujuan saat mode UBAH_STATUS
    private final CallbackSelesai callback; // Callback setelah operasi selesai
    private final CallbackGagal callbackGagal; // Callback opsional jika operasi gagal

    // Constructor khusus untuk aksi TAMBAH atau UPDATE data sesi (kompatibel penuh)
    public SimpanSesiRunnable(JadwalDAO jadwalDAO, ModeAksi modeAksi, SesiBelajar sesiTarget,
                              CallbackSelesai callback) {
        this(jadwalDAO, modeAksi, sesiTarget, callback, null);
    }

    // Constructor overload untuk aksi TAMBAH atau UPDATE dengan callback gagal
    public SimpanSesiRunnable(JadwalDAO jadwalDAO, ModeAksi modeAksi, SesiBelajar sesiTarget,
                              CallbackSelesai callback, CallbackGagal callbackGagal) {
        this.jadwalDAO = jadwalDAO;
        this.modeAksi = modeAksi;
        this.sesiTarget = sesiTarget;
        this.idTarget = (sesiTarget != null) ? sesiTarget.getIdSesi() : 0;
        this.statusBaru = null;
        this.callback = callback;
        this.callbackGagal = callbackGagal;
    }

    // Constructor khusus untuk aksi UBAH_STATUS atau HAPUS berdasarkan ID (kompatibel penuh)
    public SimpanSesiRunnable(JadwalDAO jadwalDAO, ModeAksi modeAksi, int idTarget,
                              String statusBaru, CallbackSelesai callback) {
        this(jadwalDAO, modeAksi, idTarget, statusBaru, callback, null);
    }

    // Constructor overload untuk aksi UBAH_STATUS atau HAPUS dengan callback gagal
    public SimpanSesiRunnable(JadwalDAO jadwalDAO, ModeAksi modeAksi, int idTarget,
                              String statusBaru, CallbackSelesai callback, CallbackGagal callbackGagal) {
        this.jadwalDAO = jadwalDAO;
        this.modeAksi = modeAksi;
        this.sesiTarget = null;
        this.idTarget = idTarget;
        this.statusBaru = statusBaru;
        this.callback = callback;
        this.callbackGagal = callbackGagal;
    }

    // Method run() mengeksekusi query tulis ke MySQL di background thread
    @Override
    public void run() {
        try {
            boolean berhasil = false; // Penanda status eksekusi query
            String pesan = ""; // Pesan informasi setelah operasi berhasil

            // Menjalankan method DAO sesuai mode aksi yang dipilih
            switch (modeAksi) {
                case TAMBAH:
                    berhasil = jadwalDAO.tambahSesi(sesiTarget); // Menyimpan sesi baru
                    pesan = "Sesi belajar berhasil ditambahkan.";
                    break;
                case UPDATE:
                    berhasil = jadwalDAO.updateSesi(sesiTarget); // Mengubah data sesi yang ada
                    pesan = "Data sesi belajar berhasil diperbarui.";
                    break;
                case UBAH_STATUS:
                    berhasil = jadwalDAO.updateStatusSesi(idTarget, statusBaru); // Mengubah status BELUM/SELESAI
                    pesan = "Status sesi berhasil diperbarui menjadi " + statusBaru + ".";
                    break;
                case HAPUS:
                    berhasil = jadwalDAO.hapusSesi(idTarget); // Menghapus sesi dari database
                    pesan = "Sesi belajar berhasil dihapus.";
                    break;
            }

            final boolean statusAkhir = berhasil;
            final String pesanAkhir = pesan;

            // Kembali ke Event Dispatch Thread (EDT) untuk memperbarui UI dan memberi notifikasi
            SwingUtilities.invokeLater(() -> {
                if (statusAkhir) {
                    if (callback != null) {
                        callback.onOperasiBerhasil(pesanAkhir); // Memicu refresh data di UI
                    }
                } else {
                    String pesanGagal = "Operasi tidak mengubah data apa pun (periksa data target).";
                    if (callbackGagal != null) {
                        callbackGagal.onOperasiGagal(pesanGagal);
                    } else {
                        JOptionPane.showMessageDialog(
                                null,
                                pesanGagal,
                                "Informasi",
                                JOptionPane.WARNING_MESSAGE
                        );
                    }
                }
            });
        } catch (SQLException ex) {
            final String pesanError = "Terjadi kesalahan database: " + ex.getMessage();
            // Menampilkan pesan error ke pengguna jika terjadi masalah koneksi atau query SQL
            SwingUtilities.invokeLater(() -> {
                if (callbackGagal != null) {
                    callbackGagal.onOperasiGagal(pesanError);
                } else {
                    JOptionPane.showMessageDialog(
                            null,
                            pesanError,
                            "Error Database",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            });
        }
    }
}