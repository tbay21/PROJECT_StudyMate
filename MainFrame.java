import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import javax.swing.*;


// Jendela utama aplikasi StudyMate dengan navigasi sidebar modern, CardLayout multi-halaman, dan sinkronisasi penuh
public class MainFrame extends JFrame {

    // Konstanta kunci halaman CardLayout
    public static final String HALAMAN_FORM = "FORM_SESI";
    public static final String HALAMAN_PROGRES = "PANTAU_PROGRES";
    public static final String HALAMAN_DURASI = "PANTAU_LAMA_BELAJAR";
    public static final String HALAMAN_RIWAYAT = "RIWAYAT";

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JadwalDAO jadwalDAO; // Instance DAO tunggal untuk dipakai bersama

    private CardLayout cardLayout; // Pengelola perpindahan antar-halaman
    private JPanel panelHalaman; // Wadah seluruh halaman CardLayout

    private PanelFormSesi panelForm; // Halaman Form Sesi Belajar
    private PanelPantauProgres panelProgres; // Halaman Pantau Progres (dengan Swing Timer realtime)
    private PanelPantauLamaBelajar panelLamaBelajar; // Halaman Pantau Lama Belajar
    private PanelJadwal panelJadwal; // Halaman Riwayat

    // Komponen navigasi dan header dinamis
    private final Map<String, NavSidebarButton> tombolNavigasi = new LinkedHashMap<>();
    private JLabel lblJudulHalaman;
    private JLabel lblSubjudulHalaman;
    private JLabel lblSinkronisasi;

    private StudyMateTheme.ModernButton btnTambahCepat;
    private StudyMateTheme.ModernButton btnKeProgres;
    private StudyMateTheme.ModernButton btnKeRiwayat;
    private StudyMateTheme.ModernButton btnSegarkan;

    private String halamanAktif = HALAMAN_FORM;

    // Penomoran request agar respons thread lama tidak menimpa data terbaru saat berpindah halaman cepat
    private final AtomicInteger seqRiwayat = new AtomicInteger(0);
    private final AtomicInteger seqProgres = new AtomicInteger(0);
    private final AtomicInteger seqDurasi = new AtomicInteger(0);

    // Constructor jendela utama StudyMate
    public MainFrame() {
        super("StudyMate — Penjadwalan & Pemantauan Progres Belajar");
        this.jadwalDAO = new JadwalDAO();
        initFrame();
        tampilkanHalaman(HALAMAN_FORM);
    }

    // Mengatur properti jendela, sidebar navigasi, header dinamis, panel CardLayout, dan pembersihan resource
    private void initFrame() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 790);
        setMinimumSize(new Dimension(1060, 660));
        setLocationRelativeTo(null);

        // Pastikan Swing Timer di Pantau Progres dihentikan & dibersihkan saat jendela ditutup (anti memory leak)
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (panelProgres != null) {
                    panelProgres.bersihkanSumberDaya();
                }
            }

            @Override
            public void windowClosed(WindowEvent e) {
                if (panelProgres != null) {
                    panelProgres.bersihkanSumberDaya();
                }
            }
        });

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(StudyMateTheme.BG_CANVAS);

        // Inisialisasi seluruh halaman yang akan dimasukkan ke CardLayout
        panelForm = new PanelFormSesi(jadwalDAO, pesan -> {
            sinkronkanSemuaHalaman("Tersimpan pukul " + LocalTime.now().format(FORMAT_JAM));
        });

        panelProgres = new PanelPantauProgres(jadwalDAO, () -> {
            sinkronkanSemuaHalaman("Progres diperbarui pukul " + LocalTime.now().format(FORMAT_JAM));
        });

        panelLamaBelajar = new PanelPantauLamaBelajar();

        panelJadwal = new PanelJadwal(jadwalDAO, new PanelJadwal.ListenerPanelJadwal() {
            @Override
            public void onMintaMuatUlang(String filterJenis, String filterStatus, String keyword) {
                muatJadwal(filterJenis, filterStatus, keyword);
            }

            @Override
            public void onPilihEditSesi(SesiBelajar sesi) {
                tampilkanHalaman(HALAMAN_FORM);
                panelForm.muatDataUntukEdit(sesi);
            }

            @Override
            public void onAksiSelesai(String pesan) {
                sinkronkanSemuaHalaman("Diperbarui pukul " + LocalTime.now().format(FORMAT_JAM));
            }
        });

        // Membangun CardLayout container
        cardLayout = new CardLayout();
        panelHalaman = new JPanel(cardLayout);
        panelHalaman.setBackground(StudyMateTheme.BG_CANVAS);
        panelHalaman.add(panelForm, HALAMAN_FORM);
        panelHalaman.add(panelProgres, HALAMAN_PROGRES);
        panelHalaman.add(panelLamaBelajar, HALAMAN_DURASI);
        panelHalaman.add(panelJadwal, HALAMAN_RIWAYAT);

        // Sisi kanan: header atas + isi halaman CardLayout
        JPanel areaUtama = new JPanel(new BorderLayout());
        areaUtama.setBackground(StudyMateTheme.BG_CANVAS);
        areaUtama.add(buatTopHeader(), BorderLayout.NORTH);
        areaUtama.add(panelHalaman, BorderLayout.CENTER);

        root.add(buatSidebar(), BorderLayout.WEST);
        root.add(areaUtama, BorderLayout.CENTER);

        setContentPane(root);
    }

    @Override
    public void dispose() {
        if (panelProgres != null) {
            panelProgres.bersihkanSumberDaya();
        }
        super.dispose();
    }

    // Membangun panel navigasi sidebar utama di sisi kiri
    private JPanel buatSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(258, 0));
        sidebar.setBackground(StudyMateTheme.SIDEBAR_BG);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, StudyMateTheme.SIDEBAR_DIVIDER));

        // Header brand StudyMate
        JPanel brandPanel = new JPanel(new BorderLayout(12, 0));
        brandPanel.setOpaque(false);
        brandPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, StudyMateTheme.SIDEBAR_DIVIDER),
                BorderFactory.createEmptyBorder(18, 16, 16, 16)
        ));

        JLabel lblLogo = new JLabel(new StudyMateTheme.VectorIcon(StudyMateTheme.NavIconType.LOGO, 36, Color.WHITE));
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));

        JLabel lblBrand = new JLabel("StudyMate");
        lblBrand.setFont(StudyMateTheme.FONT_BRAND);
        lblBrand.setForeground(Color.WHITE);

        JLabel lblTagline = new JLabel("Planner & Realtime Tracker");
        lblTagline.setFont(StudyMateTheme.FONT_CAPTION);
        lblTagline.setForeground(StudyMateTheme.SIDEBAR_MUTED);

        brandText.add(lblBrand);
        brandText.add(Box.createVerticalStrut(2));
        brandText.add(lblTagline);

        brandPanel.add(lblLogo, BorderLayout.WEST);
        brandPanel.add(brandText, BorderLayout.CENTER);

        // Menu navigasi halaman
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
        navList.add(Box.createVerticalStrut(6));
        tambahTombolNav(navList, HALAMAN_PROGRES, "Pantau Progres", StudyMateTheme.NavIconType.PROGRES);
        navList.add(Box.createVerticalStrut(6));
        tambahTombolNav(navList, HALAMAN_DURASI, "Pantau Lama Belajar", StudyMateTheme.NavIconType.DURASI);
        navList.add(Box.createVerticalStrut(6));
        tambahTombolNav(navList, HALAMAN_RIWAYAT, "Riwayat", StudyMateTheme.NavIconType.RIWAYAT);
        navList.add(Box.createVerticalGlue());

        // Footer sidebar berisi informasi sinkronisasi database
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudyMateTheme.SIDEBAR_DIVIDER),
                BorderFactory.createEmptyBorder(14, 18, 16, 18)
        ));

        JLabel lblStatusTitle = new JLabel("STATUS SINKRONISASI");
        lblStatusTitle.setFont(StudyMateTheme.FONT_BADGE);
        lblStatusTitle.setForeground(StudyMateTheme.SIDEBAR_MUTED);
        lblStatusTitle.setAlignmentX(LEFT_ALIGNMENT);

        lblSinkronisasi = new JLabel("Siap menyinkronkan database");
        lblSinkronisasi.setFont(StudyMateTheme.FONT_CAPTION);
        lblSinkronisasi.setForeground(StudyMateTheme.SIDEBAR_TEXT);
        lblSinkronisasi.setAlignmentX(LEFT_ALIGNMENT);

        footer.add(lblStatusTitle);
        footer.add(Box.createVerticalStrut(4));
        footer.add(lblSinkronisasi);

        sidebar.add(brandPanel, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private void tambahTombolNav(JPanel container, String cardKey, String label, StudyMateTheme.NavIconType iconType) {
        NavSidebarButton btn = new NavSidebarButton(label, iconType);
        btn.setAlignmentX(LEFT_ALIGNMENT);
        btn.addActionListener(e -> tampilkanHalaman(cardKey));
        tombolNavigasi.put(cardKey, btn);
        container.add(btn);
    }

    // Membangun bar header atas dengan judul halaman dinamis dan tombol aksi cepat
    private JPanel buatTopHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(StudyMateTheme.BG_SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, StudyMateTheme.BORDER_SOFT),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)
        ));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        lblJudulHalaman = new JLabel("Form Sesi Belajar");
        lblJudulHalaman.setFont(StudyMateTheme.FONT_PAGE_TITLE);
        lblJudulHalaman.setForeground(StudyMateTheme.TEXT_PRIMARY);

        lblSubjudulHalaman = new JLabel("Catat rencana atau sesi belajar baru secara terstruktur.");
        lblSubjudulHalaman.setFont(StudyMateTheme.FONT_CAPTION);
        lblSubjudulHalaman.setForeground(StudyMateTheme.TEXT_MUTED);

        titleBox.add(lblJudulHalaman);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(lblSubjudulHalaman);

        JPanel actionsBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionsBox.setOpaque(false);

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
            panelForm.tampilkanStatus(
                    StudyMateTheme.BannerType.INFO,
                    "Isi formulir di bawah lalu klik 'Tambah Sesi' untuk menyimpan jadwal belajar ke database."
            );
            tampilkanHalaman(HALAMAN_FORM);
        });

        actionsBox.add(btnKeProgres);
        actionsBox.add(btnKeRiwayat);
        actionsBox.add(btnSegarkan);
        actionsBox.add(btnTambahCepat);

        header.add(titleBox, BorderLayout.CENTER);
        header.add(actionsBox, BorderLayout.EAST);
        return header;
    }

    // Menyinkronkan seluruh halaman (Pantau Progres, Pantau Lama Belajar, & Riwayat) ketika data berubah
    private void sinkronkanSemuaHalaman(String infoStatus) {
        perbaruiInfoSinkronisasi(infoStatus);
        muatDataPantauProgres();
        muatDataPantauLamaBelajar();
        panelJadwal.mintaMuatData();
    }

    // Berpindah halaman CardLayout secara aman di EDT, mengelola timer realtime, dan menyinkronkan DB otomatis
    public void tampilkanHalaman(String namaHalaman) {
        Runnable switchTask = () -> {
            this.halamanAktif = namaHalaman;
            cardLayout.show(panelHalaman, namaHalaman);

            // Hentikan timer realtime saat meninggalkan Pantau Progres; aktifkan kembali saat membuka Pantau Progres
            panelProgres.setHalamanAktif(HALAMAN_PROGRES.equals(namaHalaman));

            // Perbarui status tombol aktif di sidebar
            for (Map.Entry<String, NavSidebarButton> entry : tombolNavigasi.entrySet()) {
                entry.getValue().setActive(entry.getKey().equals(namaHalaman));
            }

            // Perbarui judul, subjudul, dan tombol aksi header sesuai halaman aktif
            switch (namaHalaman) {
                case HALAMAN_PROGRES:
                    lblJudulHalaman.setText("Pantau Progres");
                    lblSubjudulHalaman.setText("Progres penyelesaian per mata kuliah, rekap jenis sesi, serta timer realtime countdown & overtime.");
                    btnKeProgres.setVisible(false);
                    btnKeRiwayat.setVisible(false);
                    btnSegarkan.setVisible(true);
                    btnTambahCepat.setVisible(true);
                    break;
                case HALAMAN_DURASI:
                    lblJudulHalaman.setText("Pantau Lama Belajar");
                    lblSubjudulHalaman.setText("Akumulasi durasi belajar dalam menit dan jam berdasarkan mata kuliah, jenis sesi, dan status.");
                    btnKeProgres.setVisible(false);
                    btnKeRiwayat.setVisible(false);
                    btnSegarkan.setVisible(true);
                    btnTambahCepat.setVisible(true);
                    break;
                case HALAMAN_RIWAYAT:
                    lblJudulHalaman.setText("Riwayat Sesi Belajar");
                    lblSubjudulHalaman.setText("Kelola, saring, ubah status, edit, dan hapus seluruh daftar sesi belajar Anda.");
                    btnKeProgres.setVisible(false);
                    btnKeRiwayat.setVisible(false);
                    btnSegarkan.setVisible(true);
                    btnTambahCepat.setVisible(true);
                    break;
                case HALAMAN_FORM:
                default:
                    lblJudulHalaman.setText("Form Sesi Belajar");
                    lblSubjudulHalaman.setText("Rencanakan sesi belajar, tugas, atau quiz baru dengan pratinjau langsung sebelum disimpan.");
                    btnKeProgres.setVisible(true);
                    btnKeRiwayat.setVisible(true);
                    btnSegarkan.setVisible(false);
                    btnTambahCepat.setVisible(false);
                    break;
            }

            panelHalaman.revalidate();
            panelHalaman.repaint();

            // Sinkronkan data terbaru dari database setiap kali berpindah ke halaman pantau atau riwayat
            if (HALAMAN_PROGRES.equals(namaHalaman)) {
                muatDataPantauProgres();
            } else if (HALAMAN_DURASI.equals(namaHalaman)) {
                muatDataPantauLamaBelajar();
            } else if (HALAMAN_RIWAYAT.equals(namaHalaman)) {
                panelJadwal.mintaMuatData();
            }
        };

        if (SwingUtilities.isEventDispatchThread()) {
            switchTask.run();
        } else {
            SwingUtilities.invokeLater(switchTask);
        }
    }

    // Menyegarkan data dari database sesuai halaman yang sedang aktif
    private void segarkanHalamanAktif() {
        if (HALAMAN_PROGRES.equals(halamanAktif)) {
            muatDataPantauProgres();
        } else if (HALAMAN_DURASI.equals(halamanAktif)) {
            muatDataPantauLamaBelajar();
        } else if (HALAMAN_RIWAYAT.equals(halamanAktif)) {
            panelJadwal.mintaMuatData();
        }
    }

    private void perbaruiInfoSinkronisasi(String teks) {
        SwingUtilities.invokeLater(() -> {
            lblSinkronisasi.setText(teks);
            lblSinkronisasi.revalidate();
            lblSinkronisasi.repaint();
        });
    }

    // Menjalankan MuatJadwalThread untuk halaman Riwayat (mempertahankan signature method lama)
    public void muatJadwal(String filterJenis, String filterStatus, String keyword) {
        final int token = seqRiwayat.incrementAndGet();
        perbaruiInfoSinkronisasi("Memuat data Riwayat...");

        MuatJadwalThread thread = new MuatJadwalThread(
                jadwalDAO,
                filterJenis,
                filterStatus,
                keyword,
                daftarSesi -> {
                    if (token != seqRiwayat.get()) {
                        return;
                    }
                    panelJadwal.tampilkanDaftarSesi(daftarSesi);
                    perbaruiInfoSinkronisasi("Sinkronisasi: " + LocalTime.now().format(FORMAT_JAM));
                },
                pesanError -> {
                    if (token != seqRiwayat.get()) {
                        return;
                    }
                    panelJadwal.tampilkanError(pesanError);
                    perbaruiInfoSinkronisasi("Gagal sinkronisasi DB");
                }
        );
        thread.start();
    }

    // Menjalankan MuatJadwalThread untuk menyinkronkan halaman Pantau Progres dari database
    public void muatDataPantauProgres() {
        final int token = seqProgres.incrementAndGet();
        panelProgres.tampilkanSedangMemuat();
        perbaruiInfoSinkronisasi("Memuat data Progres...");

        MuatJadwalThread thread = new MuatJadwalThread(
                jadwalDAO,
                "SEMUA",
                "SEMUA",
                "",
                daftarSesi -> {
                    if (token != seqProgres.get()) {
                        return;
                    }
                    panelProgres.tampilkanDataProgres(daftarSesi);
                    perbaruiInfoSinkronisasi("Sinkronisasi: " + LocalTime.now().format(FORMAT_JAM));
                },
                pesanError -> {
                    if (token != seqProgres.get()) {
                        return;
                    }
                    panelProgres.tampilkanError(pesanError);
                    perbaruiInfoSinkronisasi("Gagal sinkronisasi DB");
                }
        );
        thread.start();
    }

    // Menjalankan MuatJadwalThread untuk menyinkronkan halaman Pantau Lama Belajar dari database
    public void muatDataPantauLamaBelajar() {
        final int token = seqDurasi.incrementAndGet();
        panelLamaBelajar.tampilkanSedangMemuat();
        perbaruiInfoSinkronisasi("Memuat data Durasi...");

        MuatJadwalThread thread = new MuatJadwalThread(
                jadwalDAO,
                "SEMUA",
                "SEMUA",
                "",
                daftarSesi -> {
                    if (token != seqDurasi.get()) {
                        return;
                    }
                    panelLamaBelajar.tampilkanDataDurasi(daftarSesi);
                    perbaruiInfoSinkronisasi("Sinkronisasi: " + LocalTime.now().format(FORMAT_JAM));
                },
                pesanError -> {
                    if (token != seqDurasi.get()) {
                        return;
                    }
                    panelLamaBelajar.tampilkanError(pesanError);
                    perbaruiInfoSinkronisasi("Gagal sinkronisasi DB");
                }
        );
        thread.start();
    }

    // Tombol navigasi sidebar khusus dengan indikator aktif di sisi kiri dan ikon vektor
    private static class NavSidebarButton extends JButton {
        private final StudyMateTheme.NavIconType iconType;
        private boolean active = false;
        private boolean hovered = false;

        NavSidebarButton(String text, StudyMateTheme.NavIconType iconType) {
            super(text);
            this.iconType = iconType;
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(StudyMateTheme.FONT_BODY);
            setForeground(StudyMateTheme.SIDEBAR_TEXT);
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
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            perbaruiStyle();
            revalidate();
            repaint();
        }

        private void perbaruiStyle() {
            Color iconColor = active ? Color.WHITE : StudyMateTheme.SIDEBAR_MUTED;
            setIcon(new StudyMateTheme.VectorIcon(iconType, 18, iconColor));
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
