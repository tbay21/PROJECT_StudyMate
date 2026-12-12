import java.sql.SQLException; // Mengimpor SQLException jika pengambilan data gagal
import java.util.List; // Mengimpor List untuk menampung hasil sesi belajar
import javax.swing.JOptionPane; // Mengimpor JOptionPane untuk menampilkan pesan error di UI
import javax.swing.SwingUtilities; // Mengimpor SwingUtilities untuk memperbarui UI secara aman di EDT

// Kelas Thread khusus untuk memuat data jadwal dari database di latar belakang agar Swing tidak freeze
public class MuatJadwalThread extends Thread {

    // Interface callback agar hasil data bisa dikirim ke panel/frame UI yang memanggil
    public interface CallbackMuatJadwal {
        void onBerhasilDimuat(List<SesiBelajar> daftarSesi); // Dipanggil saat data berhasil diambil dari MySQL
    }

    // Interface callback opsional agar UI dapat menampilkan status error secara informatif di EDT
    public interface CallbackGagalMuat {
        void onGagalDimuat(String pesanError);
    }

    private final JadwalDAO jadwalDAO; // Objek DAO untuk akses database
    private final String filterJenis; // Filter jenis sesi saat memuat data
    private final String filterStatus; // Filter status saat memuat data
    private final String keyword; // Kata kunci pencarian saat memuat data
    private final CallbackMuatJadwal callback; // Penerima hasil data di lapisan UI
    private final CallbackGagalMuat callbackGagal; // Penerima informasi error opsional di lapisan UI

    // Constructor utama untuk menyiapkan parameter pengambilan data dan callback UI (kompatibel penuh)
    public MuatJadwalThread(JadwalDAO jadwalDAO, String filterJenis, String filterStatus,
                            String keyword, CallbackMuatJadwal callback) {
        this(jadwalDAO, filterJenis, filterStatus, keyword, callback, null);
    }

    // Constructor overload dengan callback error opsional untuk umpan balik UI modern
    public MuatJadwalThread(JadwalDAO jadwalDAO, String filterJenis, String filterStatus,
                            String keyword, CallbackMuatJadwal callback, CallbackGagalMuat callbackGagal) {
        this.jadwalDAO = jadwalDAO;
        this.filterJenis = filterJenis;
        this.filterStatus = filterStatus;
        this.keyword = keyword;
        this.callback = callback;
        this.callbackGagal = callbackGagal;
    }

    // Method run() dijalankan di thread terpisah ketika thread.start() dipanggil
    @Override
    public void run() {
        try {
            // Operasi database dilakukan di background thread (tidak menghambat UI)
            List<SesiBelajar> hasil = jadwalDAO.ambilSemuaSesi(filterJenis, filterStatus, keyword);

            // Pembaruan komponen Swing wajib masuk ke Event Dispatch Thread (EDT) lewat invokeLater
            SwingUtilities.invokeLater(() -> {
                if (callback != null) {
                    callback.onBerhasilDimuat(hasil); // Mengirim data ke UI untuk ditampilkan
                }
            });
        } catch (SQLException ex) {
            final String pesanError = "Gagal memuat data jadwal: " + ex.getMessage();
            // Menampilkan pesan error ke user di EDT jika query/koneksi MySQL bermasalah
            SwingUtilities.invokeLater(() -> {
                if (callbackGagal != null) {
                    callbackGagal.onGagalDimuat(pesanError);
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