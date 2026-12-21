import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

// Runnable untuk menjalankan proses tambah, edit, ubah status, atau hapus sesi di latar belakang
public class SimpanSesiRunnable implements Runnable {

    public static final class ModeAksi {
        public static final String TAMBAH = "TAMBAH";
        public static final String UPDATE = "UPDATE";
        public static final String UBAH_STATUS = "UBAH_STATUS";
        public static final String HAPUS = "HAPUS";
        private ModeAksi() {}
    }

    public interface CallbackSelesai {
        void onOperasiBerhasil(String pesanSukses);
    }

    public interface CallbackGagal {
        void onOperasiGagal(String pesanError);
    }

    private final JadwalDAO jadwalDAO;
    private final String modeAksi;
    private final SesiBelajar sesiTarget;
    private final int idTarget;
    private final String statusBaru;
    private final CallbackSelesai callback;
    private final CallbackGagal callbackGagal;

    public SimpanSesiRunnable(JadwalDAO jadwalDAO, String modeAksi, SesiBelajar sesiTarget, CallbackSelesai callback) {
        this(jadwalDAO, modeAksi, sesiTarget, callback, null);
    }

    public SimpanSesiRunnable(JadwalDAO jadwalDAO, String modeAksi, SesiBelajar sesiTarget,
                              CallbackSelesai callback, CallbackGagal callbackGagal) {
        this.jadwalDAO = jadwalDAO;
        this.modeAksi = modeAksi;
        this.sesiTarget = sesiTarget;
        this.idTarget = (sesiTarget != null) ? sesiTarget.getIdSesi() : 0;
        this.statusBaru = null;
        this.callback = callback;
        this.callbackGagal = callbackGagal;
    }

    public SimpanSesiRunnable(JadwalDAO jadwalDAO, String modeAksi, int idTarget,
                              String statusBaru, CallbackSelesai callback) {
        this(jadwalDAO, modeAksi, idTarget, statusBaru, callback, null);
    }

    public SimpanSesiRunnable(JadwalDAO jadwalDAO, String modeAksi, int idTarget,
                              String statusBaru, CallbackSelesai callback, CallbackGagal callbackGagal) {
        this.jadwalDAO = jadwalDAO;
        this.modeAksi = modeAksi;
        this.sesiTarget = null;
        this.idTarget = idTarget;
        this.statusBaru = statusBaru;
        this.callback = callback;
        this.callbackGagal = callbackGagal;
    }

    @Override
    public void run() {
        try {
            boolean berhasil = false;
            String pesan = "";

            if (ModeAksi.TAMBAH.equals(modeAksi)) {
                berhasil = jadwalDAO.tambahSesi(sesiTarget);
                pesan = "Sesi belajar berhasil ditambahkan.";
            } else if (ModeAksi.UPDATE.equals(modeAksi)) {
                berhasil = jadwalDAO.updateSesi(sesiTarget);
                pesan = "Data sesi belajar berhasil diperbarui.";
            } else if (ModeAksi.UBAH_STATUS.equals(modeAksi)) {
                berhasil = jadwalDAO.updateStatusSesi(idTarget, statusBaru);
                pesan = "Status sesi berhasil diperbarui menjadi " + statusBaru + ".";
            } else if (ModeAksi.HAPUS.equals(modeAksi)) {
                berhasil = jadwalDAO.hapusSesi(idTarget);
                pesan = "Sesi belajar berhasil dihapus.";
            }

            final boolean statusAkhir = berhasil;
            final String pesanAkhir = pesan;

            SwingUtilities.invokeLater(() -> {
                if (statusAkhir) {
                    if (callback != null) {
                        callback.onOperasiBerhasil(pesanAkhir);
                    }
                } else {
                    String pesanGagal = "Operasi tidak mengubah data apa pun (periksa data target).";
                    if (callbackGagal != null) {
                        callbackGagal.onOperasiGagal(pesanGagal);
                    } else {
                        JOptionPane.showMessageDialog(null, pesanGagal, "Informasi", JOptionPane.WARNING_MESSAGE);
                    }
                }
            });
        } catch (SQLException ex) {
            final String pesanError = "Terjadi kesalahan database: " + ex.getMessage();
            SwingUtilities.invokeLater(() -> {
                if (callbackGagal != null) {
                    callbackGagal.onOperasiGagal(pesanError);
                } else {
                    JOptionPane.showMessageDialog(null, pesanError, "Error Database", JOptionPane.ERROR_MESSAGE);
                }
            });
        }
    }
}
