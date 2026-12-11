import java.sql.Connection; // Mengimpor kelas Connection untuk mewakili koneksi aktif ke database
import java.sql.DriverManager; // Mengimpor DriverManager untuk membuka koneksi JDBC
import java.sql.SQLException; // Mengimpor SQLException untuk menangani error terkait database/SQL

// Kelas utilitas untuk mengatur koneksi ke database MySQL studymate_db
public class KoneksiDB {
    // Alamat JDBC menuju database studymate_db di localhost port 3306
    private static final String URL = "jdbc:mysql://localhost:3306/studymate_db?useSSL=false&serverTimezone=UTC";
    // Username default MySQL pada XAMPP
    private static final String USER = "root";
    // Password default MySQL pada XAMPP (kosong)
    private static final String PASSWORD = "";

    // Method statis untuk mengambil objek Connection baru setiap kali operasi database dijalankan
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD); // Membuka dan mengembalikan koneksi ke MySQL
    }
}