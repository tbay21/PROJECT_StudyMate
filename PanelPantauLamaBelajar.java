import java.awt.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List; // Wajib ditulis spesifik agar tidak bentrok dengan java.awt.List
import javax.swing.*;
import javax.swing.table.*;


// Panel halaman Pantau Lama Belajar untuk memantau akumulasi durasi berdasarkan mata kuliah, jenis sesi, dan status
public class PanelPantauLamaBelajar extends JPanel {

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    private StudyMateTheme.StatusBanner statusBanner;
    private JComboBox<String> cmbCakupanStatus;

    private StudyMateTheme.MetricCard cardTotalDurasi;
    private StudyMateTheme.MetricCard cardDurasiSelesai;
    private StudyMateTheme.MetricCard cardDurasiBelum;
    private StudyMateTheme.MetricCard cardRataDanBeban;

    private StudyMateTheme.HorizontalBarChartPanel chartJenisSesi;
    private StudyMateTheme.HorizontalBarChartPanel chartStatusSesi;
    private StudyMateTheme.HorizontalBarChartPanel chartDurasiMatkul;

    private JTable tableDurasiMatkul;
    private DefaultTableModel modelDurasiMatkul;

    private List<SesiBelajar> semuaDataTerbaru = new ArrayList<>();
    private String jamSyncTerakhir = "-";

    // Kelas internal untuk akumulasi durasi per mata kuliah
    private static class AkumulasiMatkul {
        final String namaMatkul;
        int jumlahSesi;
        int menitSelesai;
        int menitBelum;
        int totalMenit;
        double totalBeban;

        AkumulasiMatkul(String namaMatkul) {
            this.namaMatkul = namaMatkul;
        }
    }

    public PanelPantauLamaBelajar() {
        initKomponen();
    }

    private void initKomponen() {
        setLayout(new BorderLayout());
        setBackground(StudyMateTheme.BG_CANVAS);

        StudyMateTheme.ScrollablePanel content = new StudyMateTheme.ScrollablePanel();
        content.setBackground(StudyMateTheme.BG_CANVAS);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));

        // 1. Baris atas: Banner status + pemilih cakupan filter status (SEMUA / SELESAI / BELUM)
        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(LEFT_ALIGNMENT);
        topRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Membuka halaman Pantau Lama Belajar...");

        StudyMateTheme.RoundedPanel scopeCard = new StudyMateTheme.RoundedPanel(10, StudyMateTheme.BG_SURFACE, StudyMateTheme.BORDER_SOFT);
        scopeCard.setLayout(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        JLabel lblCakupan = new JLabel("Cakupan Grafik:");
        lblCakupan.setFont(StudyMateTheme.FONT_LABEL);
        lblCakupan.setForeground(StudyMateTheme.TEXT_SECONDARY);
        cmbCakupanStatus = new JComboBox<>(new String[]{"SEMUA", "SELESAI", "BELUM"});
        StudyMateTheme.styleComboBox(cmbCakupanStatus);
        cmbCakupanStatus.setPreferredSize(new Dimension(115, 32));
        cmbCakupanStatus.addActionListener(e -> renderUlangAnalitik());
        scopeCard.add(lblCakupan);
        scopeCard.add(cmbCakupanStatus);

        topRow.add(statusBanner, BorderLayout.CENTER);
        topRow.add(scopeCard, BorderLayout.EAST);

        // 2. Grid 4 Kartu KPI Durasi
        JPanel gridKpi = new JPanel(new GridLayout(1, 4, 14, 0));
        gridKpi.setOpaque(false);
        gridKpi.setAlignmentX(LEFT_ALIGNMENT);
        gridKpi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 114));

        cardTotalDurasi = new StudyMateTheme.MetricCard("Total Lama Belajar", "0 mnt", "0 menit (0 sesi)", StudyMateTheme.PRIMARY);
        cardDurasiSelesai = new StudyMateTheme.MetricCard("Durasi Selesai", "0 mnt", "0.0% terealisasi", StudyMateTheme.SUCCESS);
        cardDurasiBelum = new StudyMateTheme.MetricCard("Durasi Belum Selesai", "0 mnt", "Sisa rencana belajar", StudyMateTheme.WARNING);
        cardRataDanBeban = new StudyMateTheme.MetricCard("Rata-rata / Sesi", "0 mnt", "Total beban: 0.00", StudyMateTheme.INFO);

        gridKpi.add(cardTotalDurasi);
        gridKpi.add(cardDurasiSelesai);
        gridKpi.add(cardDurasiBelum);
        gridKpi.add(cardRataDanBeban);

        // 3. Grid 2 Grafik Samping-Menyamping: Berdasarkan Jenis Sesi & Berdasarkan Status
        JPanel gridGrafik = new JPanel(new GridLayout(1, 2, 16, 0));
        gridGrafik.setOpaque(false);
        gridGrafik.setAlignmentX(LEFT_ALIGNMENT);
        gridGrafik.setMaximumSize(new Dimension(Integer.MAX_VALUE, 310));

        chartJenisSesi = new StudyMateTheme.HorizontalBarChartPanel("Belum ada data durasi per jenis sesi.");
        JPanel cardJenis = buatKartuGrafik(
                "Akumulasi Durasi per Jenis Sesi",
                "Perbandingan total menit belajar untuk Teori, Praktikum, dan Review Ujian.",
                chartJenisSesi
        );

        chartStatusSesi = new StudyMateTheme.HorizontalBarChartPanel("Belum ada data durasi per status.");
        JPanel cardStatus = buatKartuGrafik(
                "Akumulasi Durasi per Status",
                "Distribusi durasi antara sesi selesai, terjadwal, dan terlambat.",
                chartStatusSesi
        );

        gridGrafik.add(cardJenis);
        gridGrafik.add(cardStatus);

        // 4. Kartu Akumulasi Durasi per Mata Kuliah (Grafik Batang + Tabel Ringkasan)
        StudyMateTheme.RoundedPanel cardMatkul = new StudyMateTheme.RoundedPanel();
        cardMatkul.setLayout(new BorderLayout(0, 14));
        cardMatkul.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        cardMatkul.setAlignmentX(LEFT_ALIGNMENT);

        JPanel headerMatkul = new JPanel();
        headerMatkul.setOpaque(false);
        headerMatkul.setLayout(new BoxLayout(headerMatkul, BoxLayout.Y_AXIS));
        JLabel lblJudulMatkul = new JLabel("Akumulasi Lama Belajar per Mata Kuliah");
        lblJudulMatkul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulMatkul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSubMatkul = new JLabel("Visualisasi perbandingan menit belajar dan tabel rincian per mata kuliah (diurutkan dari durasi terbesar).");
        lblSubMatkul.setFont(StudyMateTheme.FONT_CAPTION);
        lblSubMatkul.setForeground(StudyMateTheme.TEXT_MUTED);
        headerMatkul.add(lblJudulMatkul);
        headerMatkul.add(Box.createVerticalStrut(3));
        headerMatkul.add(lblSubMatkul);

        chartDurasiMatkul = new StudyMateTheme.HorizontalBarChartPanel("Belum ada data durasi per mata kuliah.");

        String[] kolom = {
            "Mata Kuliah", "Jumlah Sesi", "Durasi Selesai (Menit)",
            "Durasi Belum (Menit)", "Total Durasi (Menit)", "Format Jam", "Total Beban", "Kontribusi"
        };
        modelDurasiMatkul = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableDurasiMatkul = new JTable(modelDurasiMatkul);
        StudyMateTheme.styleTable(tableDurasiMatkul);
        aturKolomTabel();

        JScrollPane scrollTabel = new JScrollPane(tableDurasiMatkul);
        StudyMateTheme.styleScrollPane(scrollTabel);
        scrollTabel.setPreferredSize(new Dimension(600, 210));

        JPanel isiMatkul = new JPanel(new BorderLayout(0, 14));
        isiMatkul.setOpaque(false);
        isiMatkul.add(chartDurasiMatkul, BorderLayout.NORTH);
        isiMatkul.add(scrollTabel, BorderLayout.CENTER);

        cardMatkul.add(headerMatkul, BorderLayout.NORTH);
        cardMatkul.add(isiMatkul, BorderLayout.CENTER);

        content.add(topRow);
        content.add(Box.createVerticalStrut(14));
        content.add(gridKpi);
        content.add(Box.createVerticalStrut(16));
        content.add(gridGrafik);
        content.add(Box.createVerticalStrut(16));
        content.add(cardMatkul);

        JScrollPane scrollPane = new JScrollPane(content);
        StudyMateTheme.stylePageScrollPane(scrollPane);
        add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel buatKartuGrafik(String judul, String subjudul, StudyMateTheme.HorizontalBarChartPanel chart) {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSub = new JLabel(subjudul);
        lblSub.setFont(StudyMateTheme.FONT_CAPTION);
        lblSub.setForeground(StudyMateTheme.TEXT_MUTED);
        header.add(lblJudul);
        header.add(Box.createVerticalStrut(3));
        header.add(lblSub);

        card.add(header, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private void aturKolomTabel() {
        TableColumnModel cm = tableDurasiMatkul.getColumnModel();
        StudyMateTheme.ZebraCellRenderer center = new StudyMateTheme.ZebraCellRenderer(SwingConstants.CENTER);
        StudyMateTheme.ZebraCellRenderer right = new StudyMateTheme.ZebraCellRenderer(SwingConstants.RIGHT);

        cm.getColumn(0).setPreferredWidth(180);
        cm.getColumn(1).setPreferredWidth(85);
        cm.getColumn(1).setCellRenderer(center);
        cm.getColumn(2).setPreferredWidth(130);
        cm.getColumn(2).setCellRenderer(right);
        cm.getColumn(3).setPreferredWidth(125);
        cm.getColumn(3).setCellRenderer(right);
        cm.getColumn(4).setPreferredWidth(125);
        cm.getColumn(4).setCellRenderer(right);
        cm.getColumn(5).setPreferredWidth(115);
        cm.getColumn(5).setCellRenderer(center);
        cm.getColumn(6).setPreferredWidth(90);
        cm.getColumn(6).setCellRenderer(right);
        cm.getColumn(7).setPreferredWidth(85);
        cm.getColumn(7).setCellRenderer(right);
    }

    // Menampilkan status loading secara aman di EDT
    public void tampilkanSedangMemuat() {
        SwingUtilities.invokeLater(() -> {
            statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Menyinkronkan akumulasi lama belajar dari database...");
            revalidate();
            repaint();
        });
    }

    // Menampilkan pesan error database secara aman di EDT
    public void tampilkanError(String pesanError) {
        SwingUtilities.invokeLater(() -> {
            statusBanner.showMessage(StudyMateTheme.BannerType.ERROR, pesanError);
            revalidate();
            repaint();
        });
    }

    // Menerima daftar sesi terbaru dari database dan memperbarui visualisasi pada EDT
    public void tampilkanDataDurasi(List<SesiBelajar> daftarSesi) {
        SwingUtilities.invokeLater(() -> {
            this.semuaDataTerbaru = (daftarSesi != null) ? new ArrayList<>(daftarSesi) : new ArrayList<>();
            this.jamSyncTerakhir = LocalTime.now().format(FORMAT_JAM);
            renderUlangAnalitik();
        });
    }

    // Menghitung ulang KPI, grafik jenis/status/mata kuliah, dan tabel berdasarkan cakupan status aktif
    private void renderUlangAnalitik() {
        String cakupan = (String) cmbCakupanStatus.getSelectedItem();
        if (cakupan == null) {
            cakupan = "SEMUA";
        }

        // KPI global selalu menghitung total selesai vs belum dari keseluruhan data
        int totalMenitSemua = 0;
        int menitSelesaiSemua = 0;
        int menitBelumSemua = 0;
        int menitTerjadwalSemua = 0;
        int menitTerlambatSemua = 0;
        int countSelesaiSemua = 0;
        int countTerjadwalSemua = 0;
        int countTerlambatSemua = 0;

        for (SesiBelajar sesi : semuaDataTerbaru) {
            int durasi = sesi.getDurasiMenit();
            totalMenitSemua += durasi;
            if (sesi.isSelesai()) {
                menitSelesaiSemua += durasi;
                countSelesaiSemua++;
            } else {
                menitBelumSemua += durasi;
                if (sesi.isTerlambat()) {
                    menitTerlambatSemua += durasi;
                    countTerlambatSemua++;
                } else {
                    menitTerjadwalSemua += durasi;
                    countTerjadwalSemua++;
                }
            }
        }

        // Filter data untuk grafik jenis sesi & mata kuliah sesuai pilihan cakupan
        List<SesiBelajar> dataTersaring = new ArrayList<>();
        for (SesiBelajar sesi : semuaDataTerbaru) {
            if ("SELESAI".equals(cakupan) && !sesi.isSelesai()) {
                continue;
            }
            if ("BELUM".equals(cakupan) && sesi.isSelesai()) {
                continue;
            }
            dataTersaring.add(sesi);
        }

        int totalMenitFilter = 0;
        double totalBebanFilter = 0.0;

        int menitTeori = 0, sesiTeori = 0;
        double bebanTeori = 0.0;
        int menitPraktikum = 0, sesiPraktikum = 0;
        double bebanPraktikum = 0.0;
        int menitReview = 0, sesiReview = 0;
        double bebanReview = 0.0;

        Map<String, AkumulasiMatkul> petaMatkul = new LinkedHashMap<>();

        for (SesiBelajar sesi : dataTersaring) {
            int durasi = sesi.getDurasiMenit();
            double beban = sesi.hitungBebanBelajar();
            totalMenitFilter += durasi;
            totalBebanFilter += beban;

            switch (sesi.getJenisSesi().toUpperCase()) {
                case "PRAKTIKUM":
                    menitPraktikum += durasi;
                    sesiPraktikum++;
                    bebanPraktikum += beban;
                    break;
                case "REVIEW_UJIAN":
                    menitReview += durasi;
                    sesiReview++;
                    bebanReview += beban;
                    break;
                case "TEORI":
                default:
                    menitTeori += durasi;
                    sesiTeori++;
                    bebanTeori += beban;
                    break;
            }

            AkumulasiMatkul am = petaMatkul.computeIfAbsent(sesi.getMataKuliah(), AkumulasiMatkul::new);
            am.jumlahSesi++;
            am.totalMenit += durasi;
            am.totalBeban += beban;
            if (sesi.isSelesai()) {
                am.menitSelesai += durasi;
            } else {
                am.menitBelum += durasi;
            }
        }

        // Perbarui 4 KPI Card
        double persenSelesaiDurasi = (totalMenitSemua == 0) ? 0.0 : (menitSelesaiSemua * 100.0 / totalMenitSemua);
        int rataMenit = dataTersaring.isEmpty() ? 0 : (int) Math.round((double) totalMenitFilter / dataTersaring.size());

        cardTotalDurasi.setMetric(
                totalMenitFilter + " mnt",
                StudyMateTheme.formatDurasiJamMenit(totalMenitFilter) + " (" + dataTersaring.size() + " sesi)"
        );
        cardDurasiSelesai.setMetric(
                menitSelesaiSemua + " mnt",
                StudyMateTheme.formatDurasiJamMenit(menitSelesaiSemua) + String.format(" (%.1f%%)", persenSelesaiDurasi)
        );
        cardDurasiBelum.setMetric(
                menitBelumSemua + " mnt",
                StudyMateTheme.formatDurasiJamMenit(menitBelumSemua) + " tersisa"
        );
        cardRataDanBeban.setMetric(
                rataMenit + " mnt",
                "Total beban: " + String.format("%.2f poin", totalBebanFilter)
        );

        // Grafik 1: Jenis Sesi
        List<StudyMateTheme.BarItem> itemJenis = new ArrayList<>();
        if (totalMenitFilter > 0) {
            itemJenis.add(buatBarItem(
                    "Teori", menitTeori, totalMenitFilter,
                    sesiTeori + " sesi  •  Beban " + String.format("%.2f", bebanTeori),
                    StudyMateTheme.INFO
            ));
            itemJenis.add(buatBarItem(
                    "Praktikum", menitPraktikum, totalMenitFilter,
                    sesiPraktikum + " sesi  •  Beban " + String.format("%.2f", bebanPraktikum),
                    StudyMateTheme.TEAL
            ));
            itemJenis.add(buatBarItem(
                    "Review Ujian", menitReview, totalMenitFilter,
                    sesiReview + " sesi  •  Beban " + String.format("%.2f", bebanReview),
                    StudyMateTheme.PURPLE
            ));
        }
        chartJenisSesi.setItems(itemJenis);

        // Grafik 2: Status Sesi (selalu menampilkan perbandingan status dari semua data)
        List<StudyMateTheme.BarItem> itemStatus = new ArrayList<>();
        if (totalMenitSemua > 0) {
            itemStatus.add(buatBarItem(
                    "Selesai", menitSelesaiSemua, totalMenitSemua,
                    countSelesaiSemua + " sesi telah diselesaikan",
                    StudyMateTheme.SUCCESS
            ));
            itemStatus.add(buatBarItem(
                    "Belum (Terjadwal)", menitTerjadwalSemua, totalMenitSemua,
                    countTerjadwalSemua + " sesi sesuai jadwal",
                    StudyMateTheme.WARNING
            ));
            itemStatus.add(buatBarItem(
                    "Belum (Terlambat)", menitTerlambatSemua, totalMenitSemua,
                    countTerlambatSemua + " sesi melewati tanggal jadwal",
                    StudyMateTheme.DANGER
            ));
        }
        chartStatusSesi.setItems(itemStatus);

        // Grafik 3 + Tabel: Per Mata Kuliah (diurutkan dari total menit terbesar)
        List<AkumulasiMatkul> daftarMatkul = new ArrayList<>(petaMatkul.values());
        daftarMatkul.sort(Comparator
                .comparingInt((AkumulasiMatkul a) -> a.totalMenit).reversed()
                .thenComparing(a -> a.namaMatkul));

        List<StudyMateTheme.BarItem> itemMatkul = new ArrayList<>();
        modelDurasiMatkul.setRowCount(0);

        for (AkumulasiMatkul am : daftarMatkul) {
            double kontribusi = (totalMenitFilter == 0) ? 0.0 : (am.totalMenit * 100.0 / totalMenitFilter);
            itemMatkul.add(new StudyMateTheme.BarItem(
                    am.namaMatkul,
                    am.totalMenit + " mnt (" + StudyMateTheme.formatDurasiJamMenit(am.totalMenit) + ")",
                    String.format("%d sesi  •  Selesai %d mnt  •  Belum %d mnt  •  %.1f%% dari total",
                            am.jumlahSesi, am.menitSelesai, am.menitBelum, kontribusi),
                    am.totalMenit,
                    StudyMateTheme.PRIMARY
            ));

            modelDurasiMatkul.addRow(new Object[]{
                am.namaMatkul,
                am.jumlahSesi,
                am.menitSelesai,
                am.menitBelum,
                am.totalMenit,
                StudyMateTheme.formatDurasiJamMenit(am.totalMenit),
                String.format("%.2f", am.totalBeban),
                String.format("%.1f%%", kontribusi)
            });
        }
        chartDurasiMatkul.setItems(itemMatkul);

        // Banner informasi hasil sinkronisasi
        if (semuaDataTerbaru.isEmpty()) {
            statusBanner.showMessage(
                    StudyMateTheme.BannerType.WARNING,
                    "Belum ada data sesi belajar untuk dihitung durasinya (sinkronisasi pukul " + jamSyncTerakhir + ")."
            );
        } else {
            statusBanner.showMessage(
                    StudyMateTheme.BannerType.SUCCESS,
                    "Cakupan " + cakupan + ": " + totalMenitFilter + " menit ("
                    + StudyMateTheme.formatDurasiJamMenit(totalMenitFilter) + ") dari "
                    + dataTersaring.size() + " sesi • Sinkronisasi " + jamSyncTerakhir
            );
        }

        tableDurasiMatkul.revalidate();
        tableDurasiMatkul.repaint();
        revalidate();
        repaint();
    }

    private StudyMateTheme.BarItem buatBarItem(String label, int menit, int totalReferensi,
                                               String detail, java.awt.Color color) {
        double persen = (totalReferensi == 0) ? 0.0 : (menit * 100.0 / totalReferensi);
        String valueText = menit + " mnt (" + StudyMateTheme.formatDurasiJamMenit(menit) + ") - "
                + String.format("%.1f%%", persen);
        return new StudyMateTheme.BarItem(label, valueText, detail, menit, color);
    }
}
