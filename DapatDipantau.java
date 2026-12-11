// Interface berisi kontrak method wajib bagi objek yang progres/statusnya bisa dipantau
public interface DapatDipantau {
    // Mengubah status sesi menjadi selesai
    void tandaiSelesai();

    // Mengubah status sesi kembali menjadi belum selesai
    void tandaiBelumSelesai();

    // Mengecek apakah sesi sudah berstatus selesai
    boolean isSelesai();

    // Mengambil ringkasan status (misalnya SELESAI, BELUM, atau BELUM (TERLAMBAT))
    String getRingkasanStatus();
}