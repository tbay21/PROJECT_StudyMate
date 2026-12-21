import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;
import javax.swing.*;

// Panel halaman Form Sesi Belajar untuk menambah atau mengedit sesi belajar
public class PanelFormSesi extends JPanel {

    public interface ListenerFormSesi {
        void onSimpanSukses(String pesan);
    }

    private static final int[] PRESET_DURASI = {25, 45, 60, 90};

    private final JadwalDAO jadwalDAO;
    private final ListenerFormSesi listener;

    private StudyMateTheme.ModernTextField txtMataKuliah, txtTopik, txtTanggal, txtWaktuTenggat, txtDurasi, txtCatatanKhusus;
    private JComboBox<String> cmbJenisSesi, cmbStatus;

    private JLabel lblInfoMataKuliah, lblCountMataKuliah, lblInfoTopik, lblCountTopik;
    private JLabel lblInfoTanggal, lblInfoWaktu, lblInfoDurasi, lblHintCatatan, lblCountCatatan;
    private final boolean[] sentuh = new boolean[6]; // 0:matkul 1:topik 2:tgl 3:waktu 4:durasi 5:catatan
    private boolean sedangReset = false, sedangMenyimpan = false;
    private int idSesiSedangDiedit = 0;

    private StudyMateTheme.ModernButton btnHariIni, btnBesok, btnPlus7Hari, btnJam2359, btnJam1700, btnJamPlus1;
    private final Map<Integer, StudyMateTheme.ModernButton> chipDurasiMap = new LinkedHashMap<>();
    private StudyMateTheme.PillBadge badgeMode, badgePreviewJenis, badgePreviewStatus, badgePreviewSiap;
    private StudyMateTheme.StatusBanner statusBanner;
    private StudyMateTheme.ModernButton btnSimpan, btnUpdate, btnReset;

    private JLabel lblPreviewMatkul, lblPreviewTopik, lblPreviewTenggat, lblPreviewStatusWaktu;
    private JLabel lblPreviewBobot, lblPreviewDurasi, lblPreviewBeban, lblPreviewDetail;

    public PanelFormSesi(JadwalDAO jadwalDAO, ListenerFormSesi listener) {
        this.jadwalDAO = jadwalDAO;
        this.listener = listener;
        initKomponen();
        perbaruiHintCatatan();
        perbaruiHighlightPreset();
        perbaruiPratinjau();
        aturModeTambah();
    }

    private void initKomponen() {
        setLayout(new BorderLayout());
        setBackground(StudyMateTheme.BG_CANVAS);

        StudyMateTheme.ScrollablePanel wrapper = new StudyMateTheme.ScrollablePanel();
        wrapper.setLayout(new GridBagLayout());
        wrapper.setBackground(StudyMateTheme.BG_CANVAS);
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.weighty = 1.0;

        gbc.gridx = 0; gbc.weightx = 0.64; gbc.insets = new Insets(0, 0, 0, 18);
        wrapper.add(buatKartuForm(), gbc);

        gbc.gridx = 1; gbc.weightx = 0.36; gbc.insets = new Insets(0, 0, 0, 0);
        wrapper.add(buatPanelSamping(), gbc);

        JScrollPane sp = new JScrollPane(wrapper);
        StudyMateTheme.stylePageScrollPane(sp);
        add(sp, BorderLayout.CENTER);
    }

    private JPanel buatKartuForm() {
        StudyMateTheme.RoundedPanel card = new StudyMateTheme.RoundedPanel();
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // Header + status banner
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(LEFT_ALIGNMENT);
        badgeMode = new StudyMateTheme.PillBadge("MODE TAMBAH", StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        badgeWrap.setOpaque(false);
        badgeWrap.add(badgeMode);
        titleRow.add(StudyMateTheme.buatHeaderKartu("Tambah & Kelola Sesi Belajar",
                "Susun rencana belajar, tugas, atau persiapan quiz dengan tenggat dan durasi terukur."), BorderLayout.CENTER);
        titleRow.add(badgeWrap, BorderLayout.EAST);

        statusBanner = new StudyMateTheme.StatusBanner();
        statusBanner.setAlignmentX(LEFT_ALIGNMENT);
        statusBanner.showMessage(StudyMateTheme.BannerType.INFO, "Lengkapi formulir lalu klik 'Tambah Sesi'. Pratinjau di kanan diperbarui otomatis.");

        header.add(titleRow);
        header.add(Box.createVerticalStrut(12));
        header.add(statusBanner);
        card.add(header, BorderLayout.NORTH);

        // Inisialisasi field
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

        lblInfoMataKuliah = buatCaption("Wajib diisi • maksimal 100 karakter");
        lblCountMataKuliah = buatCaption("0/100");
        lblInfoTopik = buatCaption("Wajib diisi • maksimal 150 karakter");
        lblCountTopik = buatCaption("0/150");
        lblInfoTanggal = buatCaption("Format standar: YYYY-MM-DD");
        lblInfoWaktu = buatCaption("Format 24 jam HH:mm (tenggat realtime)");
        lblInfoDurasi = buatCaption("Angka bulat positif (> 0 menit)");
        lblHintCatatan = buatCaption("");
        lblCountCatatan = buatCaption("0/150");

        JPanel sections = new JPanel();
        sections.setOpaque(false);
        sections.setLayout(new BoxLayout(sections, BoxLayout.Y_AXIS));

        // Bagian 1 & 2
        JPanel g1 = buatGrid();
        tambahField(g1, 0, 0, 1, "Mata Kuliah *", lblCountMataKuliah, txtMataKuliah, lblInfoMataKuliah);
        tambahField(g1, 1, 0, 1, "Topik Belajar *", lblCountTopik, txtTopik, lblInfoTopik);
        sections.add(buatBagian("1", "Informasi Akademik", "Tentukan mata kuliah dan topik yang dipelajari.", g1));
        sections.add(Box.createVerticalStrut(10));

        JPanel g2 = buatGrid();
        tambahField(g2, 0, 0, 1, "Jenis Sesi *", null, cmbJenisSesi, buatCaption("Bobot beban & kategori rekap"));
        tambahField(g2, 1, 0, 1, "Status *", null, cmbStatus, buatCaption("Status BELUM dipantau timer realtime"));
        sections.add(buatBagian("2", "Klasifikasi & Status Sesi", "Pilih jenis sesi dan status pengerjaan.", g2));
        sections.add(Box.createVerticalStrut(10));

        // Bagian 3: Jadwal, Tenggat & Durasi + preset chips
        btnHariIni = buatChip("Hari Ini", () -> setTanggal(LocalDate.now()));
        btnBesok = buatChip("Besok", () -> setTanggal(LocalDate.now().plusDays(1)));
        btnPlus7Hari = buatChip("+7 Hari", () -> setTanggal(LocalDate.now().plusDays(7)));

        btnJam2359 = buatChip("23:59", () -> setWaktu(LocalTime.of(23, 59)));
        btnJam1700 = buatChip("17:00", () -> setWaktu(LocalTime.of(17, 0)));
        btnJamPlus1 = buatChip("+1 Jam", () -> {
            LocalDateTime t = LocalDateTime.now().plusHours(1).withSecond(0).withNano(0);
            sentuh[2] = sentuh[3] = true;
            txtTanggal.setText(t.toLocalDate().toString());
            txtWaktuTenggat.setText(t.toLocalTime().format(WaktuTenggatUtil.FORMAT_JAM_MENIT));
            validasiTanggal(true);
            validasiWaktu(true);
            perbaruiHighlightPreset();
            perbaruiPratinjau();
        });

        List<JComponent> chipsDurasi = new ArrayList<>();
        for (int menit : PRESET_DURASI) {
            StudyMateTheme.ModernButton chip = buatChip(menit + " mnt", () -> {
                sentuh[4] = true;
                txtDurasi.setText(String.valueOf(menit));
                validasiDurasi(true);
                perbaruiHighlightPreset();
                perbaruiPratinjau();
            });
            chipDurasiMap.put(menit, chip);
            chipsDurasi.add(chip);
        }

        JPanel g3 = buatGrid();
        tambahField(g3, 0, 0, 1, "Tanggal (YYYY-MM-DD) *", null,
                bungkusPreset(txtTanggal, btnHariIni, btnBesok, btnPlus7Hari), lblInfoTanggal);
        tambahField(g3, 1, 0, 1, "Waktu Tenggat (HH:mm) *", null,
                bungkusPreset(txtWaktuTenggat, btnJam2359, btnJam1700, btnJamPlus1), lblInfoWaktu);
        tambahField(g3, 0, 1, 2, "Durasi Belajar (Menit) *", null,
                bungkusPreset(txtDurasi, chipsDurasi.toArray(new JComponent[0])), lblInfoDurasi);
        sections.add(buatBagian("3", "Jadwal, Tenggat Waktu & Durasi", "Gunakan tombol cepat atau isi manual.", g3));
        sections.add(Box.createVerticalStrut(10));

        // Bagian 4: Catatan
        JPanel g4 = buatGrid();
        tambahField(g4, 0, 0, 2, "Catatan Khusus (Opsional)", lblCountCatatan, txtCatatanKhusus, lblHintCatatan);
        sections.add(buatBagian("4", "Catatan Khusus", "Referensi materi, alat lab, atau target tugas/quiz.", g4));
        card.add(sections, BorderLayout.CENTER);

        // Footer tombol aksi
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudyMateTheme.BORDER_SOFT),
                BorderFactory.createEmptyBorder(14, 0, 0, 0)));
        JPanel tombolPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombolPanel.setOpaque(false);
        btnReset = new StudyMateTheme.ModernButton("Reset Form", StudyMateTheme.ButtonVariant.SECONDARY);
        btnUpdate = new StudyMateTheme.ModernButton("Simpan Perubahan", StudyMateTheme.ButtonVariant.SUCCESS);
        btnSimpan = new StudyMateTheme.ModernButton("Tambah Sesi", StudyMateTheme.ButtonVariant.PRIMARY);
        tombolPanel.add(btnReset);
        tombolPanel.add(btnUpdate);
        tombolPanel.add(btnSimpan);

        footer.add(buatCaption("* Field wajib diisi sebelum menyimpan"), BorderLayout.WEST);
        footer.add(tombolPanel, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);

        pasangListener();
        btnSimpan.addActionListener(e -> prosesSimpan(SimpanSesiRunnable.ModeAksi.TAMBAH));
        btnUpdate.addActionListener(e -> prosesSimpan(SimpanSesiRunnable.ModeAksi.UPDATE));
        btnReset.addActionListener(e -> {
            resetForm();
            tampilkanStatus(StudyMateTheme.BannerType.INFO, "Form berhasil dikosongkan dan kembali ke mode tambah sesi.");
        });
        return card;
    }

    private void pasangListener() {
        cmbJenisSesi.addActionListener(e -> { perbaruiHintCatatan(); perbaruiPratinjau(); });
        cmbStatus.addActionListener(e -> perbaruiPratinjau());

        ikatField(txtMataKuliah, 0, () -> validasiTeks(txtMataKuliah, lblInfoMataKuliah, lblCountMataKuliah, "Mata Kuliah", 100, true, sentuh[0]), false);
        ikatField(txtTopik, 1, () -> validasiTeks(txtTopik, lblInfoTopik, lblCountTopik, "Topik Belajar", 150, true, sentuh[1]), false);
        ikatField(txtTanggal, 2, () -> validasiTanggal(sentuh[2]), true);
        ikatField(txtWaktuTenggat, 3, () -> validasiWaktu(sentuh[3]), true);
        ikatField(txtDurasi, 4, () -> validasiDurasi(sentuh[4]), true);
        ikatField(txtCatatanKhusus, 5, () -> validasiCatatan(), false);
    }

    private void ikatField(JTextField field, int idx, Runnable validator, boolean updatePreset) {
        StudyMateTheme.onTextChange(field, () -> {
            if (!sedangReset) sentuh[idx] = true;
            validator.run();
            if (updatePreset) perbaruiHighlightPreset();
            perbaruiPratinjau();
        });
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                sentuh[idx] = true;
                validator.run();
            }
        });
    }

    private void setTanggal(LocalDate t) {
        sentuh[2] = true;
        txtTanggal.setText(t.toString());
        validasiTanggal(true);
        perbaruiHighlightPreset();
        perbaruiPratinjau();
    }

    private void setWaktu(LocalTime w) {
        sentuh[3] = true;
        txtWaktuTenggat.setText(w.format(WaktuTenggatUtil.FORMAT_JAM_MENIT));
        validasiWaktu(true);
        perbaruiHighlightPreset();
        perbaruiPratinjau();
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

        int durasiVal = -1;
        try { durasiVal = Integer.parseInt(txtDurasi.getText().trim()); } catch (NumberFormatException ignored) {}
        for (Map.Entry<Integer, StudyMateTheme.ModernButton> e : chipDurasiMap.entrySet()) {
            e.getValue().setSelectedChip(e.getKey() == durasiVal);
        }
    }

    private JPanel buatPanelSamping() {
        JPanel side = new JPanel();
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));

        // Kartu 1: Pratinjau Ringkasan Sesi
        StudyMateTheme.RoundedPanel previewCard = new StudyMateTheme.RoundedPanel();
        previewCard.setLayout(new BorderLayout(0, 12));
        previewCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        previewCard.setAlignmentX(LEFT_ALIGNMENT);

        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);
        JLabel lblJudulP = new JLabel("Pratinjau Ringkasan Sesi");
        lblJudulP.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulP.setForeground(StudyMateTheme.TEXT_PRIMARY);
        badgePreviewSiap = new StudyMateTheme.PillBadge("LENGKAPI FORM", StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
        head.add(lblJudulP, BorderLayout.CENTER);
        head.add(badgePreviewSiap, BorderLayout.EAST);

        StudyMateTheme.RoundedPanel hero = new StudyMateTheme.RoundedPanel(10, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
        hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        hero.setAlignmentX(LEFT_ALIGNMENT);

        JPanel badgeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        badgeRow.setOpaque(false);
        badgeRow.setAlignmentX(LEFT_ALIGNMENT);
        badgePreviewJenis = new StudyMateTheme.PillBadge("TEORI", StudyMateTheme.INFO_SOFT, StudyMateTheme.INFO_TEXT);
        badgePreviewStatus = new StudyMateTheme.PillBadge("BELUM", StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
        badgeRow.add(badgePreviewJenis);
        badgeRow.add(badgePreviewStatus);

        lblPreviewMatkul = buatCaption("Mata kuliah belum diisi");
        lblPreviewMatkul.setAlignmentX(LEFT_ALIGNMENT);
        lblPreviewTopik = new JLabel("Topik belajar belum diisi");
        lblPreviewTopik.setFont(StudyMateTheme.FONT_SUBSECTION);
        lblPreviewTopik.setForeground(StudyMateTheme.TEXT_SECONDARY);
        lblPreviewTopik.setAlignmentX(LEFT_ALIGNMENT);

        hero.add(badgeRow);
        hero.add(Box.createVerticalStrut(8));
        hero.add(lblPreviewMatkul);
        hero.add(Box.createVerticalStrut(2));
        hero.add(lblPreviewTopik);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(hero);
        body.add(Box.createVerticalStrut(10));

        lblPreviewTenggat = StudyMateTheme.buatBarisInfo(body, "Tenggat Waktu", LocalDate.now() + " • 23:59");
        lblPreviewStatusWaktu = StudyMateTheme.buatBarisInfo(body, "Estimasi Waktu", "-");
        lblPreviewDurasi = StudyMateTheme.buatBarisInfo(body, "Durasi Belajar", "60 mnt (1 jam)");
        lblPreviewBobot = StudyMateTheme.buatBarisInfo(body, "Bobot Polimorfik", "1.00x / jam");
        lblPreviewBeban = StudyMateTheme.buatBarisInfo(body, "Estimasi Beban", "1.00 poin");
        lblPreviewBeban.setForeground(StudyMateTheme.PRIMARY);
        lblPreviewBeban.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblPreviewDetail = StudyMateTheme.buatBarisInfo(body, "Label Detail", "Materi Teori");

        previewCard.add(head, BorderLayout.NORTH);
        previewCard.add(body, BorderLayout.CENTER);

        // Kartu 2: Panduan Jenis Sesi
        StudyMateTheme.RoundedPanel guideCard = new StudyMateTheme.RoundedPanel();
        guideCard.setLayout(new BorderLayout(0, 10));
        guideCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        guideCard.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lblJudulG = new JLabel("Panduan Jenis Sesi & Bobot");
        lblJudulG.setFont(StudyMateTheme.FONT_SECTION_TITLE);
        lblJudulG.setForeground(StudyMateTheme.TEXT_PRIMARY);

        JPanel listG = new JPanel();
        listG.setOpaque(false);
        listG.setLayout(new BoxLayout(listG, BoxLayout.Y_AXIS));
        for (JenisSesi js : JenisSesi.values()) {
            JPanel row = new JPanel(new BorderLayout(8, 2));
            row.setOpaque(false);
            row.setAlignmentX(LEFT_ALIGNMENT);
            JLabel lblN = new JLabel(js.getLabelTampil() + " (" + String.format("%.2fx", js.getBobot()) + ")",
                    new StudyMateTheme.DotIcon(StudyMateTheme.colorForJenisSesi(js.getKode()), 9), SwingConstants.LEFT);
            lblN.setFont(StudyMateTheme.FONT_LABEL);
            lblN.setForeground(StudyMateTheme.TEXT_PRIMARY);
            lblN.setIconTextGap(8);
            JLabel lblD = new JLabel("<html><body style='width:230px; color:#64748B;'>"
                    + StudyMateTheme.escapeHtml(js.getDeskripsiSingkat()) + "</body></html>");
            lblD.setFont(StudyMateTheme.FONT_CAPTION);
            lblD.setBorder(BorderFactory.createEmptyBorder(0, 17, 0, 0));
            row.add(lblN, BorderLayout.NORTH);
            row.add(lblD, BorderLayout.CENTER);
            listG.add(row);
            listG.add(Box.createVerticalStrut(7));
        }
        guideCard.add(lblJudulG, BorderLayout.NORTH);
        guideCard.add(listG, BorderLayout.CENTER);

        side.add(previewCard);
        side.add(Box.createVerticalStrut(14));
        side.add(guideCard);
        side.add(Box.createVerticalGlue());
        return side;
    }

    // === HELPER LAYOUT RINGKAS ===

    private JPanel buatGrid() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        return p;
    }

    private JPanel buatBagian(String no, String judul, String sub, JPanel isi) {
        StudyMateTheme.RoundedPanel box = new StudyMateTheme.RoundedPanel(12, StudyMateTheme.BG_SUBTLE, StudyMateTheme.BORDER_SOFT);
        box.setLayout(new BorderLayout(0, 10));
        box.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        box.setAlignmentX(LEFT_ALIGNMENT);
        box.add(StudyMateTheme.buatHeaderBagianForm(no, judul, sub), BorderLayout.NORTH);
        box.add(isi, BorderLayout.CENTER);
        return box;
    }

    private StudyMateTheme.ModernButton buatChip(String teks, Runnable aksi) {
        StudyMateTheme.ModernButton b = new StudyMateTheme.ModernButton(teks, StudyMateTheme.ButtonVariant.CHIP);
        b.addActionListener(e -> aksi.run());
        return b;
    }

    private JPanel bungkusPreset(JComponent field, JComponent... chips) {
        JPanel box = new JPanel(new BorderLayout(0, 6));
        box.setOpaque(false);
        box.add(field, BorderLayout.CENTER);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.setOpaque(false);
        for (JComponent c : chips) row.add(c);
        box.add(row, BorderLayout.SOUTH);
        return box;
    }

    private JLabel buatCaption(String teks) {
        JLabel lbl = new JLabel(teks);
        lbl.setFont(StudyMateTheme.FONT_CAPTION);
        lbl.setForeground(StudyMateTheme.TEXT_MUTED);
        return lbl;
    }

    private void tambahField(JPanel panel, int col, int row, int span,
                             String labelText, JLabel counter, Component comp, JLabel helper) {
        JPanel block = new JPanel(new BorderLayout(0, 5));
        block.setOpaque(false);
        JPanel labelRow = new JPanel(new BorderLayout(8, 0));
        labelRow.setOpaque(false);
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(StudyMateTheme.FONT_LABEL);
        lbl.setForeground(StudyMateTheme.TEXT_PRIMARY);
        labelRow.add(lbl, BorderLayout.WEST);
        if (counter != null) labelRow.add(counter, BorderLayout.EAST);
        block.add(labelRow, BorderLayout.NORTH);
        block.add(comp, BorderLayout.CENTER);
        if (helper != null) block.add(helper, BorderLayout.SOUTH);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.gridx = col; gbc.gridy = row; gbc.gridwidth = span;
        gbc.weightx = (span == 2) ? 1.0 : 0.5;
        gbc.insets = new Insets(0, col == 0 ? 0 : 14, 10, 0);
        panel.add(block, gbc);
    }

    // === VALIDASI INLINE ===

    private void perbaruiHintCatatan() {
        JenisSesi js = JenisSesi.fromDatabase((String) cmbJenisSesi.getSelectedItem());
        if (!txtCatatanKhusus.isErrorState()) {
            lblHintCatatan.setText("Petunjuk: " + js.getPetunjukCatatan());
            lblHintCatatan.setForeground(StudyMateTheme.TEXT_MUTED);
        }
    }

    private boolean validasiTeks(StudyMateTheme.ModernTextField field, JLabel info, JLabel count,
                                 String nama, int maks, boolean wajib, boolean showErr) {
        String teks = field.getText().trim();
        int len = teks.length();
        count.setText(len + "/" + maks);
        count.setForeground(len > maks ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_MUTED);

        if (wajib && teks.isEmpty()) {
            field.setErrorState(showErr);
            info.setText(showErr ? (nama + " wajib diisi.") : ("Wajib diisi • maksimal " + maks + " karakter"));
            info.setForeground(showErr ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_MUTED);
            return false;
        }
        if (len > maks) {
            field.setErrorState(true);
            info.setText("Maksimal " + maks + " karakter (kelebihan " + (len - maks) + ").");
            info.setForeground(StudyMateTheme.DANGER);
            return false;
        }
        field.setErrorState(false);
        info.setText("Valid • " + len + " karakter");
        info.setForeground(StudyMateTheme.SUCCESS_TEXT);
        return true;
    }

    private boolean validasiTanggal(boolean showErr) {
        String raw = txtTanggal.getText().trim();
        try {
            LocalDate.parse(raw);
            txtTanggal.setErrorState(false);
            lblInfoTanggal.setText("Format tanggal valid (" + raw + ")");
            lblInfoTanggal.setForeground(showErr ? StudyMateTheme.SUCCESS_TEXT : StudyMateTheme.TEXT_MUTED);
            return true;
        } catch (DateTimeParseException ex) {
            txtTanggal.setErrorState(showErr);
            lblInfoTanggal.setText(showErr ? "Format tidak valid — gunakan YYYY-MM-DD" : "Format standar: YYYY-MM-DD");
            lblInfoTanggal.setForeground(showErr ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_MUTED);
            return false;
        }
    }

    private boolean validasiWaktu(boolean showErr) {
        try {
            LocalTime w = WaktuTenggatUtil.parseWaktuTenggatStrict(txtWaktuTenggat.getText().trim());
            txtWaktuTenggat.setErrorState(false);
            lblInfoWaktu.setText("Tenggat pukul " + w.format(WaktuTenggatUtil.FORMAT_JAM_MENIT));
            lblInfoWaktu.setForeground(showErr ? StudyMateTheme.SUCCESS_TEXT : StudyMateTheme.TEXT_MUTED);
            return true;
        } catch (DateTimeParseException ex) {
            txtWaktuTenggat.setErrorState(showErr);
            lblInfoWaktu.setText(showErr ? "Format tidak valid — gunakan HH:mm 24 jam" : "Format 24 jam HH:mm");
            lblInfoWaktu.setForeground(showErr ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_MUTED);
            return false;
        }
    }

    private boolean validasiDurasi(boolean showErr) {
        try {
            int d = Integer.parseInt(txtDurasi.getText().trim());
            if (d <= 0 || d > 1440) {
                txtDurasi.setErrorState(showErr);
                lblInfoDurasi.setText(d <= 0 ? "Durasi harus > 0 menit." : "Maksimal 1440 menit (24 jam).");
                lblInfoDurasi.setForeground(showErr ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_MUTED);
                return false;
            }
            txtDurasi.setErrorState(false);
            lblInfoDurasi.setText("Setara " + StudyMateTheme.formatDurasiJamMenit(d));
            lblInfoDurasi.setForeground(showErr ? StudyMateTheme.SUCCESS_TEXT : StudyMateTheme.TEXT_MUTED);
            return true;
        } catch (NumberFormatException ex) {
            txtDurasi.setErrorState(showErr);
            lblInfoDurasi.setText(showErr ? "Masukkan angka bulat positif (cth: 45, 60)." : "Angka bulat positif (> 0 menit)");
            lblInfoDurasi.setForeground(showErr ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_MUTED);
            return false;
        }
    }

    private boolean validasiCatatan() {
        int len = txtCatatanKhusus.getText().trim().length();
        lblCountCatatan.setText(len + "/150");
        lblCountCatatan.setForeground(len > 150 ? StudyMateTheme.DANGER : StudyMateTheme.TEXT_MUTED);
        if (len > 150) {
            txtCatatanKhusus.setErrorState(true);
            lblHintCatatan.setText("Catatan maksimal 150 karakter.");
            lblHintCatatan.setForeground(StudyMateTheme.DANGER);
            return false;
        }
        txtCatatanKhusus.setErrorState(false);
        perbaruiHintCatatan();
        return true;
    }

    private void perbaruiPratinjau() {
        String matkul = txtMataKuliah.getText().trim(), topik = txtTopik.getText().trim();
        String jenisKode = (String) cmbJenisSesi.getSelectedItem();
        boolean isSelesai = "SELESAI".equalsIgnoreCase((String) cmbStatus.getSelectedItem());
        JenisSesi js = JenisSesi.fromDatabase(jenisKode);

        badgePreviewJenis.setText(js.getLabelTampil().toUpperCase());
        badgePreviewJenis.setBadgeColors(StudyMateTheme.softColorForJenisSesi(js.getKode()), StudyMateTheme.textColorForJenisSesi(js.getKode()));
        badgePreviewStatus.setText(isSelesai ? "SELESAI" : "BELUM");
        badgePreviewStatus.setBadgeColors(
                isSelesai ? StudyMateTheme.SUCCESS_SOFT : StudyMateTheme.WARNING_SOFT,
                isSelesai ? StudyMateTheme.SUCCESS_TEXT : StudyMateTheme.WARNING_TEXT);

        lblPreviewMatkul.setText(matkul.isEmpty() ? "Mata kuliah belum diisi" : StudyMateTheme.potongTeks(matkul, 38));
        lblPreviewMatkul.setForeground(matkul.isEmpty() ? StudyMateTheme.TEXT_PLACEHOLDER : StudyMateTheme.TEXT_SECONDARY);
        lblPreviewTopik.setText(topik.isEmpty() ? "Topik belajar belum diisi" : StudyMateTheme.potongTeks(topik, 36));
        lblPreviewTopik.setForeground(topik.isEmpty() ? StudyMateTheme.TEXT_PLACEHOLDER : StudyMateTheme.TEXT_PRIMARY);

        LocalDate tgl = null; LocalTime wkt = null;
        try { tgl = LocalDate.parse(txtTanggal.getText().trim()); } catch (DateTimeParseException ignored) {}
        try { wkt = WaktuTenggatUtil.parseWaktuTenggatStrict(txtWaktuTenggat.getText().trim()); } catch (DateTimeParseException ignored) {}

        if (tgl != null && wkt != null) {
            LocalDateTime tenggat = LocalDateTime.of(tgl, wkt);
            lblPreviewTenggat.setText(tenggat.format(WaktuTenggatUtil.FORMAT_TENGGAT_RINGKAS));
            lblPreviewTenggat.setForeground(StudyMateTheme.TEXT_PRIMARY);
            if (isSelesai) {
                lblPreviewStatusWaktu.setText("Tuntas (timer nonaktif)");
                lblPreviewStatusWaktu.setForeground(StudyMateTheme.SUCCESS_TEXT);
            } else {
                WaktuTenggatUtil.InfoWaktu info = WaktuTenggatUtil.evaluasiTenggat(tenggat, LocalDateTime.now());
                lblPreviewStatusWaktu.setText(info.isOvertime() ? "Terlambat " + info.getTeksTimer() : "Sisa " + info.getTeksTimer());
                lblPreviewStatusWaktu.setForeground(info.isOvertime() ? StudyMateTheme.DANGER
                        : (WaktuTenggatUtil.StatusWaktu.SEGERA.equals(info.getStatusWaktu()) ? StudyMateTheme.WARNING : StudyMateTheme.PRIMARY));
            }
        } else {
            lblPreviewTenggat.setText("Periksa tanggal / jam");
            lblPreviewTenggat.setForeground(StudyMateTheme.DANGER);
            lblPreviewStatusWaktu.setText("-");
        }

        lblPreviewBobot.setText(String.format("%.2fx / jam", js.getBobot()));
        boolean durasiOk = false;
        try {
            int d = Integer.parseInt(txtDurasi.getText().trim());
            if (d > 0 && d <= 1440) {
                durasiOk = true;
                SesiBelajar pv = JenisSesi.buatObjekSesi(0, "P", "P", js.getKode(),
                        LocalDate.now(), SesiBelajar.WAKTU_TENGGAT_DEFAULT, d, txtCatatanKhusus.getText().trim(), "BELUM");
                lblPreviewDurasi.setText(d + " mnt (" + StudyMateTheme.formatDurasiJamMenit(d) + ")");
                lblPreviewBeban.setText(String.format("%.2f poin", pv.hitungBebanBelajar()));
                lblPreviewDetail.setText(StudyMateTheme.potongTeks(pv.getLabelDetailKhusus(), 24));
            }
        } catch (NumberFormatException ignored) {}
        if (!durasiOk) {
            lblPreviewDurasi.setText("Harus 1–1440 menit");
            lblPreviewBeban.setText("-");
            lblPreviewDetail.setText("-");
        }

        boolean siap = !matkul.isEmpty() && matkul.length() <= 100 && !topik.isEmpty() && topik.length() <= 150
                && tgl != null && wkt != null && durasiOk && txtCatatanKhusus.getText().trim().length() <= 150
                && JenisSesi.isValidKode(jenisKode);
        badgePreviewSiap.setText(siap ? "SIAP DISIMPAN" : "LENGKAPI FORM");
        badgePreviewSiap.setBadgeColors(
                siap ? StudyMateTheme.SUCCESS_SOFT : StudyMateTheme.WARNING_SOFT,
                siap ? StudyMateTheme.SUCCESS_TEXT : StudyMateTheme.WARNING_TEXT);
    }

    private void aturModeTambah() {
        idSesiSedangDiedit = 0;
        badgeMode.setText("MODE TAMBAH");
        badgeMode.setBadgeColors(StudyMateTheme.PRIMARY_SOFT, StudyMateTheme.PRIMARY);
        btnSimpan.setEnabled(!sedangMenyimpan);
        btnUpdate.setEnabled(false);
        btnReset.setText("Reset Form");
    }

    private void setSedangMenyimpan(boolean loading) {
        sedangMenyimpan = loading;
        btnReset.setEnabled(!loading);
        btnSimpan.setEnabled(!loading && idSesiSedangDiedit == 0);
        btnUpdate.setEnabled(!loading && idSesiSedangDiedit > 0);
    }

    private void validasiSemua(boolean showErr) {
        validasiTeks(txtMataKuliah, lblInfoMataKuliah, lblCountMataKuliah, "Mata Kuliah", 100, true, showErr);
        validasiTeks(txtTopik, lblInfoTopik, lblCountTopik, "Topik Belajar", 150, true, showErr);
        validasiTanggal(showErr);
        validasiWaktu(showErr);
        validasiDurasi(showErr);
        validasiCatatan();
    }

    public void tampilkanStatus(String type, String pesan) {
        Runnable r = () -> statusBanner.showMessage(type, pesan);
        if (SwingUtilities.isEventDispatchThread()) r.run(); else SwingUtilities.invokeLater(r);
    }

    public void muatDataUntukEdit(SesiBelajar sesi) {
        if (sesi == null) return;
        SwingUtilities.invokeLater(() -> {
            sedangReset = true;
            try {
                Arrays.fill(sentuh, false);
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
                sedangReset = false;
            }
            validasiSemua(false);
            perbaruiHintCatatan();
            perbaruiHighlightPreset();
            perbaruiPratinjau();
            badgeMode.setText("EDIT SESI #" + idSesiSedangDiedit);
            badgeMode.setBadgeColors(StudyMateTheme.WARNING_SOFT, StudyMateTheme.WARNING_TEXT);
            btnSimpan.setEnabled(false);
            btnUpdate.setEnabled(true);
            btnReset.setText("Batal Edit");
            tampilkanStatus(StudyMateTheme.BannerType.WARNING,
                    "Mode Edit #" + idSesiSedangDiedit + " (" + sesi.getMataKuliah() + ") — ubah data lalu klik 'Simpan Perubahan'.");
            txtMataKuliah.requestFocusInWindow();
        });
    }

    public void resetForm() {
        Runnable r = () -> {
            sedangReset = true;
            try {
                Arrays.fill(sentuh, false);
                txtMataKuliah.setText("");
                txtTopik.setText("");
                cmbJenisSesi.setSelectedIndex(0);
                txtTanggal.setText(LocalDate.now().toString());
                txtWaktuTenggat.setText(SesiBelajar.WAKTU_TENGGAT_DEFAULT.format(WaktuTenggatUtil.FORMAT_JAM_MENIT));
                txtDurasi.setText("60");
                txtCatatanKhusus.setText("");
                cmbStatus.setSelectedIndex(0);
            } finally {
                sedangReset = false;
            }
            validasiSemua(false);
            perbaruiHintCatatan();
            perbaruiHighlightPreset();
            perbaruiPratinjau();
            aturModeTambah();
        };
        if (SwingUtilities.isEventDispatchThread()) r.run(); else SwingUtilities.invokeLater(r);
    }

    private boolean gagal(JComponent fokus, String pesan) {
        if (fokus != null) fokus.requestFocusInWindow();
        tampilkanStatus(StudyMateTheme.BannerType.ERROR, pesan);
        return true;
    }

    private void prosesSimpan(String mode) {
        if (sedangMenyimpan) return;
        if (SimpanSesiRunnable.ModeAksi.UPDATE.equals(mode) && idSesiSedangDiedit <= 0) {
            tampilkanStatus(StudyMateTheme.BannerType.WARNING, "Pilih sesi di halaman Riwayat lalu klik 'Edit Terpilih'.");
            return;
        }
        Arrays.fill(sentuh, true);
        String jenisSesi = (String) cmbJenisSesi.getSelectedItem();
        if (!validasiTeks(txtMataKuliah, lblInfoMataKuliah, lblCountMataKuliah, "Mata Kuliah", 100, true, true) && gagal(txtMataKuliah, "Periksa kembali field Mata Kuliah.")) return;
        if (!validasiTeks(txtTopik, lblInfoTopik, lblCountTopik, "Topik Belajar", 150, true, true) && gagal(txtTopik, "Periksa kembali field Topik Belajar.")) return;
        if (!JenisSesi.isValidKode(jenisSesi) && gagal(cmbJenisSesi, "Jenis Sesi tidak valid.")) return;
        if (!validasiTanggal(true) && gagal(txtTanggal, "Format tanggal tidak valid (gunakan YYYY-MM-DD).")) return;
        if (!validasiWaktu(true) && gagal(txtWaktuTenggat, "Format waktu tenggat tidak valid (gunakan HH:mm).")) return;
        if (!validasiDurasi(true) && gagal(txtDurasi, "Durasi harus angka bulat antara 1 hingga 1440 menit.")) return;
        if (!validasiCatatan() && gagal(txtCatatanKhusus, "Catatan Khusus maksimal 150 karakter.")) return;

        SesiBelajar sesi = JenisSesi.buatObjekSesi(
                idSesiSedangDiedit,
                txtMataKuliah.getText().trim(),
                txtTopik.getText().trim(),
                JenisSesi.fromKodeStrict(jenisSesi).getKode(),
                LocalDate.parse(txtTanggal.getText().trim()),
                WaktuTenggatUtil.parseWaktuTenggatStrict(txtWaktuTenggat.getText().trim()),
                Integer.parseInt(txtDurasi.getText().trim()),
                txtCatatanKhusus.getText().trim(),
                (String) cmbStatus.getSelectedItem()
        );

        setSedangMenyimpan(true);
        tampilkanStatus(StudyMateTheme.BannerType.INFO,
                SimpanSesiRunnable.ModeAksi.TAMBAH.equals(mode)
                        ? "Menyimpan sesi belajar baru ke database..."
                        : "Menyimpan perubahan sesi #" + idSesiSedangDiedit + "...");

        new Thread(new SimpanSesiRunnable(
                jadwalDAO, mode, sesi,
                pesan -> SwingUtilities.invokeLater(() -> {
                    setSedangMenyimpan(false);
                    resetForm();
                    tampilkanStatus(StudyMateTheme.BannerType.SUCCESS, pesan + " Seluruh halaman telah disinkronkan.");
                    if (listener != null) listener.onSimpanSukses(pesan);
                }),
                err -> SwingUtilities.invokeLater(() -> {
                    setSedangMenyimpan(false);
                    tampilkanStatus(StudyMateTheme.BannerType.ERROR, err);
                })
        )).start();
    }
}
