import java.awt.*;
import java.awt.event.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import javax.swing.*;

// Jendela utama StudyMate dengan sidebar navigasi, CardLayout multi-halaman, dan sinkronisasi database
public class MainFrame extends JFrame {

    public static final String HALAMAN_FORM = "FORM_SESI";
    public static final String HALAMAN_PROGRES = "PANTAU_PROGRES";
    public static final String HALAMAN_DURASI = "PANTAU_LAMA_BELAJAR";
    public static final String HALAMAN_RIWAYAT = "RIWAYAT";

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JadwalDAO jadwalDAO;
    private CardLayout cardLayout;
    private JPanel panelHalaman;

    private PanelFormSesi panelForm;
    private PanelPantauProgres panelProgres;
    private PanelPantauLamaBelajar panelLamaBelajar;
    private PanelJadwal panelJadwal;

    private final Map<String, NavSidebarButton> tombolNavigasi = new LinkedHashMap<>();
    private JLabel lblJudulHalaman, lblSubjudulHalaman, lblSinkronisasi;
    private StudyMateTheme.ModernButton btnTambahCepat, btnKeProgres, btnKeRiwayat, btnSegarkan;
    private String halamanAktif = HALAMAN_FORM;

    private final AtomicInteger seqRiwayat = new AtomicInteger(0);
    private final AtomicInteger seqProgres = new AtomicInteger(0);
    private final AtomicInteger seqDurasi = new AtomicInteger(0);

    public MainFrame() {
        super("StudyMate — Penjadwalan & Pemantauan Progres Belajar");
        this.jadwalDAO = new JadwalDAO();
        initFrame();
        tampilkanHalaman(HALAMAN_FORM);
    }

    private void initFrame() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 790);
        setMinimumSize(new Dimension(1060, 660));
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { if (panelProgres != null) panelProgres.bersihkanSumberDaya(); }
            @Override public void windowClosed(WindowEvent e) { if (panelProgres != null) panelProgres.bersihkanSumberDaya(); }
        });

        panelForm = new PanelFormSesi(jadwalDAO, pesan ->
                sinkronkanSemuaHalaman("Tersimpan pukul " + LocalTime.now().format(FORMAT_JAM)));
        panelProgres = new PanelPantauProgres(jadwalDAO, () ->
                sinkronkanSemuaHalaman("Progres diperbarui pukul " + LocalTime.now().format(FORMAT_JAM)));
        panelLamaBelajar = new PanelPantauLamaBelajar();
        panelLamaBelajar.setAksiSegarkan(this::muatDataPantauLamaBelajar);
        panelJadwal = new PanelJadwal(jadwalDAO, new PanelJadwal.ListenerPanelJadwal() {
            @Override public void onMintaMuatUlang(String fJenis, String fStatus, String kw) { muatJadwal(fJenis, fStatus, kw); }
            @Override public void onPilihEditSesi(SesiBelajar sesi) { tampilkanHalaman(HALAMAN_FORM); panelForm.muatDataUntukEdit(sesi); }
            @Override public void onAksiSelesai(String pesan) { sinkronkanSemuaHalaman("Diperbarui pukul " + LocalTime.now().format(FORMAT_JAM)); }
        });

        cardLayout = new CardLayout();
        panelHalaman = new JPanel(cardLayout);
        panelHalaman.setBackground(StudyMateTheme.BG_CANVAS);
        panelHalaman.add(panelForm, HALAMAN_FORM);
        panelHalaman.add(panelProgres, HALAMAN_PROGRES);
        panelHalaman.add(panelLamaBelajar, HALAMAN_DURASI);
        panelHalaman.add(panelJadwal, HALAMAN_RIWAYAT);

        JPanel areaUtama = new JPanel(new BorderLayout());
        areaUtama.setBackground(StudyMateTheme.BG_CANVAS);
        areaUtama.add(buatTopHeader(), BorderLayout.NORTH);
        areaUtama.add(panelHalaman, BorderLayout.CENTER);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(StudyMateTheme.BG_CANVAS);
        root.add(buatSidebar(), BorderLayout.WEST);
        root.add(areaUtama, BorderLayout.CENTER);
        setContentPane(root);
    }

    @Override
    public void dispose() {
        if (panelProgres != null) panelProgres.bersihkanSumberDaya();
        super.dispose();
    }

    private JPanel buatSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(258, 0));
        sidebar.setBackground(StudyMateTheme.SIDEBAR_BG);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, StudyMateTheme.SIDEBAR_DIVIDER));

        // Brand
        JPanel brandPanel = new JPanel(new BorderLayout(12, 0));
        brandPanel.setOpaque(false);
        brandPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, StudyMateTheme.SIDEBAR_DIVIDER),
                BorderFactory.createEmptyBorder(18, 16, 16, 16)));
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel lblBrand = new JLabel("StudyMate");
        lblBrand.setFont(StudyMateTheme.FONT_BRAND);
        lblBrand.setForeground(Color.WHITE);
        JLabel lblTag = new JLabel("Planner & Realtime Tracker");
        lblTag.setFont(StudyMateTheme.FONT_CAPTION);
        lblTag.setForeground(StudyMateTheme.SIDEBAR_MUTED);
        brandText.add(lblBrand); brandText.add(Box.createVerticalStrut(2)); brandText.add(lblTag);
        brandPanel.add(new JLabel(new StudyMateTheme.VectorIcon(StudyMateTheme.NavIconType.LOGO, 36, Color.WHITE)), BorderLayout.WEST);
        brandPanel.add(brandText, BorderLayout.CENTER);

        // Menu navigasi
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));
        JLabel lblMenu = new JLabel("MENU UTAMA");
        lblMenu.setFont(StudyMateTheme.FONT_BADGE);
        lblMenu.setForeground(StudyMateTheme.SIDEBAR_MUTED);
        lblMenu.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        lblMenu.setAlignmentX(LEFT_ALIGNMENT);
        navList.add(lblMenu);

        tambahTombolNav(navList, HALAMAN_FORM, "Form Sesi Belajar", StudyMateTheme.NavIconType.FORM);
        tambahTombolNav(navList, HALAMAN_PROGRES, "Pantau Progres", StudyMateTheme.NavIconType.PROGRES);
        tambahTombolNav(navList, HALAMAN_DURASI, "Pantau Lama Belajar", StudyMateTheme.NavIconType.DURASI);
        tambahTombolNav(navList, HALAMAN_RIWAYAT, "Riwayat", StudyMateTheme.NavIconType.RIWAYAT);
        navList.add(Box.createVerticalGlue());

        // Footer status sinkronisasi
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudyMateTheme.SIDEBAR_DIVIDER),
                BorderFactory.createEmptyBorder(14, 18, 16, 18)));
        JLabel lblSt = new JLabel("STATUS SINKRONISASI");
        lblSt.setFont(StudyMateTheme.FONT_BADGE);
        lblSt.setForeground(StudyMateTheme.SIDEBAR_MUTED);
        lblSt.setAlignmentX(LEFT_ALIGNMENT);
        lblSinkronisasi = new JLabel("Siap menyinkronkan database");
        lblSinkronisasi.setFont(StudyMateTheme.FONT_CAPTION);
        lblSinkronisasi.setForeground(StudyMateTheme.SIDEBAR_TEXT);
        lblSinkronisasi.setAlignmentX(LEFT_ALIGNMENT);
        footer.add(lblSt); footer.add(Box.createVerticalStrut(4)); footer.add(lblSinkronisasi);

        sidebar.add(brandPanel, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private void tambahTombolNav(JPanel container, String key, String label, String iconType) {
        NavSidebarButton btn = new NavSidebarButton(label, iconType);
        btn.setAlignmentX(LEFT_ALIGNMENT);
        btn.addActionListener(e -> tampilkanHalaman(key));
        tombolNavigasi.put(key, btn);
        container.add(btn);
        container.add(Box.createVerticalStrut(6));
    }

    private JPanel buatTopHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(StudyMateTheme.BG_SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, StudyMateTheme.BORDER_SOFT),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        lblJudulHalaman = new JLabel("Form Sesi Belajar");
        lblJudulHalaman.setFont(StudyMateTheme.FONT_PAGE_TITLE);
        lblJudulHalaman.setForeground(StudyMateTheme.TEXT_PRIMARY);
        lblSubjudulHalaman = new JLabel("Catat rencana atau sesi belajar baru secara terstruktur.");
        lblSubjudulHalaman.setFont(StudyMateTheme.FONT_CAPTION);
        lblSubjudulHalaman.setForeground(StudyMateTheme.TEXT_MUTED);
        titleBox.add(lblJudulHalaman); titleBox.add(Box.createVerticalStrut(2)); titleBox.add(lblSubjudulHalaman);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        btnKeProgres = new StudyMateTheme.ModernButton("Pantau Progres", StudyMateTheme.ButtonVariant.SECONDARY);
        btnKeProgres.addActionListener(e -> tampilkanHalaman(HALAMAN_PROGRES));
        btnKeRiwayat = new StudyMateTheme.ModernButton("Lihat Riwayat", StudyMateTheme.ButtonVariant.SECONDARY);
        btnKeRiwayat.addActionListener(e -> tampilkanHalaman(HALAMAN_RIWAYAT));
        btnSegarkan = new StudyMateTheme.ModernButton("Segarkan", StudyMateTheme.ButtonVariant.SECONDARY);
        btnSegarkan.setIcon(new StudyMateTheme.VectorIcon(StudyMateTheme.NavIconType.REFRESH, 15, StudyMateTheme.TEXT_PRIMARY));
        btnSegarkan.setIconTextGap(8);
        btnSegarkan.addActionListener(e -> segarkanHalamanAktif());
        btnTambahCepat = new StudyMateTheme.ModernButton("+ Sesi Baru", StudyMateTheme.ButtonVariant.PRIMARY);
        btnTambahCepat.addActionListener(e -> {
            panelForm.resetForm();
            panelForm.tampilkanStatus(StudyMateTheme.BannerType.INFO, "Isi formulir di bawah lalu klik 'Tambah Sesi'.");
            tampilkanHalaman(HALAMAN_FORM);
        });
        actions.add(btnKeProgres); actions.add(btnKeRiwayat); actions.add(btnSegarkan); actions.add(btnTambahCepat);

        header.add(titleBox, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private void sinkronkanSemuaHalaman(String infoStatus) {
        perbaruiInfoSinkronisasi(infoStatus);
        muatDataPantauProgres();
        muatDataPantauLamaBelajar();
        panelJadwal.mintaMuatData();
    }

    public void tampilkanHalaman(String namaHalaman) {
        Runnable task = () -> {
            this.halamanAktif = namaHalaman;
            cardLayout.show(panelHalaman, namaHalaman);
            panelProgres.setHalamanAktif(HALAMAN_PROGRES.equals(namaHalaman));
            for (Map.Entry<String, NavSidebarButton> e : tombolNavigasi.entrySet()) {
                e.getValue().setActive(e.getKey().equals(namaHalaman));
            }
            boolean isForm = HALAMAN_FORM.equals(namaHalaman);
            btnKeProgres.setVisible(isForm);
            btnKeRiwayat.setVisible(isForm);
            btnSegarkan.setVisible(!isForm);
            btnTambahCepat.setVisible(!isForm);

            switch (namaHalaman) {
                case HALAMAN_PROGRES:
                    lblJudulHalaman.setText("Pantau Progres");
                    lblSubjudulHalaman.setText("Progres penyelesaian per mata kuliah, rekap jenis sesi, serta timer realtime countdown & overtime.");
                    muatDataPantauProgres();
                    break;
                case HALAMAN_DURASI:
                    lblJudulHalaman.setText("Pantau Lama Belajar");
                    lblSubjudulHalaman.setText("Akumulasi durasi belajar dalam menit dan jam berdasarkan mata kuliah, jenis sesi, dan status.");
                    muatDataPantauLamaBelajar();
                    break;
                case HALAMAN_RIWAYAT:
                    lblJudulHalaman.setText("Riwayat Sesi Belajar");
                    lblSubjudulHalaman.setText("Kelola, saring, ubah status, edit, dan hapus seluruh daftar sesi belajar Anda.");
                    panelJadwal.mintaMuatData();
                    break;
                default:
                    lblJudulHalaman.setText("Form Sesi Belajar");
                    lblSubjudulHalaman.setText("Rencanakan sesi belajar, tugas, atau quiz baru dengan pratinjau langsung sebelum disimpan.");
                    break;
            }
        };
        if (SwingUtilities.isEventDispatchThread()) task.run(); else SwingUtilities.invokeLater(task);
    }

    private void segarkanHalamanAktif() {
        if (HALAMAN_PROGRES.equals(halamanAktif)) muatDataPantauProgres();
        else if (HALAMAN_DURASI.equals(halamanAktif)) muatDataPantauLamaBelajar();
        else if (HALAMAN_RIWAYAT.equals(halamanAktif)) panelJadwal.mintaMuatData();
    }

    private void perbaruiInfoSinkronisasi(String teks) {
        SwingUtilities.invokeLater(() -> lblSinkronisasi.setText(teks));
    }

    private void jalankanMuat(AtomicInteger seq, String label, String fJenis, String fStatus, String kw,
                              Consumer<java.util.List<SesiBelajar>> onOk, Consumer<String> onErr) {
        final int token = seq.incrementAndGet();
        perbaruiInfoSinkronisasi("Memuat data " + label + "...");
        new MuatJadwalThread(jadwalDAO, fJenis, fStatus, kw,
                data -> {
                    if (token != seq.get()) return;
                    onOk.accept(data);
                    perbaruiInfoSinkronisasi("Sinkronisasi: " + LocalTime.now().format(FORMAT_JAM));
                },
                err -> {
                    if (token != seq.get()) return;
                    onErr.accept(err);
                    perbaruiInfoSinkronisasi("Gagal sinkronisasi DB");
                }
        ).start();
    }

    public void muatJadwal(String filterJenis, String filterStatus, String keyword) {
        jalankanMuat(seqRiwayat, "Riwayat", filterJenis, filterStatus, keyword,
                panelJadwal::tampilkanDaftarSesi, panelJadwal::tampilkanError);
    }

    public void muatDataPantauProgres() {
        panelProgres.tampilkanSedangMemuat();
        jalankanMuat(seqProgres, "Progres", "SEMUA", "SEMUA", "",
                panelProgres::tampilkanDataProgres, panelProgres::tampilkanError);
    }

    public void muatDataPantauLamaBelajar() {
        panelLamaBelajar.tampilkanSedangMemuat();
        jalankanMuat(seqDurasi, "Durasi", "SEMUA", "SEMUA", "",
                panelLamaBelajar::tampilkanDataDurasi, panelLamaBelajar::tampilkanError);
    }

    private static class NavSidebarButton extends JButton {
        private final String iconType;
        private boolean active = false, hovered = false;

        NavSidebarButton(String text, String iconType) {
            super(text);
            this.iconType = iconType;
            setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(12);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(10, 14, 10, 14));
            setPreferredSize(new Dimension(224, 44));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            perbaruiStyle();
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            perbaruiStyle();
            repaint();
        }

        private void perbaruiStyle() {
            setIcon(new StudyMateTheme.VectorIcon(iconType, 18, active ? Color.WHITE : StudyMateTheme.SIDEBAR_MUTED));
            setFont(active ? StudyMateTheme.FONT_BODY_BOLD : StudyMateTheme.FONT_BODY);
            setForeground(active ? Color.WHITE : StudyMateTheme.SIDEBAR_TEXT);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(StudyMateTheme.SIDEBAR_ACTIVE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(StudyMateTheme.SIDEBAR_ACCENT);
                g2.fillRoundRect(0, 8, 4, getHeight() - 16, 4, 4);
            } else if (hovered) {
                g2.setColor(StudyMateTheme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
