import java.awt.*;
import java.time.*;
import java.time.format.*;
import javax.swing.*;
import javax.swing.event.*;


// Panel halaman Form Sesi Belajar untuk menambah sesi baru atau mengedit sesi yang sudah ada
public class PanelFormSesi extends JPanel {

    // Listener untuk memberi tahu MainFrame bahwa operasi simpan/update berhasil
    public interface ListenerFormSesi {
        void onSimpanSukses(String pesan);
    }

    private final JadwalDAO jadwalDAO; // DAO untuk akses database
    private final ListenerFormSesi listener; // Callback ke MainFrame

    private JTextField txtMataKuliah; // Input nama mata kuliah
    private JTextField txtTopik; // Input topik belajar
    private JComboBox<String> cmbJenisSesi; // Pilihan TEORI, PRAKTIKUM, REVIEW_UJIAN
    private JTextField txtTanggal; // Input tanggal jadwal (YYYY-MM-DD)
    private JTextField txtDurasi; // Input durasi dalam menit
    private JTextField txtCatatanKhusus; // Input detail khusus sesi
    private JComboBox<String> cmbStatus; // Pilihan status BELUM atau SELESAI
    private JLabel lblHintCatatan; // Label petunjuk detail khusus sesuai jenis sesi

    private StudyMateTheme.PillBadge badgeMode; // Penanda mode tambah vs mode edit
    private StudyMateTheme.StatusBanner statusBanner; // Umpan balik status & validasi inline

    private StudyMateTheme.ModernButton btnSimpan; // Tombol tambah sesi baru
    private StudyMateTheme.ModernButton btnUpdate; // Tombol simpan perubahan data yang sedang diedit
    private StudyMateTheme.ModernButton btnReset; // Tombol mengosongkan/mereset form

    // Komponen kartu pratinjau beban belajar secara real-time
    private JLabel lblPreviewJenis;
    private JLabel lblPreviewBobot;
    private JLabel lblPreviewDurasi;
    private JLabel lblPreviewBeban;
    private JLabel lblPreviewDetail;

    private int idSesiSedangDiedit = 0; // Menyimpan ID sesi saat mode edit aktif (0 berarti mode tambah)
    private boolean sedangMenyimpan = false; // Mencegah klik ganda saat thread database sedang berjalan

    // Constructor panel form sesi
    public PanelFormSesi(JadwalDAO jadwalDAO, ListenerFormSesi listener) {
        this.jadwalDAO = jadwalDAO;
        this.listener = listener;
        initKomponen();
        perbaruiHintCatatan();
        perbaruiPratinjauBeban();
        aturModeTambah();
    }

    // Membangun tata letak modern 2 kolom (kartu form utama + kartu pratinjau & panduan)
    private void initKomponen() {
        setLayout(new BorderLayout());
        setBackground(StudyMateTheme.BG_CANVAS);

        StudyMateTheme.ScrollablePanel wrapper = new StudyMateTheme.ScrollablePanel();
        wrapper.setLayout(new GridBagLayout());
        wrapper.setBackground(StudyMateTheme.BG_CANVAS);
        wrapper.setBorder(BorderFactory.createEmptyBorder(16, 22, 18, 22));

        GridBagConstraints rootGbc = new GridBagConstraints();
        rootGbc.gridy = 0;
        rootGbc.fill = GridBagConstraints.BOTH;
        rootGbc.anchor = GridBagConstraints.NORTHWEST;
        rootGbc.weighty = 1.0;

        // Kolom kiri (utama): Kartu Form Input
        rootGbc.gridx = 0;
        rootGbc.weightx = 0.65;
        rootGbc.insets = new Insets(0, 0, 0, 16);
        wrapper.add(buatKartuForm(), rootGbc);

        // Kolom kanan: Kartu Pratinjau Beban Belajar & Panduan
        rootGbc.gridx = 1;
        rootGbc.weightx = 0.35;
        rootGbc.insets = new Insets(0, 0, 0, 0);
        wrapper.add(buatPanelSamping(), rootGbc);

        JScrollPane scrollPane = new JScrollPane(wrapper);
        StudyMateTheme.stylePageScrollPane(scrollPane);
        add(scrollPane, BorderLayout.CENTER);
    }

    // Membangun kartu form utama berisi field input, validasi inline, dan tombol aksi
    private JPanel buatKartuForm() {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        // Header kartu + mode badge + banner umpan balik status
        JPanel headerArea = new JPanel();
        headerArea.setOpaque(false);
        headerArea.setLayout(new BoxLayout(headerArea, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout(10, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(LEFT_ALIGNMENT);

        JPanel titleText = new JPanel();
        titleText.setOpaque(false);
        titleText.setLayout(new BoxLayout(titleText, BoxLayout.Y_AXIS));
        JLabel lblJudul = new JLabel("Detail Rencana & Sesi Belajar");
        lblJudul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSub = new JLabel("Lengkapi informasi mata kuliah, jadwal, durasi, serta catatan sesi belajar.");
        lblSub.setFont(StudyMateTheme.FONT_CAPTION);
        lblSub.setForeground(StudyMateTheme.TEXT_MUTED);
        titleText.add(lblJudul);
        titleText.add(Box.createVerticalStrut(3));
        titleText.add(lblSub);

        badgeMode = new StudyMateTheme.PillBadge("MODE TAMBAH", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        badgeWrap.setOpaque(false);
        badgeWrap.add(badgeMode);

        titleRow.add(titleText, BorderLayout.CENTER);
        titleRow.add(badgeWrap, BorderLayout.EAST);

        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.setAlignmentX(LEFT_ALIGNMENT);
        statusBanner.showMessage(
                StudyMateTheme.BannerType.INFO,
                "Isi formulir di bawah lalu klik 'Tambah Sesi' untuk menyimpan jadwal belajar ke database."
        );

        headerArea.add(titleRow);
        headerArea.add(Box.createVerticalStrut(10));
        headerArea.add(statusBanner);

        card.add(headerArea, BorderLayout.NORTH);

        // Area field input dengan GridBagLayout rapi 2 kolom
        JPanel panelInput = new JPanel(new GridBagLayout());
        panelInput.setOpaque(false);

        txtMataKuliah = new JTextField(20);
        txtTopik = new JTextField(20);
        cmbJenisSesi = new JComboBox<>(new String[]{"TEORI", "PRAKTIKUM", "REVIEW_UJIAN"});
        txtTanggal = new JTextField(LocalDate.now().toString(), 14);
        txtDurasi = new JTextField("60", 12);
        txtCatatanKhusus = new JTextField(20);
        cmbStatus = new JComboBox<>(new String[]{"BELUM", "SELESAI"});
        lblHintCatatan = new JLabel();
        lblHintCatatan.setFont(StudyMateTheme.FONT_CAPTION);
        lblHintCatatan.setForeground(StudyMateTheme.TEXT_MUTED);

        StudyMateTheme.styleTextField(txtMataKuliah);
        StudyMateTheme.styleTextField(txtTopik);
        StudyMateTheme.styleComboBox(cmbJenisSesi);
        StudyMateTheme.styleTextField(txtTanggal);
        StudyMateTheme.styleTextField(txtDurasi);
        StudyMateTheme.styleTextField(txtCatatanKhusus);
        StudyMateTheme.styleComboBox(cmbStatus);

        txtMataKuliah.setToolTipText("Contoh: Pemrograman Berorientasi Objek");
        txtTopik.setToolTipText("Contoh: Polymorphism & Java Swing CardLayout");
        txtTanggal.setToolTipText("Format wajib YYYY-MM-DD, contoh: " + LocalDate.now());
        txtDurasi.setToolTipText("Masukkan angka bulat lebih dari 0 (satuan menit)");

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;

        // Baris 0: Mata Kuliah (kolom kiri) & Topik Belajar (kolom kanan)
        tambahField(panelInput, gbc, 0, 0, 1, "Mata Kuliah *", txtMataKuliah, "Maksimal 100 karakter");
        tambahField(panelInput, gbc, 1, 0, 1, "Topik Belajar *", txtTopik, "Maksimal 150 karakter");

        // Baris 1: Jenis Sesi (kiri) & Status (kanan)
        tambahField(panelInput, gbc, 0, 1, 1, "Jenis Sesi *", cmbJenisSesi, "Menentukan bobot beban belajar");
        tambahField(panelInput, gbc, 1, 1, 1, "Status *", cmbStatus, "Pilih BELUM atau SELESAI");

        // Baris 2: Tanggal (kiri) + tombol cepat Hari Ini/Besok, Durasi (kanan) + chip preset
        JPanel tanggalBox = new JPanel(new BorderLayout(0, 6));
        tanggalBox.setOpaque(false);
        tanggalBox.add(txtTanggal, BorderLayout.CENTER);
        JPanel quickTanggal = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        quickTanggal.setOpaque(false);
        StudyMateTheme.ModernButton btnHariIni = new StudyMateTheme.ModernButton("Hari Ini", StudyMateTheme.ButtonVariant.CHIP);
        StudyMateTheme.ModernButton btnBesok = new StudyMateTheme.ModernButton("Besok", StudyMateTheme.ButtonVariant.CHIP);
        btnHariIni.addActionListener(e -> {
            txtTanggal.setText(LocalDate.now().toString());
            StudyMateTheme.setFieldNormalBorder(txtTanggal);
        });
        btnBesok.addActionListener(e -> {
            txtTanggal.setText(LocalDate.now().plusDays(1).toString());
            StudyMateTheme.setFieldNormalBorder(txtTanggal);
        });
        quickTanggal.add(btnHariIni);
        quickTanggal.add(btnBesok);
        tanggalBox.add(quickTanggal, BorderLayout.SOUTH);

        JPanel durasiBox = new JPanel(new BorderLayout(0, 6));
        durasiBox.setOpaque(false);
        durasiBox.add(txtDurasi, BorderLayout.CENTER);
        JPanel quickDurasi = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        quickDurasi.setOpaque(false);
        int[] presetMenit = {30, 60, 90, 120};
        for (int menit : presetMenit) {
            StudyMateTheme.ModernButton chip = new StudyMateTheme.ModernButton(menit + " mnt", StudyMateTheme.ButtonVariant.CHIP);
            chip.addActionListener(e -> {
                txtDurasi.setText(String.valueOf(menit));
                StudyMateTheme.setFieldNormalBorder(txtDurasi);
                perbaruiPratinjauBeban();
            });
            quickDurasi.add(chip);
        }
        durasiBox.add(quickDurasi, BorderLayout.SOUTH);

        tambahField(panelInput, gbc, 0, 2, 1, "Tanggal (YYYY-MM-DD) *", tanggalBox, "Format standar: YYYY-MM-DD");
        tambahField(panelInput, gbc, 1, 2, 1, "Durasi (Menit) *", durasiBox, "Harus angka bulat positif (> 0)");

        // Baris 3: Catatan Khusus (span 2 kolom) + Petunjuk Catatan dinamis
        JPanel catatanBox = new JPanel(new BorderLayout(0, 5));
        catatanBox.setOpaque(false);
        catatanBox.add(txtCatatanKhusus, BorderLayout.CENTER);
        catatanBox.add(lblHintCatatan, BorderLayout.SOUTH);
        tambahField(panelInput, gbc, 0, 3, 2, "Catatan Khusus (Opsional)", catatanBox, null);

        // Spacer agar isi grid tetap rata atas
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        gbc.weighty = 1.0;
        panelInput.add(Box.createVerticalGlue(), gbc);

        card.add(panelInput, BorderLayout.CENTER);

        // Bagian bawah: garis pemisah + keterangan wajib + tombol aksi
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudyMateTheme.BORDER_SOFT),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)
        ));

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        panelTombol.setOpaque(false);

        btnReset = new StudyMateTheme.ModernButton("Reset Form", StudyMateTheme.ButtonVariant.SECONDARY);
        btnUpdate = new StudyMateTheme.ModernButton("Simpan Perubahan", StudyMateTheme.ButtonVariant.SUCCESS);
        btnSimpan = new StudyMateTheme.ModernButton("Tambah Sesi", StudyMateTheme.ButtonVariant.PRIMARY);

        panelTombol.add(btnReset);
        panelTombol.add(btnUpdate);
        panelTombol.add(btnSimpan);

        JLabel lblWajib = new JLabel("* Wajib diisi");
        lblWajib.setFont(StudyMateTheme.FONT_CAPTION);
        lblWajib.setForeground(StudyMateTheme.TEXT_MUTED);

        footer.add(lblWajib, BorderLayout.WEST);
        footer.add(panelTombol, BorderLayout.EAST);

        card.add(footer, BorderLayout.SOUTH);

        // Listener interaktif untuk pembaruan petunjuk dan pratinjau beban belajar
        cmbJenisSesi.addActionListener(e -> {
            perbaruiHintCatatan();
            perbaruiPratinjauBeban();
        });

        DocumentListener livePreviewListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                perbaruiPratinjauBeban();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                perbaruiPratinjauBeban();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                perbaruiPratinjauBeban();
            }
        };
        txtDurasi.getDocument().addDocumentListener(livePreviewListener);
        txtCatatanKhusus.getDocument().addDocumentListener(livePreviewListener);

        // Event tombol aksi
        btnSimpan.addActionListener(e -> prosesSimpan(SimpanSesiRunnable.ModeAksi.TAMBAH));
        btnUpdate.addActionListener(e -> prosesSimpan(SimpanSesiRunnable.ModeAksi.UPDATE));
        btnReset.addActionListener(e -> {
            resetForm();
            tampilkanStatus(StudyMateTheme.BannerType.INFO, "Form berhasil dikosongkan dan kembali ke mode tambah sesi.");
        });

        return card;
    }

    // Membangun panel kanan berisi pratinjau beban belajar polimorfik & panduan singkat
    private JPanel buatPanelSamping() {
        JPanel sidePanel = new JPanel();
        sidePanel.setOpaque(false);
        sidePanel.setLayout(new BoxLayout(sidePanel, BoxLayout.Y_AXIS));

        // Kartu 1: Pratinjau Beban Belajar
        StudyMateTheme.RoundedPanel previewCard = new StudyMateTheme.RoundedPanel();
        previewCard.setLayout(new BorderLayout(0, 10));
        previewCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 20));
        previewCard.setAlignmentX(LEFT_ALIGNMENT);
        previewCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 235));

        JLabel lblJudulPreview = new JLabel("Pratinjau Beban Belajar");
        lblJudulPreview.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulPreview.setForeground(StudyMateTheme.TEXT_PRIMARY);

        JPanel previewGrid = new JPanel();
        previewGrid.setOpaque(false);
        previewGrid.setLayout(new BoxLayout(previewGrid, BoxLayout.Y_AXIS));

        lblPreviewJenis = buatBarisPreview(previewGrid, "Jenis Sesi", "Teori");
        lblPreviewBobot = buatBarisPreview(previewGrid, "Bobot Polimorfik", "1.00x / jam");
        lblPreviewDurasi = buatBarisPreview(previewGrid, "Estimasi Durasi", "60 mnt (1 jam)");
        lblPreviewBeban = buatBarisPreview(previewGrid, "Estimasi Beban", "1.00 poin");
        lblPreviewBeban.setForeground(StudyMateTheme.PRIMARY);
        lblPreviewBeban.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblPreviewDetail = buatBarisPreview(previewGrid, "Label Detail", "Materi Teori");

        previewCard.add(lblJudulPreview, BorderLayout.NORTH);
        previewCard.add(previewGrid, BorderLayout.CENTER);

        // Kartu 2: Panduan Pengisian
        StudyMateTheme.RoundedPanel guideCard = new StudyMateTheme.RoundedPanel();
        guideCard.setLayout(new BorderLayout(0, 10));
        guideCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        guideCard.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblJudulGuide = new JLabel("Panduan Jenis Sesi & Validasi");
        lblJudulGuide.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulGuide.setForeground(StudyMateTheme.TEXT_PRIMARY);

        JLabel lblIsiGuide = new JLabel(
                "<html><body style='width:205px; color:#475569; line-height:1.45;'>"
                + "<b>TEORI (1.0x)</b>: Membaca modul, catatan kuliah, atau memahami konsep.<br><br>"
                + "<b>PRAKTIKUM (1.25x)</b>: Implementasi kode, latihan lab, dan eksperimen alat.<br><br>"
                + "<b>REVIEW_UJIAN (1.5x)</b>: Latihan soal intensif dan persiapan UTS/UAS.<br><br>"
                + "<b>Tips</b>: Gunakan format tanggal <code>YYYY-MM-DD</code>. Sesi berstatus <b>BELUM</b> yang lewat hari ini otomatis ditandai terlambat."
                + "</body></html>"
        );
        lblIsiGuide.setFont(StudyMateTheme.FONT_CAPTION);
        lblIsiGuide.setVerticalAlignment(javax.swing.SwingConstants.TOP);

        guideCard.add(lblJudulGuide, BorderLayout.NORTH);
        guideCard.add(lblIsiGuide, BorderLayout.CENTER);

        sidePanel.add(previewCard);
        sidePanel.add(Box.createVerticalStrut(14));
        sidePanel.add(guideCard);
        sidePanel.add(Box.createVerticalGlue());
        return sidePanel;
    }

    private JLabel buatBarisPreview(JPanel container, String label, String initialValue) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
        row.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblKiri = new JLabel(label);
        lblKiri.setFont(StudyMateTheme.FONT_CAPTION);
        lblKiri.setForeground(StudyMateTheme.TEXT_MUTED);

        JLabel lblKanan = new JLabel(initialValue);
        lblKanan.setFont(StudyMateTheme.FONT_BODY_BOLD);
        lblKanan.setForeground(StudyMateTheme.TEXT_PRIMARY);
        lblKanan.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 2));

        row.add(lblKiri, BorderLayout.WEST);
        row.add(lblKanan, BorderLayout.EAST);
        container.add(row);
        return lblKanan;
    }

    // Method pembantu untuk menaruh pasangan label, komponen input, dan teks bantuan ke GridBagLayout
    private void tambahField(JPanel panel, GridBagConstraints gbc, int col, int row, int colSpan,
                             String labelText, java.awt.Component comp, String helperText) {
        JPanel fieldBlock = new JPanel(new BorderLayout(0, 5));
        fieldBlock.setOpaque(false);

        JLabel lbl = new JLabel(labelText);
        lbl.setFont(StudyMateTheme.FONT_LABEL);
        lbl.setForeground(StudyMateTheme.TEXT_PRIMARY);
        fieldBlock.add(lbl, BorderLayout.NORTH);
        fieldBlock.add(comp, BorderLayout.CENTER);

        if (helperText != null && !helperText.isEmpty()) {
            JLabel helper = new JLabel(helperText);
            helper.setFont(StudyMateTheme.FONT_CAPTION);
            helper.setForeground(StudyMateTheme.TEXT_MUTED);
            fieldBlock.add(helper, BorderLayout.SOUTH);
        }

        gbc.gridx = col;
        gbc.gridy = row;
        gbc.gridwidth = colSpan;
        gbc.weightx = (colSpan == 2) ? 1.0 : 0.5;
        gbc.weighty = 0.0;
        gbc.insets = new Insets(0, col == 0 ? 0 : 12, 11, 0);
        panel.add(fieldBlock, gbc);
    }

    // Menyesuaikan petunjuk catatan khusus berdasarkan pilihan jenis sesi
    private void perbaruiHintCatatan() {
        String jenis = (String) cmbJenisSesi.getSelectedItem();
        if ("PRAKTIKUM".equals(jenis)) {
            lblHintCatatan.setText("Petunjuk Catatan: Contoh alat/lab seperti 'Laptop + JDK + MySQL'");
        } else if ("REVIEW_UJIAN".equals(jenis)) {
            lblHintCatatan.setText("Petunjuk Catatan: Contoh target ujian seperti 'Latihan UAS - Kesulitan 4/5'");
        } else {
            lblHintCatatan.setText("Petunjuk Catatan: Contoh referensi seperti 'Bab 4 Polymorphism (25 halaman)'");
        }
    }

    // Menghitung pratinjau beban belajar menggunakan subclass SesiBelajar secara aman
    private void perbaruiPratinjauBeban() {
        String jenis = (String) cmbJenisSesi.getSelectedItem();
        String catatan = txtCatatanKhusus.getText() == null ? "" : txtCatatanKhusus.getText().trim();

        lblPreviewJenis.setText(StudyMateTheme.formatNamaJenisSesi(jenis));
        if ("PRAKTIKUM".equals(jenis)) {
            lblPreviewBobot.setText("1.25x / jam");
        } else if ("REVIEW_UJIAN".equals(jenis)) {
            lblPreviewBobot.setText("1.50x / jam");
        } else {
            lblPreviewBobot.setText("1.00x / jam");
        }

        try {
            int durasi = Integer.parseInt(txtDurasi.getText().trim());
            if (durasi > 0) {
                SesiBelajar previewObj = buatObjekSesi(0, "Preview", "Preview", jenis, LocalDate.now(), durasi, catatan, "BELUM");
                lblPreviewDurasi.setText(durasi + " mnt (" + StudyMateTheme.formatDurasiJamMenit(durasi) + ")");
                lblPreviewBeban.setText(String.format("%.2f poin", previewObj.hitungBebanBelajar()));
                lblPreviewBeban.setForeground(StudyMateTheme.PRIMARY);
                String detail = previewObj.getLabelDetailKhusus();
                lblPreviewDetail.setText(detail.length() > 21 ? detail.substring(0, 18) + "..." : detail);
            } else {
                lblPreviewDurasi.setText("Harus > 0 menit");
                lblPreviewBeban.setText("-");
                lblPreviewBeban.setForeground(StudyMateTheme.DANGER);
                lblPreviewDetail.setText("-");
            }
        } catch (NumberFormatException ex) {
            lblPreviewDurasi.setText("Masukkan angka menit");
            lblPreviewBeban.setText("-");
            lblPreviewBeban.setForeground(StudyMateTheme.TEXT_MUTED);
            lblPreviewDetail.setText("-");
        }
        revalidate();
        repaint();
    }

    // Mengatur tombol dan badge saat mode tambah aktif
    private void aturModeTambah() {
        idSesiSedangDiedit = 0;
        badgeMode.setText("MODE TAMBAH");
        badgeMode.setBadgeColors(StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        btnSimpan.setEnabled(!sedangMenyimpan);
        btnUpdate.setEnabled(false);
        btnReset.setText("Reset Form");
        revalidate();
        repaint();
    }

    // Mengatur tombol saat proses simpan/update sedang berlangsung agar tidak terjadi double submit
    private void setSedangMenyimpan(boolean loading) {
        this.sedangMenyimpan = loading;
        if (loading) {
            btnSimpan.setEnabled(false);
            btnUpdate.setEnabled(false);
            btnReset.setEnabled(false);
        } else {
            btnReset.setEnabled(true);
            if (idSesiSedangDiedit > 0) {
                btnSimpan.setEnabled(false);
                btnUpdate.setEnabled(true);
            } else {
                btnSimpan.setEnabled(true);
                btnUpdate.setEnabled(false);
            }
        }
        revalidate();
        repaint();
    }

    private void resetBorderInput() {
        StudyMateTheme.setFieldNormalBorder(txtMataKuliah);
        StudyMateTheme.setFieldNormalBorder(txtTopik);
        StudyMateTheme.setFieldNormalBorder(txtTanggal);
        StudyMateTheme.setFieldNormalBorder(txtDurasi);
        StudyMateTheme.setFieldNormalBorder(txtCatatanKhusus);
    }

    // Menampilkan umpan balik status aman pada EDT
    public void tampilkanStatus(StudyMateTheme.BannerType type, String pesan) {
        Runnable task = () -> {
            statusBanner.showMessage(type, pesan);
            revalidate();
            repaint();
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    // Mengisi form dengan data sesi yang dipilih dari halaman Riwayat untuk keperluan edit
    public void muatDataUntukEdit(SesiBelajar sesi) {
        if (sesi == null) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            resetBorderInput();
            idSesiSedangDiedit = sesi.getIdSesi();
            txtMataKuliah.setText(sesi.getMataKuliah());
            txtTopik.setText(sesi.getTopik());
            cmbJenisSesi.setSelectedItem(sesi.getJenisSesi());
            txtTanggal.setText(sesi.getTanggalJadwal().toString());
            txtDurasi.setText(String.valueOf(sesi.getDurasiMenit()));
            txtCatatanKhusus.setText(sesi.getCatatanKhusus());
            cmbStatus.setSelectedItem(sesi.getStatus());
            perbaruiHintCatatan();
            perbaruiPratinjauBeban();

            badgeMode.setText("EDIT SESI #" + idSesiSedangDiedit);
            badgeMode.setBadgeColors(StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
            btnSimpan.setEnabled(false);
            btnUpdate.setEnabled(true);
            btnReset.setText("Batal Edit");

            tampilkanStatus(
                    StudyMateTheme.BannerType.WARNING,
                    "Mode Edit Sesi #" + idSesiSedangDiedit + " (" + sesi.getMataKuliah()
                    + "). Klik 'Simpan Perubahan' atau 'Batal Edit'."
            );
            txtMataKuliah.requestFocusInWindow();
            revalidate();
            repaint();
        });
    }

    // Mengosongkan input dan mengembalikan form ke mode tambah
    public void resetForm() {
        Runnable task = () -> {
            resetBorderInput();
            txtMataKuliah.setText("");
            txtTopik.setText("");
            cmbJenisSesi.setSelectedIndex(0);
            txtTanggal.setText(LocalDate.now().toString());
            txtDurasi.setText("60");
            txtCatatanKhusus.setText("");
            cmbStatus.setSelectedIndex(0);
            perbaruiHintCatatan();
            perbaruiPratinjauBeban();
            aturModeTambah();
            revalidate();
            repaint();
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    // Factory helper untuk instansiasi subclass SesiBelajar sesuai jenis sesi (polymorphism)
    private SesiBelajar buatObjekSesi(int id, String mataKuliah, String topik, String jenisSesi,
                                      LocalDate tanggal, int durasi, String catatan, String status) {
        if ("PRAKTIKUM".equals(jenisSesi)) {
            return new SesiPraktikum(id, mataKuliah, topik, tanggal, durasi, catatan, status);
        } else if ("REVIEW_UJIAN".equals(jenisSesi)) {
            return new SesiReviewUjian(id, mataKuliah, topik, tanggal, durasi, catatan, status);
        } else {
            return new SesiTeori(id, mataKuliah, topik, tanggal, durasi, catatan, status);
        }
    }

    // Memvalidasi input form, membuat objek subclass SesiBelajar, lalu menjalankan SimpanSesiRunnable di Thread
    private void prosesSimpan(SimpanSesiRunnable.ModeAksi mode) {
        if (sedangMenyimpan) {
            return;
        }
        resetBorderInput();

        // Jika mode UPDATE tetapi belum ada sesi yang dipilih, hentikan proses
        if (mode == SimpanSesiRunnable.ModeAksi.UPDATE && idSesiSedangDiedit <= 0) {
            tampilkanStatus(
                    StudyMateTheme.BannerType.WARNING,
                    "Belum ada sesi yang dipilih untuk diedit. Buka halaman Riwayat lalu klik 'Edit Terpilih'."
            );
            return;
        }

        String mataKuliah = txtMataKuliah.getText().trim();
        String topik = txtTopik.getText().trim();
        String jenisSesi = (String) cmbJenisSesi.getSelectedItem();
        String tanggalRaw = txtTanggal.getText().trim();
        String durasiRaw = txtDurasi.getText().trim();
        String catatan = txtCatatanKhusus.getText().trim();
        String status = (String) cmbStatus.getSelectedItem();

        if (mataKuliah.isEmpty()) {
            StudyMateTheme.setFieldErrorBorder(txtMataKuliah);
            txtMataKuliah.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Validasi gagal: Mata Kuliah tidak boleh kosong.");
            return;
        }
        if (mataKuliah.length() > 100) {
            StudyMateTheme.setFieldErrorBorder(txtMataKuliah);
            txtMataKuliah.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Validasi gagal: Mata Kuliah maksimal 100 karakter.");
            return;
        }

        if (topik.isEmpty()) {
            StudyMateTheme.setFieldErrorBorder(txtTopik);
            txtTopik.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Validasi gagal: Topik Belajar tidak boleh kosong.");
            return;
        }
        if (topik.length() > 150) {
            StudyMateTheme.setFieldErrorBorder(txtTopik);
            txtTopik.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Validasi gagal: Topik Belajar maksimal 150 karakter.");
            return;
        }

        LocalDate tanggal;
        try {
            tanggal = LocalDate.parse(tanggalRaw);
        } catch (DateTimeParseException ex) {
            StudyMateTheme.setFieldErrorBorder(txtTanggal);
            txtTanggal.requestFocusInWindow();
            tampilkanStatus(
                    StudyMateTheme.BannerType.ERROR,
                    "Format tanggal tidak valid. Gunakan format YYYY-MM-DD (contoh: " + LocalDate.now() + ")."
            );
            return;
        }

        int durasi;
        try {
            durasi = Integer.parseInt(durasiRaw);
        } catch (NumberFormatException ex) {
            StudyMateTheme.setFieldErrorBorder(txtDurasi);
            txtDurasi.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Durasi harus berupa angka bulat dalam satuan menit (contoh: 60).");
            return;
        }
        if (durasi <= 0) {
            StudyMateTheme.setFieldErrorBorder(txtDurasi);
            txtDurasi.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Durasi belajar harus lebih dari 0 menit.");
            return;
        }

        if (catatan.length() > 150) {
            StudyMateTheme.setFieldErrorBorder(txtCatatanKhusus);
            txtCatatanKhusus.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Validasi gagal: Catatan Khusus maksimal 150 karakter.");
            return;
        }

        try {
            SesiBelajar sesi = buatObjekSesi(idSesiSedangDiedit, mataKuliah, topik, jenisSesi, tanggal, durasi, catatan, status);

            setSedangMenyimpan(true);
            tampilkanStatus(
                    StudyMateTheme.BannerType.INFO,
                    mode == SimpanSesiRunnable.ModeAksi.TAMBAH
                            ? "Menyimpan sesi belajar baru ke database..."
                            : "Menyimpan perubahan sesi #" + idSesiSedangDiedit + " ke database..."
            );

            // Menjalankan operasi database di thread terpisah agar GUI tetap responsif
            SimpanSesiRunnable task = new SimpanSesiRunnable(
                    jadwalDAO,
                    mode,
                    sesi,
                    pesanSukses -> SwingUtilities.invokeLater(() -> {
                        setSedangMenyimpan(false);
                        resetForm();
                        tampilkanStatus(StudyMateTheme.BannerType.SUCCESS, pesanSukses + " Data sudah tersinkronisasi.");
                        if (listener != null) {
                            listener.onSimpanSukses(pesanSukses);
                        }
                    }),
                    pesanError -> SwingUtilities.invokeLater(() -> {
                        setSedangMenyimpan(false);
                        tampilkanStatus(StudyMateTheme.BannerType.ERROR, pesanError);
                    })
            );
            new Thread(task).start();

        } catch (IllegalArgumentException ex) {
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Validasi gagal: " + ex.getMessage());
        }
    }
}
