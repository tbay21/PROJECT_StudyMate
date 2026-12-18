import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import javax.swing.*;
import javax.swing.event.*;


// Panel halaman Form Sesi Belajar modern & interaktif untuk menambah sesi baru atau mengedit sesi yang sudah ada
public class PanelFormSesi extends JPanel {

    // Listener untuk memberi tahu MainFrame bahwa operasi simpan/update berhasil
    public interface ListenerFormSesi {
        void onSimpanSukses(String pesan);
    }

    private static final int[] PRESET_DURASI_MENIT = {25, 45, 60, 90};

    private final JadwalDAO jadwalDAO; // DAO untuk akses database
    private final ListenerFormSesi listener; // Callback ke MainFrame

    private StudyMateTheme.ModernTextField txtMataKuliah; // Input nama mata kuliah
    private StudyMateTheme.ModernTextField txtTopik; // Input topik belajar
    private JComboBox<String> cmbJenisSesi; // Pilihan TEORI, PRAKTIKUM, REVIEW_UJIAN, TUGAS, QUIZ
    private StudyMateTheme.ModernTextField txtTanggal; // Input tanggal jadwal (YYYY-MM-DD)
    private StudyMateTheme.ModernTextField txtWaktuTenggat; // Input jam:menit tenggat (HH:mm)
    private StudyMateTheme.ModernTextField txtDurasi; // Input durasi dalam menit
    private StudyMateTheme.ModernTextField txtCatatanKhusus; // Input detail khusus sesi
    private JComboBox<String> cmbStatus; // Pilihan status BELUM atau SELESAI

    // Label umpan balik validasi inline & penghitung karakter per field
    private JLabel lblInfoMataKuliah;
    private JLabel lblCountMataKuliah;
    private JLabel lblInfoTopik;
    private JLabel lblCountTopik;
    private JLabel lblInfoTanggal;
    private JLabel lblInfoWaktu;
    private JLabel lblInfoDurasi;
    private JLabel lblHintCatatan;
    private JLabel lblCountCatatan;

    // Penanda apakah field sudah disentuh user agar error inline tidak muncul sebelum mulai mengetik
    private boolean sentuhMataKuliah = false;
    private boolean sentuhTopik = false;
    private boolean sentuhTanggal = false;
    private boolean sentuhWaktu = false;
    private boolean sentuhDurasi = false;
    private boolean sentuhCatatan = false;
    private boolean sedangResetProgramatik = false;

    // Tombol preset cepat dengan indikator aktif (chip)
    private StudyMateTheme.ModernButton btnHariIni;
    private StudyMateTheme.ModernButton btnBesok;
    private StudyMateTheme.ModernButton btnPlus7Hari;
    private StudyMateTheme.ModernButton btnJam2359;
    private StudyMateTheme.ModernButton btnJam1700;
    private StudyMateTheme.ModernButton btnJamPlus1;
    private final Map<Integer, StudyMateTheme.ModernButton> chipDurasiMap = new LinkedHashMap<>();

    private StudyMateTheme.PillBadge badgeMode; // Penanda mode tambah vs mode edit
    private StudyMateTheme.StatusBanner statusBanner; // Umpan balik status & validasi

    private StudyMateTheme.ModernButton btnSimpan; // Tombol tambah sesi baru
    private StudyMateTheme.ModernButton btnUpdate; // Tombol simpan perubahan data yang sedang diedit
    private StudyMateTheme.ModernButton btnReset; // Tombol mengosongkan/mereset form

    // Komponen kartu pratinjau ringkasan sesi sebelum disimpan
    private StudyMateTheme.PillBadge badgePreviewJenis;
    private StudyMateTheme.PillBadge badgePreviewStatus;
    private StudyMateTheme.PillBadge badgePreviewSiap;
    private JLabel lblPreviewMatkul;
    private JLabel lblPreviewTopik;
    private JLabel lblPreviewTenggat;
    private JLabel lblPreviewStatusWaktu;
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
        perbaruiHighlightPreset();
        perbaruiPratinjauRingkasan();
        aturModeTambah();
    }

    // Membangun tata letak modern 2 kolom (kartu form utama terstruktur + kartu pratinjau ringkasan & panduan)
    private void initKomponen() {
        setLayout(new BorderLayout());
        setBackground(StudyMateTheme.BG_CANVAS);

        StudyMateTheme.ScrollablePanel wrapper = new StudyMateTheme.ScrollablePanel();
        wrapper.setLayout(new GridBagLayout());
        wrapper.setBackground(StudyMateTheme.BG_CANVAS);
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));

        GridBagConstraints rootGbc = new GridBagConstraints();
        rootGbc.gridy = 0;
        rootGbc.fill = GridBagConstraints.BOTH;
        rootGbc.anchor = GridBagConstraints.NORTHWEST;
        rootGbc.weighty = 1.0;

        // Kolom kiri (utama): Kartu Form Input
        rootGbc.gridx = 0;
        rootGbc.weightx = 0.64;
        rootGbc.insets = new Insets(0, 0, 0, 18);
        wrapper.add(buatKartuForm(), rootGbc);

        // Kolom kanan: Kartu Pratinjau Ringkasan Sesi & Panduan Jenis Sesi
        rootGbc.gridx = 1;
        rootGbc.weightx = 0.36;
        rootGbc.insets = new Insets(0, 0, 0, 0);
        wrapper.add(buatPanelSamping(), rootGbc);

        JScrollPane scrollPane = new JScrollPane(wrapper);
        StudyMateTheme.stylePageScrollPane(scrollPane);
        add(scrollPane, BorderLayout.CENTER);
    }

    // Membangun kartu form utama dengan pemisahan bagian rapi, preset interaktif, validasi inline, dan tombol aksi
    private JPanel buatKartuForm() {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 16));
        card.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // Header kartu + mode badge + banner umpan balik status
        JPanel headerArea = new JPanel();
        headerArea.setOpaque(false);
        headerArea.setLayout(new BoxLayout(headerArea, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(LEFT_ALIGNMENT);

        JPanel titleText = new JPanel();
        titleText.setOpaque(false);
        titleText.setLayout(new BoxLayout(titleText, BoxLayout.Y_AXIS));
        JLabel lblJudul = new JLabel("Tambah & Kelola Sesi Belajar");
        lblJudul.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudul.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSub = new JLabel("Susun rencana belajar, tugas, atau persiapan quiz dengan tenggat dan durasi terukur.");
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
                "Lengkapi formulir lalu klik 'Tambah Sesi'. Pratinjau di kanan diperbarui otomatis."
        );

        headerArea.add(titleRow);
        headerArea.add(Box.createVerticalStrut(12));
        headerArea.add(statusBanner);

        card.add(headerArea, BorderLayout.NORTH);

        // Inisialisasi field inti modern
        txtMataKuliah = new StudyMateTheme.ModernTextField(20, "cth: Pemrograman Berorientasi Objek");
        txtTopik = new StudyMateTheme.ModernTextField(20, "cth: Polymorphism & Java Swing Timer");
        cmbJenisSesi = new JComboBox<>(JenisSesi.semuaKode());
        txtTanggal = new StudyMateTheme.ModernTextField(14, "YYYY-MM-DD");
        txtTanggal.setText(LocalDate.now().toString());
        txtWaktuTenggat = new StudyMateTheme.ModernTextField(10, "HH:mm (cth: 23:59)");
        txtWaktuTenggat.setText(SesiBelajar.WAKTU_TENGGAT_DEFAULT.format(WaktuTenggatUtil.FORMAT_JAM_MENIT));
        txtDurasi = new StudyMateTheme.ModernTextField(10, "cth: 60");
        txtDurasi.setText("60");
        txtCatatanKhusus = new StudyMateTheme.ModernTextField(24, "Tambahkan referensi, alat lab, atau target deliverable...");
        cmbStatus = new JComboBox<>(new String[]{"BELUM", "SELESAI"});

        StudyMateTheme.styleComboBox(cmbJenisSesi);
        StudyMateTheme.applyJenisSesiComboRenderer(cmbJenisSesi);
        StudyMateTheme.styleComboBox(cmbStatus);
        StudyMateTheme.applyStatusComboRenderer(cmbStatus);

        txtMataKuliah.setToolTipText("Nama mata kuliah (wajib, maksimal 100 karakter)");
        txtTopik.setToolTipText("Topik atau materi yang dipelajari (wajib, maksimal 150 karakter)");
        txtTanggal.setToolTipText("Format wajib YYYY-MM-DD, contoh: " + LocalDate.now());
        txtWaktuTenggat.setToolTipText("Jam & menit tenggat format HH:mm (24 jam), contoh: 23:59 atau 17:30");
        txtDurasi.setToolTipText("Angka bulat positif dalam satuan menit (misal 25, 45, 60, 90)");

        // Label validasi inline & counter
        lblInfoMataKuliah = buatLabelHelper("Wajib diisi • maksimal 100 karakter");
        lblCountMataKuliah = buatLabelCounter("0/100");
        lblInfoTopik = buatLabelHelper("Wajib diisi • maksimal 150 karakter");
        lblCountTopik = buatLabelCounter("0/150");
        lblInfoTanggal = buatLabelHelper("Format standar: YYYY-MM-DD");
        lblInfoWaktu = buatLabelHelper("Format 24 jam HH:mm (tenggat realtime)");
        lblInfoDurasi = buatLabelHelper("Angka bulat positif (> 0 menit)");
        lblHintCatatan = buatLabelHelper("");
        lblCountCatatan = buatLabelCounter("0/150");

        // Wadah utama bagian-bagian form
        JPanel formSections = new JPanel();
        formSections.setOpaque(false);
        formSections.setLayout(new BoxLayout(formSections, BoxLayout.Y_AXIS));

        // === BAGIAN 1: INFORMASI AKADEMIK ===
        JPanel sec1 = buatPanelBagian(
                "1", "Informasi Akademik", "Tentukan mata kuliah dan fokus topik yang akan dipelajari."
        );
        JPanel grid1 = new JPanel(new GridBagLayout());
        grid1.setOpaque(false);
        GridBagConstraints g1 = buatGbcDasar();
        tambahField(grid1, g1, 0, 0, 1, "Mata Kuliah *", lblCountMataKuliah, txtMataKuliah, lblInfoMataKuliah);
        tambahField(grid1, g1, 1, 0, 1, "Topik Belajar *", lblCountTopik, txtTopik, lblInfoTopik);
        sec1.add(grid1, BorderLayout.CENTER);

        // === BAGIAN 2: KLASIFIKASI & STATUS ===
        JPanel sec2 = buatPanelBagian(
                "2", "Klasifikasi & Status Sesi", "Pilih jenis sesi (termasuk Tugas & Quiz) dan status pengerjaan."
        );
        JPanel grid2 = new JPanel(new GridBagLayout());
        grid2.setOpaque(false);
        GridBagConstraints g2 = buatGbcDasar();
        tambahField(grid2, g2, 0, 0, 1, "Jenis Sesi *", null, cmbJenisSesi,
                buatLabelHelper("Bobot beban & kategori rekap"));
        tambahField(grid2, g2, 1, 0, 1, "Status *", null, cmbStatus,
                buatLabelHelper("Status BELUM dipantau timer realtime"));
        sec2.add(grid2, BorderLayout.CENTER);

        // === BAGIAN 3: JADWAL, TENGGAT & DURASI ===
        JPanel sec3 = buatPanelBagian(
                "3", "Jadwal, Tenggat Waktu & Durasi", "Gunakan tombol cepat atau isi manual tanggal, jam tenggat, dan durasi."
        );
        JPanel grid3 = new JPanel(new GridBagLayout());
        grid3.setOpaque(false);
        GridBagConstraints g3 = buatGbcDasar();

        // Blok Tanggal + Preset Cepat Hari Ini / Besok / +7 Hari
        JPanel tanggalBox = new JPanel(new BorderLayout(0, 6));
        tanggalBox.setOpaque(false);
        tanggalBox.add(txtTanggal, BorderLayout.CENTER);
        JPanel quickTanggal = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        quickTanggal.setOpaque(false);
        btnHariIni = new StudyMateTheme.ModernButton("Hari Ini", StudyMateTheme.ButtonVariant.CHIP);
        btnBesok = new StudyMateTheme.ModernButton("Besok", StudyMateTheme.ButtonVariant.CHIP);
        btnPlus7Hari = new StudyMateTheme.ModernButton("+7 Hari", StudyMateTheme.ButtonVariant.CHIP);
        btnHariIni.addActionListener(e -> terapkanTanggalCepat(LocalDate.now()));
        btnBesok.addActionListener(e -> terapkanTanggalCepat(LocalDate.now().plusDays(1)));
        btnPlus7Hari.addActionListener(e -> terapkanTanggalCepat(LocalDate.now().plusDays(7)));
        quickTanggal.add(btnHariIni);
        quickTanggal.add(btnBesok);
        quickTanggal.add(btnPlus7Hari);
        tanggalBox.add(quickTanggal, BorderLayout.SOUTH);

        // Blok Waktu Tenggat + Preset Cepat
        JPanel waktuBox = new JPanel(new BorderLayout(0, 6));
        waktuBox.setOpaque(false);
        waktuBox.add(txtWaktuTenggat, BorderLayout.CENTER);
        JPanel quickWaktu = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        quickWaktu.setOpaque(false);
        btnJam2359 = new StudyMateTheme.ModernButton("23:59", StudyMateTheme.ButtonVariant.CHIP);
        btnJam1700 = new StudyMateTheme.ModernButton("17:00", StudyMateTheme.ButtonVariant.CHIP);
        btnJamPlus1 = new StudyMateTheme.ModernButton("+1 Jam", StudyMateTheme.ButtonVariant.CHIP);
        btnJam2359.addActionListener(e -> terapkanWaktuCepat(LocalTime.of(23, 59), false));
        btnJam1700.addActionListener(e -> terapkanWaktuCepat(LocalTime.of(17, 0), false));
        btnJamPlus1.addActionListener(e -> terapkanTenggatRelatifJam(1));
        quickWaktu.add(btnJam2359);
        quickWaktu.add(btnJam1700);
        quickWaktu.add(btnJamPlus1);
        waktuBox.add(quickWaktu, BorderLayout.SOUTH);

        // Blok Durasi + Preset Cepat 25, 45, 60, 90 menit
        JPanel durasiBox = new JPanel(new BorderLayout(0, 7));
        durasiBox.setOpaque(false);
        durasiBox.add(txtDurasi, BorderLayout.CENTER);
        JPanel quickDurasi = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        quickDurasi.setOpaque(false);
        for (int menit : PRESET_DURASI_MENIT) {
            StudyMateTheme.ModernButton chip = new StudyMateTheme.ModernButton(
                    menit + " mnt", StudyMateTheme.ButtonVariant.CHIP
            );
            chip.addActionListener(e -> {
                sentuhDurasi = true;
                txtDurasi.setText(String.valueOf(menit));
                validasiFieldDurasi(true);
                perbaruiHighlightPreset();
                perbaruiPratinjauRingkasan();
            });
            chipDurasiMap.put(menit, chip);
            quickDurasi.add(chip);
        }
        durasiBox.add(quickDurasi, BorderLayout.SOUTH);

        tambahField(grid3, g3, 0, 0, 1, "Tanggal (YYYY-MM-DD) *", null, tanggalBox, lblInfoTanggal);
        tambahField(grid3, g3, 1, 0, 1, "Waktu Tenggat (HH:mm) *", null, waktuBox, lblInfoWaktu);
        tambahField(grid3, g3, 0, 1, 2, "Durasi Belajar (Menit) *", null, durasiBox, lblInfoDurasi);
        sec3.add(grid3, BorderLayout.CENTER);

        // === BAGIAN 4: CATATAN KHUSUS ===
        JPanel sec4 = buatPanelBagian(
                "4", "Catatan Khusus", "Opsional — tuliskan referensi materi, alat praktikum, atau target tugas/quiz."
        );
        JPanel grid4 = new JPanel(new GridBagLayout());
        grid4.setOpaque(false);
        GridBagConstraints g4 = buatGbcDasar();
        tambahField(grid4, g4, 0, 0, 2, "Catatan Khusus (Opsional)", lblCountCatatan, txtCatatanKhusus, lblHintCatatan);
        sec4.add(grid4, BorderLayout.CENTER);

        formSections.add(sec1);
        formSections.add(Box.createVerticalStrut(10));
        formSections.add(sec2);
        formSections.add(Box.createVerticalStrut(10));
        formSections.add(sec3);
        formSections.add(Box.createVerticalStrut(10));
        formSections.add(sec4);

        card.add(formSections, BorderLayout.CENTER);

        // Bagian bawah: garis pemisah + keterangan wajib + tombol aksi
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudyMateTheme.BORDER_SOFT),
                BorderFactory.createEmptyBorder(14, 0, 0, 0)
        ));

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        panelTombol.setOpaque(false);

        btnReset = new StudyMateTheme.ModernButton("Reset Form", StudyMateTheme.ButtonVariant.SECONDARY);
        btnUpdate = new StudyMateTheme.ModernButton("Simpan Perubahan", StudyMateTheme.ButtonVariant.SUCCESS);
        btnSimpan = new StudyMateTheme.ModernButton("Tambah Sesi", StudyMateTheme.ButtonVariant.PRIMARY);

        panelTombol.add(btnReset);
        panelTombol.add(btnUpdate);
        panelTombol.add(btnSimpan);

        JLabel lblWajib = new JLabel("* Field wajib diisi sebelum menyimpan");
        lblWajib.setFont(StudyMateTheme.FONT_CAPTION);
        lblWajib.setForeground(StudyMateTheme.TEXT_MUTED);

        footer.add(lblWajib, BorderLayout.WEST);
        footer.add(panelTombol, BorderLayout.EAST);

        card.add(footer, BorderLayout.SOUTH);

        // Daftarkan listener validasi inline & pratinjau langsung
        pasangListenerInteraktif();

        // Event tombol aksi
        btnSimpan.addActionListener(e -> prosesSimpan(SimpanSesiRunnable.ModeAksi.TAMBAH));
        btnUpdate.addActionListener(e -> prosesSimpan(SimpanSesiRunnable.ModeAksi.UPDATE));
        btnReset.addActionListener(e -> {
            resetForm();
            tampilkanStatus(StudyMateTheme.BannerType.INFO, "Form berhasil dikosongkan dan kembali ke mode tambah sesi.");
        });

        return card;
    }

    private void pasangListenerInteraktif() {
        cmbJenisSesi.addActionListener(e -> {
            perbaruiHintCatatan();
            perbaruiPratinjauRingkasan();
        });
        cmbStatus.addActionListener(e -> perbaruiPratinjauRingkasan());

        pasangDocumentListener(txtMataKuliah, () -> {
            if (!sedangResetProgramatik) {
                sentuhMataKuliah = true;
            }
            validasiFieldMataKuliah(sentuhMataKuliah);
            perbaruiPratinjauRingkasan();
        });
        pasangDocumentListener(txtTopik, () -> {
            if (!sedangResetProgramatik) {
                sentuhTopik = true;
            }
            validasiFieldTopik(sentuhTopik);
            perbaruiPratinjauRingkasan();
        });
        pasangDocumentListener(txtTanggal, () -> {
            if (!sedangResetProgramatik) {
                sentuhTanggal = true;
            }
            validasiFieldTanggal(sentuhTanggal);
            perbaruiHighlightPreset();
            perbaruiPratinjauRingkasan();
        });
        pasangDocumentListener(txtWaktuTenggat, () -> {
            if (!sedangResetProgramatik) {
                sentuhWaktu = true;
            }
            validasiFieldWaktu(sentuhWaktu);
            perbaruiHighlightPreset();
            perbaruiPratinjauRingkasan();
        });
        pasangDocumentListener(txtDurasi, () -> {
            if (!sedangResetProgramatik) {
                sentuhDurasi = true;
            }
            validasiFieldDurasi(sentuhDurasi);
            perbaruiHighlightPreset();
            perbaruiPratinjauRingkasan();
        });
        pasangDocumentListener(txtCatatanKhusus, () -> {
            if (!sedangResetProgramatik) {
                sentuhCatatan = true;
            }
            validasiFieldCatatan(sentuhCatatan);
            perbaruiPratinjauRingkasan();
        });

        // Validasi ulang ketika user berpindah fokus dari field wajib
        txtMataKuliah.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                sentuhMataKuliah = true;
                validasiFieldMataKuliah(true);
            }
        });
        txtTopik.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                sentuhTopik = true;
                validasiFieldTopik(true);
            }
        });
        txtTanggal.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                sentuhTanggal = true;
                validasiFieldTanggal(true);
            }
        });
        txtWaktuTenggat.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                sentuhWaktu = true;
                validasiFieldWaktu(true);
            }
        });
        txtDurasi.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                sentuhDurasi = true;
                validasiFieldDurasi(true);
            }
        });
    }

    private void pasangDocumentListener(JTextField field, Runnable aksi) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                aksi.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                aksi.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                aksi.run();
            }
        });
    }

    private void terapkanTanggalCepat(LocalDate target) {
        sentuhTanggal = true;
        txtTanggal.setText(target.toString());
        validasiFieldTanggal(true);
        perbaruiHighlightPreset();
        perbaruiPratinjauRingkasan();
    }

    private void terapkanWaktuCepat(LocalTime target, boolean ubahTanggalHariIni) {
        sentuhWaktu = true;
        if (ubahTanggalHariIni) {
            sentuhTanggal = true;
            txtTanggal.setText(LocalDate.now().toString());
        }
        txtWaktuTenggat.setText(target.format(WaktuTenggatUtil.FORMAT_JAM_MENIT));
        validasiFieldWaktu(true);
        perbaruiHighlightPreset();
        perbaruiPratinjauRingkasan();
    }

    private void terapkanTenggatRelatifJam(int tambahJam) {
        LocalDateTime target = LocalDateTime.now().plusHours(tambahJam).withSecond(0).withNano(0);
        sentuhTanggal = true;
        sentuhWaktu = true;
        txtTanggal.setText(target.toLocalDate().toString());
        txtWaktuTenggat.setText(target.toLocalTime().format(WaktuTenggatUtil.FORMAT_JAM_MENIT));
        validasiFieldTanggal(true);
        validasiFieldWaktu(true);
        perbaruiHighlightPreset();
        perbaruiPratinjauRingkasan();
    }

    private void perbaruiHighlightPreset() {
        String tgl = txtTanggal.getText().trim();
        LocalDate today = LocalDate.now();
        btnHariIni.setSelectedChip(today.toString().equals(tgl));
        btnBesok.setSelectedChip(today.plusDays(1).toString().equals(tgl));
        btnPlus7Hari.setSelectedChip(today.plusDays(7).toString().equals(tgl));

        String jam = txtWaktuTenggat.getText().trim();
        btnJam2359.setSelectedChip("23:59".equals(jam));
        btnJam1700.setSelectedChip("17:00".equals(jam));
        btnJamPlus1.setSelectedChip(false);

        int durasiVal = -1;
        try {
            durasiVal = Integer.parseInt(txtDurasi.getText().trim());
        } catch (NumberFormatException ignored) {
        }
        for (Map.Entry<Integer, StudyMateTheme.ModernButton> entry : chipDurasiMap.entrySet()) {
            entry.getValue().setSelectedChip(entry.getKey() == durasiVal);
        }
    }

    private JPanel buatPanelBagian(String nomor, String judul, String subjudul) {
        StudyMateTheme.RoundedPanel box = new StudyMateTheme.RoundedPanel(12, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
        box.setLayout(new BorderLayout(0, 10));
        box.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        box.setAlignmentX(LEFT_ALIGNMENT);
        box.add(StudyMateTheme.buatHeaderBagianForm(nomor, judul, subjudul), BorderLayout.NORTH);
        return box;
    }

    private GridBagConstraints buatGbcDasar() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        return gbc;
    }

    private JLabel buatLabelHelper(String teks) {
        JLabel lbl = new JLabel(teks);
        lbl.setFont(StudyMateTheme.FONT_CAPTION);
        lbl.setForeground(StudyMateTheme.TEXT_MUTED);
        return lbl;
    }

    private JLabel buatLabelCounter(String teks) {
        JLabel lbl = new JLabel(teks);
        lbl.setFont(StudyMateTheme.FONT_CAPTION);
        lbl.setForeground(StudyMateTheme.TEXT_MUTED);
        return lbl;
    }

    // Membangun panel kanan berisi pratinjau ringkasan sesi sebelum disimpan & panduan jenis sesi
    private JPanel buatPanelSamping() {
        JPanel sidePanel = new JPanel();
        sidePanel.setOpaque(false);
        sidePanel.setLayout(new BoxLayout(sidePanel, BoxLayout.Y_AXIS));

        // Kartu 1: Pratinjau Ringkasan Sesi (Real-time)
        StudyMateTheme.RoundedPanel previewCard = new StudyMateTheme.RoundedPanel();
        previewCard.setLayout(new BorderLayout(0, 12));
        previewCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        previewCard.setAlignmentX(LEFT_ALIGNMENT);

        JPanel previewHead = new JPanel(new BorderLayout(8, 0));
        previewHead.setOpaque(false);
        JPanel headText = new JPanel();
        headText.setOpaque(false);
        headText.setLayout(new BoxLayout(headText, BoxLayout.Y_AXIS));
        JLabel lblJudulPreview = new JLabel("Pratinjau Ringkasan Sesi");
        lblJudulPreview.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulPreview.setForeground(StudyMateTheme.TEXT_PRIMARY);
        JLabel lblSubPreview = new JLabel("Tinjau detail sebelum disimpan.");
        lblSubPreview.setFont(StudyMateTheme.FONT_CAPTION);
        lblSubPreview.setForeground(StudyMateTheme.TEXT_MUTED);
        headText.add(lblJudulPreview);
        headText.add(Box.createVerticalStrut(2));
        headText.add(lblSubPreview);

        badgePreviewSiap = new StudyMateTheme.PillBadge("LENGKAPI FORM", StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
        JPanel siapWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        siapWrap.setOpaque(false);
        siapWrap.add(badgePreviewSiap);

        previewHead.add(headText, BorderLayout.CENTER);
        previewHead.add(siapWrap, BorderLayout.EAST);

        // Kotak ringkasan headline mata kuliah & topik
        StudyMateTheme.RoundedPanel heroPreview = new StudyMateTheme.RoundedPanel(
                10, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT
        );
        heroPreview.setLayout(new BoxLayout(heroPreview, BoxLayout.Y_AXIS));
        heroPreview.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        heroPreview.setAlignmentX(LEFT_ALIGNMENT);

        JPanel badgeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        badgeRow.setOpaque(false);
        badgeRow.setAlignmentX(LEFT_ALIGNMENT);
        badgePreviewJenis = new StudyMateTheme.PillBadge("TEORI", StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT);
        badgePreviewStatus = new StudyMateTheme.PillBadge("BELUM", StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
        badgeRow.add(badgePreviewJenis);
        badgeRow.add(badgePreviewStatus);

        lblPreviewMatkul = new JLabel("Mata kuliah belum diisi");
        lblPreviewMatkul.setFont(StudyMateTheme.FONT_CAPTION);
        lblPreviewMatkul.setForeground(StudyMateTheme.TEXT_MUTED);
        lblPreviewMatkul.setAlignmentX(LEFT_ALIGNMENT);

        lblPreviewTopik = new JLabel("Topik belajar belum diisi");
        lblPreviewTopik.setFont(StudyMateTheme.FONT_SUBSECTION);
        lblPreviewTopik.setForeground(StudyMateTheme.TEXT_SECONDARY);
        lblPreviewTopik.setAlignmentX(LEFT_ALIGNMENT);

        heroPreview.add(badgeRow);
        heroPreview.add(Box.createVerticalStrut(8));
        heroPreview.add(lblPreviewMatkul);
        heroPreview.add(Box.createVerticalStrut(2));
        heroPreview.add(lblPreviewTopik);

        JPanel previewBody = new JPanel();
        previewBody.setOpaque(false);
        previewBody.setLayout(new BoxLayout(previewBody, BoxLayout.Y_AXIS));
        previewBody.add(heroPreview);
        previewBody.add(Box.createVerticalStrut(10));

        lblPreviewTenggat = buatBarisPreview(previewBody, "Tenggat Waktu", LocalDate.now() + " • 23:59");
        lblPreviewStatusWaktu = buatBarisPreview(previewBody, "Estimasi Waktu", "-");
        lblPreviewDurasi = buatBarisPreview(previewBody, "Durasi Belajar", "60 mnt (1 jam)");
        lblPreviewBobot = buatBarisPreview(previewBody, "Bobot Polimorfik", "1.00x / jam");
        lblPreviewBeban = buatBarisPreview(previewBody, "Estimasi Beban", "1.00 poin");
        lblPreviewBeban.setForeground(StudyMateTheme.PRIMARY);
        lblPreviewBeban.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblPreviewDetail = buatBarisPreview(previewBody, "Label Detail", "Materi Teori");

        previewCard.add(previewHead, BorderLayout.NORTH);
        previewCard.add(previewBody, BorderLayout.CENTER);

        // Kartu 2: Panduan 5 Jenis Sesi
        StudyMateTheme.RoundedPanel guideCard = new StudyMateTheme.RoundedPanel();
        guideCard.setLayout(new BorderLayout(0, 10));
        guideCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        guideCard.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblJudulGuide = new JLabel("Panduan Jenis Sesi & Bobot");
        lblJudulGuide.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulGuide.setForeground(StudyMateTheme.TEXT_PRIMARY);

        JPanel daftarGuide = new JPanel();
        daftarGuide.setOpaque(false);
        daftarGuide.setLayout(new BoxLayout(daftarGuide, BoxLayout.Y_AXIS));

        for (JenisSesi js : JenisSesi.values()) {
            daftarGuide.add(buatBarisPanduanJenis(js));
            daftarGuide.add(Box.createVerticalStrut(8));
        }

        JLabel lblTips = new JLabel(
                "<html><body style='width:240px; color:#64748B;'>"
                + "<b>Tips:</b> Sesi berstatus <b>BELUM</b> akan menjalankan timer hitung mundur & overtime <code>+</code> otomatis di halaman <b>Pantau Progres</b>."
                + "</body></html>"
        );
        lblTips.setFont(StudyMateTheme.FONT_CAPTION);
        lblTips.setAlignmentX(LEFT_ALIGNMENT);
        daftarGuide.add(Box.createVerticalStrut(4));
        daftarGuide.add(lblTips);

        guideCard.add(lblJudulGuide, BorderLayout.NORTH);
        guideCard.add(daftarGuide, BorderLayout.CENTER);

        sidePanel.add(previewCard);
        sidePanel.add(Box.createVerticalStrut(16));
        sidePanel.add(guideCard);
        sidePanel.add(Box.createVerticalGlue());
        return sidePanel;
    }

    private JPanel buatBarisPanduanJenis(JenisSesi js) {
        JPanel row = new JPanel(new BorderLayout(8, 2));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblNama = new JLabel(
                js.getLabelTampil() + " (" + String.format("%.2fx", js.getBobot()) + ")",
                new StudyMateTheme.DotIcon(StudyMateTheme.colorForJenisSesi(js.getKode()), 9),
                SwingConstants.LEFT
        );
        lblNama.setFont(StudyMateTheme.FONT_LABEL);
        lblNama.setForeground(StudyMateTheme.TEXT_PRIMARY);
        lblNama.setIconTextGap(8);

        JLabel lblDesc = new JLabel("<html><body style='width:235px; color:#64748B;'>"
                + StudyMateTheme.escapeHtml(js.getDeskripsiSingkat()) + "</body></html>");
        lblDesc.setFont(StudyMateTheme.FONT_CAPTION);
        lblDesc.setBorder(BorderFactory.createEmptyBorder(0, 17, 0, 0));

        row.add(lblNama, BorderLayout.NORTH);
        row.add(lblDesc, BorderLayout.CENTER);
        return row;
    }

    private JLabel buatBarisPreview(JPanel container, String label, String initialValue) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(241, 245, 249)),
                BorderFactory.createEmptyBorder(6, 0, 6, 0)
        ));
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

    // Method pembantu untuk menaruh pasangan label + counter, komponen input, dan label helper/validasi inline
    private void tambahField(JPanel panel, GridBagConstraints gbc, int col, int row, int colSpan,
                             String labelText, JLabel counterLabel, Component comp, JLabel helperLabel) {
        JPanel fieldBlock = new JPanel(new BorderLayout(0, 5));
        fieldBlock.setOpaque(false);

        JPanel labelRow = new JPanel(new BorderLayout(8, 0));
        labelRow.setOpaque(false);
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(StudyMateTheme.FONT_LABEL);
        lbl.setForeground(StudyMateTheme.TEXT_PRIMARY);
        labelRow.add(lbl, BorderLayout.WEST);
        if (counterLabel != null) {
            labelRow.add(counterLabel, BorderLayout.EAST);
        }

        fieldBlock.add(labelRow, BorderLayout.NORTH);
        fieldBlock.add(comp, BorderLayout.CENTER);

        if (helperLabel != null) {
            fieldBlock.add(helperLabel, BorderLayout.SOUTH);
        }

        gbc.gridx = col;
        gbc.gridy = row;
        gbc.gridwidth = colSpan;
        gbc.weightx = (colSpan == 2) ? 1.0 : 0.5;
        gbc.weighty = 0.0;
        gbc.insets = new Insets(0, col == 0 ? 0 : 14, 10, 0);
        panel.add(fieldBlock, gbc);
    }

    // Menyesuaikan petunjuk catatan khusus berdasarkan pilihan jenis sesi (termasuk TUGAS & QUIZ)
    private void perbaruiHintCatatan() {
        String jenis = (String) cmbJenisSesi.getSelectedItem();
        JenisSesi js = JenisSesi.fromDatabase(jenis);
        if (!txtCatatanKhusus.isErrorState()) {
            lblHintCatatan.setText("Petunjuk: " + js.getPetunjukCatatan());
            lblHintCatatan.setForeground(StudyMateTheme.TEXT_MUTED);
        }
    }

    // === VALIDASI INLINE PER FIELD ===

    private boolean validasiFieldMataKuliah(boolean tampilkanError) {
        String teks = txtMataKuliah.getText().trim();
        int len = teks.length();
        lblCountMataKuliah.setText(len + "/100");
        lblCountMataKuliah.setForeground(len > 100 ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_MUTED);

        if (teks.isEmpty()) {
            if (tampilkanError) {
                txtMataKuliah.setErrorState(true);
                lblInfoMataKuliah.setText("Mata Kuliah wajib diisi.");
                lblInfoMataKuliah.setForeground(StudyMateTheme.DANGER);
            } else {
                txtMataKuliah.setErrorState(false);
                lblInfoMataKuliah.setText("Wajib diisi • maksimal 100 karakter");
                lblInfoMataKuliah.setForeground(StudyMateTheme.TEXT_MUTED);
            }
            return false;
        }
        if (len > 100) {
            txtMataKuliah.setErrorState(true);
            lblInfoMataKuliah.setText("Maksimal 100 karakter (kelebihan " + (len - 100) + " karakter).");
            lblInfoMataKuliah.setForeground(StudyMateTheme.DANGER);
            return false;
        }
        txtMataKuliah.setErrorState(false);
        lblInfoMataKuliah.setText("Valid • " + len + " karakter");
        lblInfoMataKuliah.setForeground(StudyMateTheme.SUCCESS_TEXT);
        return true;
    }

    private boolean validasiFieldTopik(boolean tampilkanError) {
        String teks = txtTopik.getText().trim();
        int len = teks.length();
        lblCountTopik.setText(len + "/150");
        lblCountTopik.setForeground(len > 150 ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_MUTED);

        if (teks.isEmpty()) {
            if (tampilkanError) {
                txtTopik.setErrorState(true);
                lblInfoTopik.setText("Topik Belajar wajib diisi.");
                lblInfoTopik.setForeground(StudyMateTheme.DANGER);
            } else {
                txtTopik.setErrorState(false);
                lblInfoTopik.setText("Wajib diisi • maksimal 150 karakter");
                lblInfoTopik.setForeground(StudyMateTheme.TEXT_MUTED);
            }
            return false;
        }
        if (len > 150) {
            txtTopik.setErrorState(true);
            lblInfoTopik.setText("Maksimal 150 karakter (kelebihan " + (len - 150) + " karakter).");
            lblInfoTopik.setForeground(StudyMateTheme.DANGER);
            return false;
        }
        txtTopik.setErrorState(false);
        lblInfoTopik.setText("Valid • " + len + " karakter");
        lblInfoTopik.setForeground(StudyMateTheme.SUCCESS_TEXT);
        return true;
    }

    private boolean validasiFieldTanggal(boolean tampilkanError) {
        String raw = txtTanggal.getText().trim();
        try {
            LocalDate.parse(raw);
            txtTanggal.setErrorState(false);
            lblInfoTanggal.setText("Format tanggal valid (" + raw + ")");
            lblInfoTanggal.setForeground(tampilkanError ? StudyMateTheme.SUCCESS_TEXT : StudyMateTheme.TEXT_MUTED);
            return true;
        } catch (DateTimeParseException ex) {
            if (tampilkanError) {
                txtTanggal.setErrorState(true);
                lblInfoTanggal.setText("Format tidak valid — gunakan YYYY-MM-DD (cth: " + LocalDate.now() + ")");
                lblInfoTanggal.setForeground(StudyMateTheme.DANGER);
            } else {
                txtTanggal.setErrorState(false);
                lblInfoTanggal.setText("Format standar: YYYY-MM-DD");
                lblInfoTanggal.setForeground(StudyMateTheme.TEXT_MUTED);
            }
            return false;
        }
    }

    private boolean validasiFieldWaktu(boolean tampilkanError) {
        String raw = txtWaktuTenggat.getText().trim();
        try {
            LocalTime waktu = WaktuTenggatUtil.parseWaktuTenggatStrict(raw);
            txtWaktuTenggat.setErrorState(false);
            lblInfoWaktu.setText("Tenggat pukul " + waktu.format(WaktuTenggatUtil.FORMAT_JAM_MENIT) + " WIB/lokal");
            lblInfoWaktu.setForeground(tampilkanError ? StudyMateTheme.SUCCESS_TEXT : StudyMateTheme.TEXT_MUTED);
            return true;
        } catch (DateTimeParseException ex) {
            if (tampilkanError) {
                txtWaktuTenggat.setErrorState(true);
                lblInfoWaktu.setText("Format tidak valid — gunakan HH:mm 24 jam (cth: 23:59 atau 14:30)");
                lblInfoWaktu.setForeground(StudyMateTheme.DANGER);
            } else {
                txtWaktuTenggat.setErrorState(false);
                lblInfoWaktu.setText("Format 24 jam: HH:mm (dipakai untuk countdown & overtime)");
                lblInfoWaktu.setForeground(StudyMateTheme.TEXT_MUTED);
            }
            return false;
        }
    }

    private boolean validasiFieldDurasi(boolean tampilkanError) {
        String raw = txtDurasi.getText().trim();
        try {
            int durasi = Integer.parseInt(raw);
            if (durasi <= 0) {
                if (tampilkanError) {
                    txtDurasi.setErrorState(true);
                    lblInfoDurasi.setText("Durasi harus lebih besar dari 0 menit.");
                    lblInfoDurasi.setForeground(StudyMateTheme.DANGER);
                }
                return false;
            }
            if (durasi > 1440) {
                if (tampilkanError) {
                    txtDurasi.setErrorState(true);
                    lblInfoDurasi.setText("Durasi terlalu besar (maksimal 1440 menit / 24 jam per sesi).");
                    lblInfoDurasi.setForeground(StudyMateTheme.DANGER);
                }
                return false;
            }
            txtDurasi.setErrorState(false);
            lblInfoDurasi.setText("Setara " + StudyMateTheme.formatDurasiJamMenit(durasi));
            lblInfoDurasi.setForeground(tampilkanError ? StudyMateTheme.SUCCESS_TEXT : StudyMateTheme.TEXT_MUTED);
            return true;
        } catch (NumberFormatException ex) {
            if (tampilkanError) {
                txtDurasi.setErrorState(true);
                lblInfoDurasi.setText("Masukkan angka bulat positif (cth: 25, 45, 60, atau 90).");
                lblInfoDurasi.setForeground(StudyMateTheme.DANGER);
            } else {
                txtDurasi.setErrorState(false);
                lblInfoDurasi.setText("Angka bulat positif (> 0 menit)");
                lblInfoDurasi.setForeground(StudyMateTheme.TEXT_MUTED);
            }
            return false;
        }
    }

    private boolean validasiFieldCatatan(boolean tampilkanError) {
        String teks = txtCatatanKhusus.getText().trim();
        int len = teks.length();
        lblCountCatatan.setText(len + "/150");
        lblCountCatatan.setForeground(len > 150 ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_MUTED);

        if (len > 150) {
            txtCatatanKhusus.setErrorState(true);
            lblHintCatatan.setText("Catatan maksimal 150 karakter (kelebihan " + (len - 150) + " karakter).");
            lblHintCatatan.setForeground(StudyMateTheme.DANGER);
            return false;
        }
        txtCatatanKhusus.setErrorState(false);
        perbaruiHintCatatan();
        return true;
    }

    // Menghitung pratinjau ringkasan sesi & beban belajar secara langsung sebelum disimpan
    private void perbaruiPratinjauRingkasan() {
        String matkul = txtMataKuliah.getText() == null ? "" : txtMataKuliah.getText().trim();
        String topik = txtTopik.getText() == null ? "" : txtTopik.getText().trim();
        String jenisKode = (String) cmbJenisSesi.getSelectedItem();
        String status = (String) cmbStatus.getSelectedItem();
        String catatan = txtCatatanKhusus.getText() == null ? "" : txtCatatanKhusus.getText().trim();

        JenisSesi js = JenisSesi.fromDatabase(jenisKode);

        // Badge jenis sesi & status
        badgePreviewJenis.setText(js.getLabelTampil().toUpperCase());
        badgePreviewJenis.setBadgeColors(
                StudyMateTheme.softColorForJenisSesi(js.getKode()),
                StudyMateTheme.textColorForJenisSesi(js.getKode())
        );

        boolean isSelesai = "SELESAI".equalsIgnoreCase(status);
        badgePreviewStatus.setText(isSelesai ? "SELESAI" : "BELUM");
        badgePreviewStatus.setBadgeColors(
                isSelesai ? StudyMateTheme.SUCCESS_SOFT : StudyMateTheme.WARNING_SOFT,
                isSelesai ? StudyMateTheme.SUCCESS_TEXT : StudyMateTheme.WARNING_TEXT
        );

        // Headline Mata Kuliah & Topik
        if (matkul.isEmpty()) {
            lblPreviewMatkul.setText("Mata kuliah belum diisi");
            lblPreviewMatkul.setForeground(StudyMateTheme.TEXT_PLACEHOLDER);
        } else {
            lblPreviewMatkul.setText(potongTeks(matkul, 38));
            lblPreviewMatkul.setForeground(StudyMateTheme.TEXT_SECONDARY);
        }

        if (topik.isEmpty()) {
            lblPreviewTopik.setText("Topik belajar belum diisi");
            lblPreviewTopik.setForeground(StudyMateTheme.TEXT_PLACEHOLDER);
        } else {
            lblPreviewTopik.setText(potongTeks(topik, 36));
            lblPreviewTopik.setForeground(StudyMateTheme.TEXT_PRIMARY);
        }

        // Pratinjau tenggat & estimasi waktu realtime
        LocalDate parsedDate = null;
        LocalTime parsedTime = null;
        try {
            parsedDate = LocalDate.parse(txtTanggal.getText().trim());
        } catch (DateTimeParseException ignored) {
        }
        try {
            parsedTime = WaktuTenggatUtil.parseWaktuTenggatStrict(txtWaktuTenggat.getText().trim());
        } catch (DateTimeParseException ignored) {
        }

        if (parsedDate != null && parsedTime != null) {
            LocalDateTime tenggat = LocalDateTime.of(parsedDate, parsedTime);
            lblPreviewTenggat.setText(tenggat.format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS));
            lblPreviewTenggat.setForeground(StudyMateTheme.TEXT_PRIMARY);

            if (isSelesai) {
                lblPreviewStatusWaktu.setText("Tuntas (timer nonaktif)");
                lblPreviewStatusWaktu.setForeground(StudyMateTheme.SUCCESS_TEXT);
            } else {
                WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasiTenggat(tenggat, LocalDateTime.now());
                if (info.isOvertime()) {
                    lblPreviewStatusWaktu.setText("Terlambat " + info.getTeksTimer());
                    lblPreviewStatusWaktu.setForeground(StudyMateTheme.DANGER);
                } else if (info.getStatusWaktu() == WaktuTenggatUtil.StatusWaktu.SEGERA) {
                    lblPreviewStatusWaktu.setText("Segera • " + info.getTeksTimer());
                    lblPreviewStatusWaktu.setForeground(StudyMateTheme.WARNING);
                } else {
                    lblPreviewStatusWaktu.setText("Sisa " + info.getTeksTimer());
                    lblPreviewStatusWaktu.setForeground(StudyMateTheme.PRIMARY);
                }
            }
        } else {
            lblPreviewTenggat.setText("Periksa tanggal / jam");
            lblPreviewTenggat.setForeground(StudyMateTheme.DANGER);
            lblPreviewStatusWaktu.setText("-");
            lblPreviewStatusWaktu.setForeground(StudyMateTheme.TEXT_MUTED);
        }

        // Bobot, durasi, beban, dan label detail polimorfik
        lblPreviewBobot.setText(String.format("%.2fx / jam", js.getBobot()));
        boolean durasiValid = false;
        try {
            int durasi = Integer.parseInt(txtDurasi.getText().trim());
            if (durasi > 0 && durasi <= 1440) {
                durasiValid = true;
                SesiBelajar previewObj = JenisSesi.buatObjekSesi(
                        0, "Preview", "Preview", js.getKode(),
                        LocalDate.now(), SesiBelajar.WAKTU_TENGGAT_DEFAULT,
                        durasi, catatan, "BELUM"
                );
                lblPreviewDurasi.setText(durasi + " mnt (" + StudyMateTheme.formatDurasiJamMenit(durasi) + ")");
                lblPreviewBeban.setText(String.format("%.2f poin", previewObj.hitungBebanBelajar()));
                lblPreviewBeban.setForeground(StudyMateTheme.PRIMARY);
                lblPreviewDetail.setText(potongTeks(previewObj.getLabelDetailKhusus(), 24));
            } else {
                lblPreviewDurasi.setText("Harus 1–1440 menit");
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

        boolean semuaSiap = !matkul.isEmpty() && matkul.length() <= 100
                && !topik.isEmpty() && topik.length() <= 150
                && parsedDate != null && parsedTime != null
                && durasiValid && catatan.length() <= 150
                && JenisSesi.isValidKode(jenisKode);

        if (semuaSiap) {
            badgePreviewSiap.setText("SIAP DISIMPAN");
            badgePreviewSiap.setBadgeColors(StudyMateTheme.SUCCESS_SOFT, StudyMateTheme.SUCCESS_TEXT);
        } else {
            badgePreviewSiap.setText("LENGKAPI FORM");
            badgePreviewSiap.setBadgeColors(StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
        }

        revalidate();
        repaint();
    }

    private String potongTeks(String teks, int maks) {
        if (teks == null) {
            return "-";
        }
        return teks.length() > maks ? teks.substring(0, maks - 3) + "..." : teks;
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
        txtMataKuliah.setErrorState(false);
        txtTopik.setErrorState(false);
        txtTanggal.setErrorState(false);
        txtWaktuTenggat.setErrorState(false);
        txtDurasi.setErrorState(false);
        txtCatatanKhusus.setErrorState(false);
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
            sedangResetProgramatik = true;
            try {
                resetBorderInput();
                sentuhMataKuliah = false;
                sentuhTopik = false;
                sentuhTanggal = false;
                sentuhWaktu = false;
                sentuhDurasi = false;
                sentuhCatatan = false;

                idSesiSedangDiedit = sesi.getIdSesi();
                txtMataKuliah.setText(sesi.getMataKuliah());
                txtTopik.setText(sesi.getTopik());
                cmbJenisSesi.setSelectedItem(JenisSesi.fromDatabase(sesi.getJenisSesi()).getKode());
                txtTanggal.setText(sesi.getTanggalJadwal().toString());
                txtWaktuTenggat.setText(sesi.getWaktuTenggat().format(WaktuTenggatUtil.FORMAT_JAM_MENIT));
                txtDurasi.setText(String.valueOf(sesi.getDurasiMenit()));
                txtCatatanKhusus.setText(sesi.getCatatanKhusus());
                cmbStatus.setSelectedItem(sesi.getStatus());
            } finally {
                sedangResetProgramatik = false;
            }

            validasiFieldMataKuliah(false);
            validasiFieldTopik(false);
            validasiFieldTanggal(false);
            validasiFieldWaktu(false);
            validasiFieldDurasi(false);
            validasiFieldCatatan(false);
            perbaruiHintCatatan();
            perbaruiHighlightPreset();
            perbaruiPratinjauRingkasan();

            badgeMode.setText("EDIT SESI #" + idSesiSedangDiedit);
            badgeMode.setBadgeColors(StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
            btnSimpan.setEnabled(false);
            btnUpdate.setEnabled(true);
            btnReset.setText("Batal Edit");

            tampilkanStatus(
                    StudyMateTheme.BannerType.WARNING,
                    "Mode Edit #" + idSesiSedangDiedit + " (" + sesi.getMataKuliah()
                    + ") — ubah data lalu klik 'Simpan Perubahan'."
            );
            txtMataKuliah.requestFocusInWindow();
            revalidate();
            repaint();
        });
    }

    // Mengosongkan input dan mengembalikan form ke mode tambah
    public void resetForm() {
        Runnable task = () -> {
            sedangResetProgramatik = true;
            try {
                resetBorderInput();
                sentuhMataKuliah = false;
                sentuhTopik = false;
                sentuhTanggal = false;
                sentuhWaktu = false;
                sentuhDurasi = false;
                sentuhCatatan = false;

                txtMataKuliah.setText("");
                txtTopik.setText("");
                cmbJenisSesi.setSelectedIndex(0);
                txtTanggal.setText(LocalDate.now().toString());
                txtWaktuTenggat.setText(SesiBelajar.WAKTU_TENGGAT_DEFAULT.format(WaktuTenggatUtil.FORMAT_JAM_MENIT));
                txtDurasi.setText("60");
                txtCatatanKhusus.setText("");
                cmbStatus.setSelectedIndex(0);
            } finally {
                sedangResetProgramatik = false;
            }

            validasiFieldMataKuliah(false);
            validasiFieldTopik(false);
            validasiFieldTanggal(false);
            validasiFieldWaktu(false);
            validasiFieldDurasi(false);
            validasiFieldCatatan(false);
            perbaruiHintCatatan();
            perbaruiHighlightPreset();
            perbaruiPratinjauRingkasan();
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

    // Memvalidasi seluruh field inline, membuat objek subclass SesiBelajar, lalu menjalankan SimpanSesiRunnable di Thread
    private void prosesSimpan(SimpanSesiRunnable.ModeAksi mode) {
        if (sedangMenyimpan) {
            return;
        }

        if (mode == SimpanSesiRunnable.ModeAksi.UPDATE && idSesiSedangDiedit <= 0) {
            tampilkanStatus(
                    StudyMateTheme.BannerType.WARNING,
                    "Belum ada sesi yang dipilih untuk diedit. Buka halaman Riwayat lalu klik 'Edit Terpilih'."
            );
            return;
        }

        sentuhMataKuliah = true;
        sentuhTopik = true;
        sentuhTanggal = true;
        sentuhWaktu = true;
        sentuhDurasi = true;
        sentuhCatatan = true;

        boolean okMatkul = validasiFieldMataKuliah(true);
        boolean okTopik = validasiFieldTopik(true);
        boolean okTanggal = validasiFieldTanggal(true);
        boolean okWaktu = validasiFieldWaktu(true);
        boolean okDurasi = validasiFieldDurasi(true);
        boolean okCatatan = validasiFieldCatatan(true);

        String jenisSesi = (String) cmbJenisSesi.getSelectedItem();
        boolean okJenis = JenisSesi.isValidKode(jenisSesi);

        if (!okMatkul) {
            txtMataKuliah.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Periksa kembali field Mata Kuliah sebelum menyimpan.");
            return;
        }
        if (!okTopik) {
            txtTopik.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Periksa kembali field Topik Belajar sebelum menyimpan.");
            return;
        }
        if (!okJenis) {
            cmbJenisSesi.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Jenis Sesi tidak valid. Pilih salah satu opsi yang tersedia.");
            return;
        }
        if (!okTanggal) {
            txtTanggal.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Format tanggal tidak valid. Gunakan YYYY-MM-DD (cth: " + LocalDate.now() + ").");
            return;
        }
        if (!okWaktu) {
            txtWaktuTenggat.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Format waktu tenggat tidak valid. Gunakan HH:mm (cth: 23:59).");
            return;
        }
        if (!okDurasi) {
            txtDurasi.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Durasi belajar harus berupa angka bulat antara 1 hingga 1440 menit.");
            return;
        }
        if (!okCatatan) {
            txtCatatanKhusus.requestFocusInWindow();
            tampilkanStatus(StudyMateTheme.BannerType.ERROR, "Catatan Khusus maksimal 150 karakter.");
            return;
        }

        String mataKuliah = txtMataKuliah.getText().trim();
        String topik = txtTopik.getText().trim();
        LocalDate tanggal = LocalDate.parse(txtTanggal.getText().trim());
        LocalTime waktuTenggat = WaktuTenggatUtil.parseWaktuTenggatStrict(txtWaktuTenggat.getText().trim());
        int durasi = Integer.parseInt(txtDurasi.getText().trim());
        String catatan = txtCatatanKhusus.getText().trim();
        String status = (String) cmbStatus.getSelectedItem();

        try {
            JenisSesi jenisValid = JenisSesi.fromKodeStrict(jenisSesi);
            SesiBelajar sesi = JenisSesi.buatObjekSesi(
                    idSesiSedangDiedit, mataKuliah, topik, jenisValid.getKode(),
                    tanggal, waktuTenggat, durasi, catatan, status
            );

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
                        tampilkanStatus(
                                StudyMateTheme.BannerType.SUCCESS,
                                pesanSukses + " Seluruh halaman (Pantau Progres, Lama Belajar, & Riwayat) telah disinkronkan."
                        );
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
