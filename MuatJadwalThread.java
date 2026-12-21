import java.sql.SQLException;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

// Thread untuk memuat data jadwal dari database di latar belakang agar Swing tidak freeze
public class MuatJadwalThread extends Thread {

    public interface CallbackMuatJadwal {
        void onBerhasilDimuat(List<SesiBelajar> daftarSesi);
    }

    public interface CallbackGagalMuat {
        void onGagalDimuat(String pesanError);
    }

    private final JadwalDAO jadwalDAO;
    private final String filterJenis, filterStatus, keyword;
    private final CallbackMuatJadwal callback;
    private final CallbackGagalMuat callbackGagal;

    public MuatJadwalThread(JadwalDAO jadwalDAO, String filterJenis, String filterStatus,
                            String keyword, CallbackMuatJadwal callback) {
        this(jadwalDAO, filterJenis, filterStatus, keyword, callback, null);
    }

    public MuatJadwalThread(JadwalDAO jadwalDAO, String filterJenis, String filterStatus,
                            String keyword, CallbackMuatJadwal callback, CallbackGagalMuat callbackGagal) {
        this.jadwalDAO = jadwalDAO;
        this.filterJenis = filterJenis;
        this.filterStatus = filterStatus;
        this.keyword = keyword;
        this.callback = callback;
        this.callbackGagal = callbackGagal;
    }

    @Override
    public void run() {
        try {
            List<SesiBelajar> hasil = jadwalDAO.ambilSemuaSesi(filterJenis, filterStatus, keyword);
            SwingUtilities.invokeLater(() -> {
                if (callback != null) callback.onBerhasilDimuat(hasil);
            });
        } catch (SQLException ex) {
            final String pesanError = "Gagal memuat data jadwal: " + ex.getMessage();
            SwingUtilities.invokeLater(() -> {
                if (callbackGagal != null) callbackGagal.onGagalDimuat(pesanError);
                else JOptionPane.showMessageDialog(null, pesanError, "Error Database", JOptionPane.ERROR_MESSAGE);
            });
        }
    }
}
