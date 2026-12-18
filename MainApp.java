import javax.swing.SwingUtilities; // Mengimpor SwingUtilities untuk menjalankan GUI di Event Dispatch Thread

// Kelas utama (entry point) untuk menjalankan aplikasi StudyMate
public class MainApp {
    public static void main(String[] args) {
        // Mengaktifkan perenderan teks antialias agar tipografi Swing tajam di Windows/Linux/macOS
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        // Menjalankan penerapan tema & pembuatan JFrame di Event Dispatch Thread (EDT) Swing
        SwingUtilities.invokeLater(() -> {
            StudyMateTheme.applyGlobalLookAndFeel(); // Terapkan Look & Feel dan font modern global
            MainFrame frame = new MainFrame(); // Membuat objek jendela utama StudyMate
            frame.setVisible(true); // Menampilkan jendela aplikasi ke layar
        });
    }
}
