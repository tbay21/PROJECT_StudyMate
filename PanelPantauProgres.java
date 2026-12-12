import java.awt.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List; // Wajib ditulis spesifik agar tidak bentrok dengan java.awt.List
import javax.swing.*;


// Panel halaman Pantau Progres untuk memantau persentase penyelesaian keseluruhan & per mata kuliah
public class PanelPantauProgres extends JPanel {

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    private StudyMateTheme.StatusBanner statusBanner;

    private StudyMateTheme.MetricCard cardTotalSesi;
    private StudyMateTheme.MetricCard cardSesiSelesai;
    private StudyMateTheme.MetricCard cardBelumSelesai;
    private StudyMateTheme.MetricCard cardTerlambat;

    private JLabel lblPersenKeseluruhan;
    private JLabel lblDetailKeseluruhan;
    private StudyMateTheme.ModernProgressBar barKeseluruhan;
    private StudyMateTheme.PillBadge badgeBebanProgres;

    private JPanel panelDaftarMatkul;
    private JPanel panelPrioritas;

    // Kelas internal untuk agregasi progres per mata kuliah
    private static class ProgresMatkul {
        final String namaMatkul;
        int totalSesi;
        int selesai;
        int terlambat;
        int totalDurasi;
        double totalBeban;
        final List<String> daftarTopikBelum = new ArrayList<>();

        ProgresMatkul(String namaMatkul) {
            this.namaMatkul = namaMatkul;
        }

        double getPersenSelesai() {
            return totalSesi == 0 ? 0.0 : (selesai * 100.0 / totalSesi);
        }
    }

    public PanelPantauProgres() {
        initKomponen();
    }

    private void initKomponen() {
        setLayout(new BorderLayout());
        setBackground(StudyMateTheme.BG_CANVAS);

        StudyMateTheme.ScrollablePanel content = new StudyMateTheme.ScrollablePanel();
        content.setBackground(StudyMateTheme.BG_CANVAS);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));

        // 1. Banner status sinkronisasi
        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.setAlignmentX(LEFT_ALIGNMENT);
        statusBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Membuka halaman Pantau Progres...");

        // 2. Grid 4 Kartu KPI Utama
        JPanel gridKpi = new JPanel(new GridLayout(1, 4, 14, 0));
        gridKpi.setOpaque(false);
        gridKpi.setAlignmentX(LEFT_ALIGNMENT);
        gridKpi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 114));

        cardTotalSesi = new StudyMateTheme.MetricCard("Total Sesi", "0", "0 mata kuliah tercatat", StudyMateTheme.PRIMARY);
        cardSesiSelesai = new StudyMateTheme.MetricCard("Sesi Selesai", "0", "0.0% tuntas", StudyMateTheme.SUCCESS);
        cardBelumSelesai = new StudyMateTheme.MetricCard("Sedang Berjalan", "0", "Terjadwal (belum lewat)", StudyMateTheme.WARNING);
        cardTerlambat = new StudyMateTheme.MetricCard("Terlambat", "0", "Tidak ada tunggakan", StudyMateTheme.DANGER);

        gridKpi.add(cardTotalSesi);
        gridKpi.add(cardSesiSelesai);
        gridKpi.add(cardBelumSelesai);
        gridKpi.add(cardTerlambat);

        // 3. Kartu Progres Penyelesaian Keseluruhan
        StudyMateTheme.RoundedPanel overallCard = new StudyMateTheme.RoundedPanel();
        overallCard.setLayout(new BorderLayout(0, 12));
        overallCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        overallCard.setAlignmentX(LEFT_ALIGNMENT);
        overallCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 128));

        JPanel overallTop = new JPanel(new BorderLayout(10, 0));
        overallTop.setOpaque(false);

        JPanel overallText = new JPanel();
        overallText.setOpaque(false);
        overallText.setLayout(new BoxLayout(overallText, BoxLayout.Y_AXIS));

        JLabel lblJudulOverall = new JLabel("Progres Penyelesaian Keseluruhan");
        lblJudulOverall.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulOverall.setForeground(StudyMateTheme.TEXT_PRIMARY);

        lblDetailKeseluruhan = new JLabel("0 dari 0 sesi telah diselesaikan");
        lblDetailKeseluruhan.setFont(StudyMateTheme.FONT_CAPTION);
        lblDetailKeseluruhan.setForeground(StudyMateTheme.TEXT_MUTED);

        overallText.add(lblJudulOverall);
        overallText.add(Box.createVerticalStrut(3));
        overallText.add(lblDetailKeseluruhan);

        JPanel overallRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        overallRight.setOpaque(false);
        badgeBebanProgres = new StudyMateTheme.PillBadge("Beban Selesai: 0.00 / 0.00", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        lblPersenKeseluruhan = new JLabel("0.0%");
        lblPersenKeseluruhan.setFont(StudyMateTheme.FONT_METRIC_VALUE);
        lblPersenKeseluruhan.setForeground(StudyMateTheme.PRIMARY);
        overallRight.add(badgeBebanProgres);
        overallRight.add(lblPersenKeseluruhan);

        overallTop.add(overallText, BorderLayout.CENTER);
        overallTop.add(overallRight, BorderLayout.EAST);

        barKeseluruhan = new StudyMateTheme.ModernProgressBar(0.0, StudyMateTheme.PRIMARY);
        barKeseluruhan.setPreferredSize(new Dimension(200, 16));

        overallCard.add(overallTop, BorderLayout.NORTH);
        overallCard.add(barKeseluruhan, BorderLayout.CENTER);

        // 4. Bagian Bawah 2 Kolom: Progres per Mata Kuliah (kiri) + Topik Prioritas (kanan)
        JPanel bottomGrid = new JPanel(new GridBagLayout());
        bottomGrid.setOpaque(false);
        bottomGrid.setAlignmentX(LEFT_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.weighty = 1.0;

        // Kartu kiri: Daftar progres per mata kuliah
        StudyMateTheme.RoundedPanel cardMatkul = new StudyMateTheme.RoundedPanel();
        cardMatkul.setLayout(new BorderLayout(0, 12));
        cardMatkul.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel headerMatkul = new JPanel();
        headerMatkul.setOpaque(false);
        headerMatkul.setLayout(new BoxLayout(headerMatkul, BoxLayout.Y_AXIS));
        JLabel lblJudulMatkul = new JLabel("Progres Penyelesaian per Mata Kuliah");
        lblJudulMatkul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulMatkul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSubMatkul = new JLabel("Diurutkan berdasarkan persentase dan jumlah sesi tiap mata kuliah.");
        lblSubMatkul.setFont(StudyMateTheme.FONT_CAPTION);
        lblSubMatkul.setForeground(StudyMateTheme.TEXT_MUTED);
        headerMatkul.add(lblJudulMatkul);
        headerMatkul.add(Box.createVerticalStrut(3));
        headerMatkul.add(lblSubMatkul);

        panelDaftarMatkul = new JPanel();
        panelDaftarMatkul.setOpaque(false);
        panelDaftarMatkul.setLayout(new BoxLayout(panelDaftarMatkul, BoxLayout.Y_AXIS));

        cardMatkul.add(headerMatkul, BorderLayout.NORTH);
        cardMatkul.add(panelDaftarMatkul, BorderLayout.CENTER);

        // Kartu kanan: Topik prioritas / perlu perhatian
        StudyMateTheme.RoundedPanel cardPrioritas = new StudyMateTheme.RoundedPanel();
        cardPrioritas.setLayout(new BorderLayout(0, 12));
        cardPrioritas.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel headerPrioritas = new JPanel();
        headerPrioritas.setOpaque(false);
        headerPrioritas.setLayout(new BoxLayout(headerPrioritas, BoxLayout.Y_AXIS));
        JLabel lblJudulPrioritas = new JLabel("Sesi Perlu Perhatian");
        lblJudulPrioritas.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulPrioritas.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSubPrioritas = new JLabel("Daftar sesi terlambat dan jadwal terdekat yang belum selesai.");
        lblSubPrioritas.setFont(StudyMateTheme.FONT_CAPTION);
        lblSubPrioritas.setForeground(StudyMateTheme.TEXT_MUTED);
        headerPrioritas.add(lblJudulPrioritas);
        headerPrioritas.add(Box.createVerticalStrut(3));
        headerPrioritas.add(lblSubPrioritas);

        panelPrioritas = new JPanel();
        panelPrioritas.setOpaque(false);
        panelPrioritas.setLayout(new BoxLayout(panelPrioritas, BoxLayout.Y_AXIS));

        cardPrioritas.add(headerPrioritas, BorderLayout.NORTH);
        cardPrioritas.add(panelPrioritas, BorderLayout.CENTER);

        gbc.gridx = 0;
        gbc.weightx = 0.62;
        gbc.insets = new Insets(0, 0, 0, 16);
        bottomGrid.add(cardMatkul, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.38;
        gbc.insets = new Insets(0, 0, 0, 0);
        bottomGrid.add(cardPrioritas, gbc);

        content.add(statusBanner);
        content.add(Box.createVerticalStrut(14));
        content.add(gridKpi);
        content.add(Box.createVerticalStrut(14));
        content.add(overallCard);
        content.add(Box.createVerticalStrut(16));
        content.add(bottomGrid);

        JScrollPane scrollPane = new JScrollPane(content);
        StudyMateTheme.stylePageScrollPane(scrollPane);
        add(scrollPane, BorderLayout.CENTER);
    }

    // Menampilkan status loading secara aman di EDT
    public void tampilkanSedangMemuat() {
        SwingUtilities.invokeLater(() -> {
            statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Menyinkronkan data progres belajar dari database...");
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

    // Memperbarui seluruh ringkasan progres keseluruhan & per mata kuliah di EDT
    public void tampilkanDataProgres(List<SesiBelajar> daftarSesi) {
        SwingUtilities.invokeLater(() -> {
            List<SesiBelajar> data = (daftarSesi != null) ? daftarSesi : new ArrayList<>();

            int totalSesi = data.size();
            int jumlahSelesai = 0;
            int jumlahTerlambat = 0;
            int jumlahTerjadwal = 0;
            double totalBeban = 0.0;
            double bebanSelesai = 0.0;

            Map<String, ProgresMatkul> petaMatkul = new LinkedHashMap<>();
            List<SesiBelajar> sesiBelum = new ArrayList<>();

            for (SesiBelajar sesi : data) {
                DapatDipantau pantauan = sesi;
                double beban = sesi.hitungBebanBelajar();
                totalBeban += beban;

                ProgresMatkul pm = petaMatkul.computeIfAbsent(sesi.getMataKuliah(), ProgresMatkul::new);
                pm.totalSesi++;
                pm.totalDurasi += sesi.getDurasiMenit();
                pm.totalBeban += beban;

                if (pantauan.isSelesai()) {
                    jumlahSelesai++;
                    bebanSelesai += beban;
                    pm.selesai++;
                } else {
                    sesiBelum.add(sesi);
                    pm.daftarTopikBelum.add(sesi.getTopik());
                    if (sesi.isTerlambat()) {
                        jumlahTerlambat++;
                        pm.terlambat++;
                    } else {
                        jumlahTerjadwal++;
                    }
                }
            }

            double persenKeseluruhan = (totalSesi == 0) ? 0.0 : (jumlahSelesai * 100.0 / totalSesi);
            Color warnaKeseluruhan = (totalSesi == 0)
                    ? StudyMateTheme.TEXT_MUTED
                    : StudyMateTheme.colorForProgress(persenKeseluruhan);

            // Perbarui KPI Cards
            cardTotalSesi.setMetric(
                    String.valueOf(totalSesi),
                    petaMatkul.size() + " mata kuliah terdaftar"
            );
            cardSesiSelesai.setMetric(
                    String.valueOf(jumlahSelesai),
                    String.format("%.1f%% dari seluruh sesi", persenKeseluruhan)
            );
            cardBelumSelesai.setMetric(
                    String.valueOf(jumlahTerjadwal),
                    jumlahTerjadwal == 0 ? "Tidak ada sesi menunggu" : "Terjadwal sesuai waktu"
            );
            cardTerlambat.setMetric(
                    String.valueOf(jumlahTerlambat),
                    jumlahTerlambat == 0 ? "Semua jadwal terkendali" : "Lewat tanggal & belum selesai"
            );
            cardTerlambat.setAccentColor(jumlahTerlambat == 0 ? StudyMateTheme.SUCCESS : StudyMateTheme.DANGER);

            // Perbarui kartu progres keseluruhan
            lblPersenKeseluruhan.setText(String.format("%.1f%%", persenKeseluruhan));
            lblPersenKeseluruhan.setForeground(warnaKeseluruhan);
            lblDetailKeseluruhan.setText(
                    jumlahSelesai + " dari " + totalSesi + " sesi selesai  |  "
                    + jumlahTerjadwal + " terjadwal  |  " + jumlahTerlambat + " terlambat"
            );
            barKeseluruhan.setProgress(persenKeseluruhan, warnaKeseluruhan);
            badgeBebanProgres.setText(String.format("Beban Selesai: %.2f / %.2f", bebanSelesai, totalBeban));

            // Bangun ulang daftar progres per mata kuliah secara dinamis
            panelDaftarMatkul.removeAll();
            if (petaMatkul.isEmpty()) {
                panelDaftarMatkul.add(buatEmptyState(
                        "Belum ada sesi belajar tercatat.",
                        "Tambahkan sesi melalui menu Form Sesi Belajar untuk mulai memantau progres."
                ));
            } else {
                List<ProgresMatkul> daftarUrut = new ArrayList<>(petaMatkul.values());
                daftarUrut.sort(Comparator
                        .comparingDouble(ProgresMatkul::getPersenSelesai).reversed()
                        .thenComparing(Comparator.comparingInt((ProgresMatkul p) -> p.totalSesi).reversed())
                        .thenComparing(p -> p.namaMatkul));

                for (int i = 0; i < daftarUrut.size(); i++) {
                    panelDaftarMatkul.add(buatItemProgresMatkul(daftarUrut.get(i)));
                    if (i < daftarUrut.size() - 1) {
                        panelDaftarMatkul.add(Box.createVerticalStrut(10));
                    }
                }
            }
            panelDaftarMatkul.revalidate();
            panelDaftarMatkul.repaint();

            // Bangun ulang daftar sesi prioritas (terlambat dulu, lalu tanggal terdekat)
            panelPrioritas.removeAll();
            if (totalSesi == 0) {
                panelPrioritas.add(buatEmptyState(
                        "Belum ada jadwal aktif.",
                        "Daftar sesi prioritas akan muncul otomatis setelah Anda menambahkan rencana belajar."
                ));
            } else if (sesiBelum.isEmpty()) {
                panelPrioritas.add(buatEmptyState(
                        "Luar biasa! Semua sesi sudah selesai.",
                        "Tidak ada sesi terlambat maupun sesi yang tertunda saat ini."
                ));
            } else {
                sesiBelum.sort(Comparator
                        .comparing(SesiBelajar::isTerlambat).reversed()
                        .thenComparing(SesiBelajar::getTanggalJadwal)
                        .thenComparingInt(SesiBelajar::getIdSesi));

                int batas = Math.min(6, sesiBelum.size());
                for (int i = 0; i < batas; i++) {
                    panelPrioritas.add(buatItemPrioritas(sesiBelum.get(i)));
                    if (i < batas - 1) {
                        panelPrioritas.add(Box.createVerticalStrut(10));
                    }
                }
                if (sesiBelum.size() > batas) {
                    JLabel lblSisa = new JLabel("+ " + (sesiBelum.size() - batas) + " sesi belum selesai lainnya (lihat halaman Riwayat)");
                    lblSisa.setFont(StudyMateTheme.FONT_CAPTION);
                    lblSisa.setForeground(StudyMateTheme.TEXT_MUTED);
                    lblSisa.setBorder(BorderFactory.createEmptyBorder(10, 4, 0, 0));
                    lblSisa.setAlignmentX(LEFT_ALIGNMENT);
                    panelPrioritas.add(lblSisa);
                }
            }
            panelPrioritas.revalidate();
            panelPrioritas.repaint();

            String jamSync = LocalTime.now().format(FORMAT_JAM);
            if (totalSesi == 0) {
                statusBanner.showMessage(
                        StudyMateTheme.BannerType.WARNING,
                        "Database belum memiliki data sesi belajar (sinkronisasi pukul " + jamSync + ")."
                );
            } else {
                statusBanner.showMessage(
                        StudyMateTheme.BannerType.SUCCESS,
                        "Progres belajar diperbarui dari " + totalSesi + " sesi pada " + petaMatkul.size()
                        + " mata kuliah (sinkronisasi pukul " + jamSync + ")."
                );
            }

            revalidate();
            repaint();
        });
    }

    // Membangun satu kartu baris progres mata kuliah
    private JPanel buatItemProgresMatkul(ProgresMatkul pm) {
        StudyMateTheme.RoundedPanel rowCard = new StudyMateTheme.RoundedPanel(10, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
        rowCard.setLayout(new BorderLayout(0, 8));
        rowCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        rowCard.setAlignmentX(LEFT_ALIGNMENT);
        rowCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 106));

        double persen = pm.getPersenSelesai();
        Color barColor = StudyMateTheme.colorForProgress(persen);

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);

        JLabel lblNama = new JLabel(pm.namaMatkul);
        lblNama.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblNama.setForeground(StudyMateTheme.TEXT_PRIMARY);

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        badges.setOpaque(false);
        if (pm.terlambat > 0) {
            badges.add(new StudyMateTheme.PillBadge(
                    pm.terlambat + " TERLAMBAT",
                    StudyMateTheme.DANGER_SOFT,
                    StudyMateTheme.DANGER_TEXT
            ));
        }
        badges.add(new StudyMateTheme.PillBadge(
                pm.selesai + " / " + pm.totalSesi + " sesi",
                StudyMateTheme.PRIMARY_SOFT,
                StudyMateTheme.PRIMARY
        ));
        JLabel lblPersen = new JLabel(String.format("%.0f%%", persen));
        lblPersen.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblPersen.setForeground(barColor);
        badges.add(lblPersen);

        topRow.add(lblNama, BorderLayout.CENTER);
        topRow.add(badges, BorderLayout.EAST);

        StudyMateTheme.ModernProgressBar bar = new StudyMateTheme.ModernProgressBar(persen, barColor);
        bar.setPreferredSize(new Dimension(180, 10));

        String infoBawah = "Durasi total: " + StudyMateTheme.formatDurasiJamMenit(pm.totalDurasi)
                + "  |  Beban: " + String.format("%.2f", pm.totalBeban);
        if (!pm.daftarTopikBelum.isEmpty()) {
            String topikBerikutnya = pm.daftarTopikBelum.get(0);
            if (topikBerikutnya.length() > 36) {
                topikBerikutnya = topikBerikutnya.substring(0, 33) + "...";
            }
            infoBawah += "  |  Sisa topik: " + topikBerikutnya;
        } else {
            infoBawah += "  |  Semua topik tuntas";
        }
        JLabel lblBawah = new JLabel(infoBawah);
        lblBawah.setFont(StudyMateTheme.FONT_CAPTION);
        lblBawah.setForeground(StudyMateTheme.TEXT_MUTED);

        rowCard.add(topRow, BorderLayout.NORTH);
        rowCard.add(bar, BorderLayout.CENTER);
        rowCard.add(lblBawah, BorderLayout.SOUTH);
        return rowCard;
    }

    // Membangun satu kartu kecil sesi prioritas (terlambat / jadwal terdekat)
    private JPanel buatItemPrioritas(SesiBelajar sesi) {
        boolean terlambat = sesi.isTerlambat();
        Color bg = terlambat ? StudyMateTheme.DANGER_SOFT : StudyMateTheme.BG_SUBTLE;
        Color border = terlambat ? new Color(254, 202, 202) : StudyMateTheme.BORDER_SOFT;

        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel(10, bg, border);
        card.setLayout(new BorderLayout(8, 4));
        card.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));

        JPanel top = new JPanel(new BorderLayout(6, 0));
        top.setOpaque(false);

        JLabel lblTopik = new JLabel(sesi.getTopik());
        lblTopik.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblTopik.setForeground(StudyMateTheme.TEXT_PRIMARY);

        StudyMateTheme.PillBadge badge = terlambat
                ? new StudyMateTheme.PillBadge("TERLAMBAT", StudyMateTheme.DANGER, Color.WHITE)
                : new StudyMateTheme.PillBadge("TERJADWAL", StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);

        top.add(lblTopik, BorderLayout.CENTER);
        top.add(badge, BorderLayout.EAST);

        JLabel lblMeta = new JLabel(
                sesi.getMataKuliah() + "  •  " + sesi.getTanggalJadwal()
                + "  •  " + sesi.getDurasiMenit() + " mnt"
        );
        lblMeta.setFont(StudyMateTheme.FONT_CAPTION);
        lblMeta.setForeground(terlambat ? StudyMateTheme.DANGER_TEXT : StudyMateTheme.TEXT_SECONDARY);

        card.add(top, BorderLayout.NORTH);
        card.add(lblMeta, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buatEmptyState(String judul, String keterangan) {
        StudyMateTheme.RoundedPanel empty = new StudyMateTheme.RoundedPanel(10, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
        empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));
        empty.setBorder(BorderFactory.createEmptyBorder(22, 18, 22, 18));
        empty.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        lblJudul.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblKet = new JLabel("<html><body style='width:280px; color:#64748B;'>" + StudyMateTheme.escapeHtml(keterangan) + "</body></html>");
        lblKet.setFont(StudyMateTheme.FONT_CAPTION);
        lblKet.setAlignmentX(LEFT_ALIGNMENT);

        empty.add(lblJudul);
        empty.add(Box.createVerticalStrut(4));
        empty.add(lblKet);
        return empty;
    }
}
