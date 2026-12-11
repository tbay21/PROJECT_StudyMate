import javax.swing.SwingUtilities; // Mengimpor SwingUtilities untuk menjalankan GUI di Event Dispatch Thread

// Kelas utama (entry point) untuk menjalankan aplikasi StudyMate
public class MainApp {
    public static void main(String[] args) {
        // Menjalankan pembuatan dan penampilan JFrame di Event Dispatch Thread (EDT) Swing
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(); // Membuat objek jendela utama StudyMate
            frame.setVisible(true); // Menampilkan jendela aplikasi ke layar
        });
    }
}