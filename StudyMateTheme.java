import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.*;


// Kelas utilitas tema dan komponen UI kustom modern untuk seluruh halaman aplikasi StudyMate
public final class StudyMateTheme {

    // Palet warna utama (clean light dashboard + sidebar slate gelap)
    public static final Color SIDEBAR_BG = new Color(30, 41, 59);           // Slate 800
    public static final Color SIDEBAR_HOVER = new Color(45, 59, 82);        // Slate 750
    public static final Color SIDEBAR_ACTIVE = new Color(51, 65, 85);       // Slate 700
    public static final Color SIDEBAR_DIVIDER = new Color(51, 65, 85);      // Slate 700
    public static final Color SIDEBAR_TEXT = new Color(226, 232, 240);      // Slate 200
    public static final Color SIDEBAR_MUTED = new Color(148, 163, 184);     // Slate 400
    public static final Color SIDEBAR_ACCENT = new Color(99, 102, 241);     // Indigo 500

    public static final Color BG_CANVAS = new Color(241, 245, 249);         // Slate 100
    public static final Color BG_SURFACE = Color.WHITE;                     // Putih kartu
    public static final Color BG_SUBTLE = new Color(248, 250, 252);         // Slate 50
    public static final Color BORDER_SOFT = new Color(226, 232, 240);       // Slate 200
    public static final Color BORDER_INPUT = new Color(203, 213, 225);      // Slate 300

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);         // Slate 900
    public static final Color TEXT_SECONDARY = new Color(71, 85, 105);      // Slate 600
    public static final Color TEXT_MUTED = new Color(100, 116, 139);        // Slate 500

    public static final Color PRIMARY = new Color(79, 70, 229);             // Indigo 600
    public static final Color PRIMARY_HOVER = new Color(67, 56, 202);       // Indigo 700
    public static final Color PRIMARY_SOFT = new Color(238, 242, 255);      // Indigo 50

    public static final Color SUCCESS = new Color(5, 150, 105);             // Emerald 600
    public static final Color SUCCESS_HOVER = new Color(4, 120, 87);        // Emerald 700
    public static final Color SUCCESS_SOFT = new Color(236, 253, 245);      // Emerald 50
    public static final Color SUCCESS_TEXT = new Color(6, 95, 70);          // Emerald 800

    public static final Color WARNING = new Color(217, 119, 6);             // Amber 600
    public static final Color WARNING_SOFT = new Color(255, 251, 235);      // Amber 50
    public static final Color WARNING_TEXT = new Color(146, 64, 14);        // Amber 800

    public static final Color DANGER = new Color(220, 38, 38);              // Red 600
    public static final Color DANGER_HOVER = new Color(185, 28, 28);        // Red 700
    public static final Color DANGER_SOFT = new Color(254, 242, 242);       // Red 50
    public static final Color DANGER_TEXT = new Color(153, 27, 27);         // Red 800

    public static final Color INFO = new Color(37, 99, 235);                // Blue 600
    public static final Color INFO_SOFT = new Color(239, 246, 255);         // Blue 50
    public static final Color INFO_TEXT = new Color(30, 64, 175);           // Blue 800

    public static final Color TEAL = new Color(13, 148, 136);               // Teal 600
    public static final Color TEAL_SOFT = new Color(240, 253, 250);         // Teal 50
    public static final Color TEAL_TEXT = new Color(17, 94, 89);            // Teal 800

    public static final Color PURPLE = new Color(124, 58, 237);             // Violet 600
    public static final Color PURPLE_SOFT = new Color(245, 243, 255);       // Violet 50
    public static final Color PURPLE_TEXT = new Color(91, 33, 182);         // Violet 800

    // Skala tipografi konsisten
    private static final String FONT_FAMILY = resolveFontFamily();
    public static final Font FONT_BRAND = new Font(FONT_FAMILY, Font.BOLD, 19);
    public static final Font FONT_PAGE_TITLE = new Font(FONT_FAMILY, Font.BOLD, 21);
    public static final Font FONT_SECTION_TITLE = new Font(FONT_FAMILY, Font.BOLD, 15);
    public static final Font FONT_METRIC_VALUE = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_LABEL = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font FONT_CAPTION = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_BADGE = new Font(FONT_FAMILY, Font.BOLD, 11);

    private StudyMateTheme() {
    }

    private static String resolveFontFamily() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return "Segoe UI";
        }
        return "SansSerif";
    }

    // Menerapkan Look and Feel sistem dan default tipografi global secara aman
    public static void applyGlobalLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Tetap lanjut menggunakan default Look and Feel jika gagal
        }
        UIManager.put("Label.font", FONT_BODY);
        UIManager.put("Button.font", FONT_BODY_BOLD);
        UIManager.put("TextField.font", FONT_BODY);
        UIManager.put("ComboBox.font", FONT_BODY);
        UIManager.put("Table.font", FONT_BODY);
        UIManager.put("TableHeader.font", FONT_LABEL);
        UIManager.put("OptionPane.messageFont", FONT_BODY);
        UIManager.put("OptionPane.buttonFont", FONT_BODY_BOLD);
        UIManager.put("ToolTip.font", FONT_CAPTION);
    }

    // Memformat durasi menit menjadi bentuk ramah dibaca (contoh: "1 jam 30 menit" / "45 menit")
    public static String formatDurasiJamMenit(int totalMenit) {
        if (totalMenit <= 0) {
            return "0 menit";
        }
        int jam = totalMenit / 60;
        int sisaMenit = totalMenit % 60;
        if (jam == 0) {
            return sisaMenit + " menit";
        }
        if (sisaMenit == 0) {
            return jam + " jam";
        }
        return jam + " jam " + sisaMenit + " menit";
    }

    // Memformat label jenis sesi agar lebih ramah dibaca di tampilan ringkasan
    public static String formatNamaJenisSesi(String jenis) {
        if (jenis == null) {
            return "-";
        }
        switch (jenis.toUpperCase()) {
            case "PRAKTIKUM":
                return "Praktikum";
            case "REVIEW_UJIAN":
                return "Review Ujian";
            case "TEORI":
                return "Teori";
            default:
                return jenis;
        }
    }

    // Menambahkan styling konsisten pada JTextField dengan highlight border saat fokus
    public static void styleTextField(JTextField field) {
        field.setFont(FONT_BODY);
        field.setForeground(TEXT_PRIMARY);
        field.setBackground(Color.WHITE);
        field.setCaretColor(PRIMARY);
        field.setPreferredSize(new Dimension(field.getPreferredSize().width, 36));
        setFieldNormalBorder(field);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                setFieldFocusBorder(field);
            }

            @Override
            public void focusLost(FocusEvent e) {
                setFieldNormalBorder(field);
            }
        });
    }

    public static void setFieldNormalBorder(JComponent comp) {
        comp.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_INPUT, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
    }

    public static void setFieldFocusBorder(JComponent comp) {
        comp.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMARY, 2, true),
                BorderFactory.createEmptyBorder(5, 9, 5, 9)
        ));
    }

    public static void setFieldErrorBorder(JComponent comp) {
        comp.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DANGER, 2, true),
                BorderFactory.createEmptyBorder(5, 9, 5, 9)
        ));
    }

    // Menambahkan styling konsisten pada JComboBox
    public static void styleComboBox(JComboBox<?> combo) {
        combo.setFont(FONT_BODY);
        combo.setForeground(TEXT_PRIMARY);
        combo.setBackground(Color.WHITE);
        combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, 36));
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    // Menambahkan styling modern pada JScrollPane agar border rapi dan scroll halus
    public static void styleScrollPane(JScrollPane scrollPane) {
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_SOFT, 1));
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(16);
    }

    // Menambahkan styling modern pada JScrollPane transparan (untuk scroll halaman/konten kartu)
    public static void stylePageScrollPane(JScrollPane scrollPane) {
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
    }

    // Menambahkan styling modern pada JTable beserta header dan zebra stripes
    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(Color.WHITE);
        table.setRowHeight(36);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER_SOFT);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(PRIMARY_SOFT);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_LABEL);
        header.setForeground(TEXT_SECONDARY);
        header.setBackground(BG_SUBTLE);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SOFT));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                lbl.setFont(FONT_LABEL);
                lbl.setForeground(TEXT_SECONDARY);
                lbl.setBackground(BG_SUBTLE);
                lbl.setOpaque(true);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SOFT),
                        BorderFactory.createEmptyBorder(0, 10, 0, 10)
                ));
                return lbl;
            }
        });

        DefaultTableCellRenderer defaultRenderer = new ZebraCellRenderer(SwingConstants.LEFT);
        table.setDefaultRenderer(Object.class, defaultRenderer);
    }

    // Renderer sel tabel dengan zebra stripe lembut dan padding horizontal rapi
    public static class ZebraCellRenderer extends DefaultTableCellRenderer {
        private final int alignment;

        public ZebraCellRenderer(int alignment) {
            this.alignment = alignment;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            lbl.setHorizontalAlignment(alignment);
            lbl.setFont(FONT_BODY);
            lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (isSelected) {
                lbl.setBackground(PRIMARY_SOFT);
                lbl.setForeground(TEXT_PRIMARY);
            } else {
                lbl.setBackground(row % 2 == 0 ? Color.WHITE : BG_SUBTLE);
                lbl.setForeground(TEXT_PRIMARY);
            }
            return lbl;
        }
    }

    // Renderer badge berwarna (pill) untuk kolom Jenis Sesi atau Status di JTable
    public static class BadgeCellRenderer extends DefaultTableCellRenderer {
        private final boolean modeStatus;

        public BadgeCellRenderer(boolean modeStatus) {
            this.modeStatus = modeStatus;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String teks = (value == null) ? "" : value.toString();
            Color bgBadge = BG_SUBTLE;
            Color fgBadge = TEXT_SECONDARY;
            String labelTampil = teks;

            if (modeStatus) {
                if ("SELESAI".equalsIgnoreCase(teks)) {
                    bgBadge = SUCCESS_SOFT;
                    fgBadge = SUCCESS_TEXT;
                    labelTampil = "SELESAI";
                } else if (teks.toUpperCase().contains("TERLAMBAT")) {
                    bgBadge = DANGER_SOFT;
                    fgBadge = DANGER_TEXT;
                    labelTampil = "TERLAMBAT";
                } else {
                    bgBadge = WARNING_SOFT;
                    fgBadge = WARNING_TEXT;
                    labelTampil = "BELUM";
                }
            } else {
                if ("PRAKTIKUM".equalsIgnoreCase(teks)) {
                    bgBadge = TEAL_SOFT;
                    fgBadge = TEAL_TEXT;
                    labelTampil = "PRAKTIKUM";
                } else if ("REVIEW_UJIAN".equalsIgnoreCase(teks)) {
                    bgBadge = PURPLE_SOFT;
                    fgBadge = PURPLE_TEXT;
                    labelTampil = "REVIEW UJIAN";
                } else {
                    bgBadge = INFO_SOFT;
                    fgBadge = INFO_TEXT;
                    labelTampil = "TEORI";
                }
            }

            JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 6));
            wrapper.setOpaque(true);
            wrapper.setBackground(isSelected ? PRIMARY_SOFT : (row % 2 == 0 ? Color.WHITE : BG_SUBTLE));
            wrapper.add(new PillBadge(labelTampil, bgBadge, fgBadge));
            return wrapper;
        }
    }

    // Komponen label pill kecil dengan sudut membulat
    public static class PillBadge extends JLabel {
        private Color pillBg;

        public PillBadge(String text, Color bg, Color fg) {
            super(text, SwingConstants.CENTER);
            this.pillBg = bg;
            setFont(FONT_BADGE);
            setForeground(fg);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        }

        public void setBadgeColors(Color bg, Color fg) {
            this.pillBg = bg;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(pillBg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Panel scrollable agar lebar konten selalu mengikuti viewport JScrollPane (mencegah scroll horizontal berlebih)
    public static class ScrollablePanel extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 60;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    // Panel kartu dengan sudut membulat dan border tipis modern
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private Color borderColor;

        public RoundedPanel() {
            this(12, BG_SURFACE, BORDER_SOFT);
        }

        public RoundedPanel(int radius, Color bg, Color borderColor) {
            this.radius = radius;
            this.borderColor = borderColor;
            setBackground(bg);
            setOpaque(false);
        }

        public void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Variasi tombol modern
    public enum ButtonVariant {
        PRIMARY,
        SECONDARY,
        SUCCESS,
        DANGER,
        CHIP
    }

    // Tombol kustom modern dengan efek hover, sudut membulat, dan dukungan disabled state
    public static class ModernButton extends JButton {
        private final ButtonVariant variant;
        private boolean hovered = false;

        public ModernButton(String text, ButtonVariant variant) {
            super(text);
            this.variant = variant;
            setFont(variant == ButtonVariant.CHIP ? FONT_CAPTION : FONT_BODY_BOLD);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if (variant == ButtonVariant.CHIP) {
                setMargin(new Insets(4, 10, 4, 10));
            } else {
                setMargin(new Insets(8, 16, 8, 16));
            }
            applyForeground();

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (isEnabled()) {
                        hovered = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        private void applyForeground() {
            switch (variant) {
                case PRIMARY:
                case SUCCESS:
                case DANGER:
                    setForeground(Color.WHITE);
                    break;
                case CHIP:
                    setForeground(PRIMARY);
                    break;
                case SECONDARY:
                default:
                    setForeground(TEXT_PRIMARY);
                    break;
            }
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            if (!enabled) {
                hovered = false;
            }
            setCursor(enabled ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color bg;
            Color border = null;
            Color fg;

            if (!isEnabled()) {
                bg = new Color(226, 232, 240);
                fg = new Color(148, 163, 184);
            } else {
                switch (variant) {
                    case PRIMARY:
                        bg = hovered ? PRIMARY_HOVER : PRIMARY;
                        fg = Color.WHITE;
                        break;
                    case SUCCESS:
                        bg = hovered ? SUCCESS_HOVER : SUCCESS;
                        fg = Color.WHITE;
                        break;
                    case DANGER:
                        bg = hovered ? DANGER_HOVER : DANGER;
                        fg = Color.WHITE;
                        break;
                    case CHIP:
                        bg = hovered ? new Color(224, 231, 255) : PRIMARY_SOFT;
                        border = new Color(199, 210, 254);
                        fg = PRIMARY;
                        break;
                    case SECONDARY:
                    default:
                        bg = hovered ? BG_SUBTLE : Color.WHITE;
                        border = BORDER_INPUT;
                        fg = TEXT_PRIMARY;
                        break;
                }
            }

            int arc = (variant == ButtonVariant.CHIP) ? 14 : 10;
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            if (border != null) {
                g2.setColor(border);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }

            setForeground(fg);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Kartu ringkasan KPI dengan garis aksen warna di sisi kiri
    public static class MetricCard extends RoundedPanel {
        private final JLabel lblTitle;
        private final JLabel lblValue;
        private final JLabel lblSubtitle;
        private Color accentColor;

        public MetricCard(String title, String initialValue, String subtitle, Color accentColor) {
            super(12, BG_SURFACE, BORDER_SOFT);
            this.accentColor = accentColor;
            setLayout(new BorderLayout(0, 6));
            setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 16));

            lblTitle = new JLabel(title);
            lblTitle.setFont(FONT_LABEL);
            lblTitle.setForeground(TEXT_MUTED);

            lblValue = new JLabel(initialValue);
            lblValue.setFont(FONT_METRIC_VALUE);
            lblValue.setForeground(TEXT_PRIMARY);

            lblSubtitle = new JLabel(subtitle);
            lblSubtitle.setFont(FONT_CAPTION);
            lblSubtitle.setForeground(TEXT_SECONDARY);

            add(lblTitle, BorderLayout.NORTH);
            add(lblValue, BorderLayout.CENTER);
            add(lblSubtitle, BorderLayout.SOUTH);
        }

        public void setMetric(String value, String subtitle) {
            lblValue.setText(value);
            lblSubtitle.setText(subtitle);
            revalidate();
            repaint();
        }

        public void setAccentColor(Color accentColor) {
            this.accentColor = accentColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(accentColor);
            g2.fillRoundRect(0, 10, 4, Math.max(12, getHeight() - 20), 4, 4);
            g2.dispose();
        }
    }

    // Tipe pesan pada StatusBanner
    public enum BannerType {
        INFO,
        SUCCESS,
        WARNING,
        ERROR
    }

    // Banner umpan balik status inline untuk validasi, loading, sukses, dan error
    public static class StatusBanner extends RoundedPanel {
        private final PillBadge badge;
        private final JLabel lblPesan;

        public StatusBanner() {
            super(10, INFO_SOFT, new Color(191, 219, 254));
            setLayout(new BorderLayout(10, 0));
            setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

            badge = new PillBadge("INFO", INFO, Color.WHITE);
            lblPesan = new JLabel("Siap digunakan.");
            lblPesan.setFont(FONT_BODY);
            lblPesan.setForeground(INFO_TEXT);

            JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            badgeWrap.setOpaque(false);
            badgeWrap.add(badge);

            add(badgeWrap, BorderLayout.WEST);
            add(lblPesan, BorderLayout.CENTER);
        }

        public void showMessage(BannerType type, String message) {
            switch (type) {
                case SUCCESS:
                    setBackground(SUCCESS_SOFT);
                    setBorderColor(new Color(167, 243, 208));
                    badge.setText("SUKSES");
                    badge.setBadgeColors(SUCCESS, Color.WHITE);
                    lblPesan.setForeground(SUCCESS_TEXT);
                    break;
                case WARNING:
                    setBackground(WARNING_SOFT);
                    setBorderColor(new Color(253, 230, 138));
                    badge.setText("PERHATIAN");
                    badge.setBadgeColors(WARNING, Color.WHITE);
                    lblPesan.setForeground(WARNING_TEXT);
                    break;
                case ERROR:
                    setBackground(DANGER_SOFT);
                    setBorderColor(new Color(254, 202, 202));
                    badge.setText("ERROR");
                    badge.setBadgeColors(DANGER, Color.WHITE);
                    lblPesan.setForeground(DANGER_TEXT);
                    break;
                case INFO:
                default:
                    setBackground(INFO_SOFT);
                    setBorderColor(new Color(191, 219, 254));
                    badge.setText("INFO");
                    badge.setBadgeColors(INFO, Color.WHITE);
                    lblPesan.setForeground(INFO_TEXT);
                    break;
            }
            lblPesan.setText("<html><div style='padding-right:4px;'>" + escapeHtml(message) + "</div></html>");
            setVisible(true);
            revalidate();
            repaint();
        }
    }

    // Progress bar kustom membulat dengan warna adaptif berdasarkan persentase
    public static class ModernProgressBar extends JComponent {
        private double percentage; // 0.0 - 100.0
        private Color barColor;

        public ModernProgressBar(double percentage, Color barColor) {
            this.percentage = clamp(percentage);
            this.barColor = barColor;
            setPreferredSize(new Dimension(200, 12));
            setMinimumSize(new Dimension(80, 10));
        }

        public void setProgress(double percentage, Color barColor) {
            this.percentage = clamp(percentage);
            this.barColor = barColor;
            repaint();
        }

        private double clamp(double val) {
            return Math.max(0.0, Math.min(100.0, val));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int arc = h;

            g2.setColor(new Color(226, 232, 240));
            g2.fillRoundRect(0, 0, w, h, arc, arc);

            int fillWidth = (int) Math.round((w * percentage) / 100.0);
            if (fillWidth > 0) {
                g2.setColor(barColor != null ? barColor : PRIMARY);
                g2.fillRoundRect(0, 0, Math.max(fillWidth, Math.min(h, w)), h, arc, arc);
            }
            g2.dispose();
        }
    }

    // Data item untuk grafik batang horizontal
    public static class BarItem {
        public final String label;
        public final String valueText;
        public final String detailText;
        public final double value;
        public final Color color;

        public BarItem(String label, String valueText, String detailText, double value, Color color) {
            this.label = label;
            this.valueText = valueText;
            this.detailText = detailText;
            this.value = value;
            this.color = color;
        }
    }

    // Panel grafik batang horizontal kustom untuk visualisasi durasi & distribusi belajar
    public static class HorizontalBarChartPanel extends JPanel {
        private List<BarItem> items = new ArrayList<>();
        private String emptyMessage = "Belum ada data untuk ditampilkan.";

        public HorizontalBarChartPanel(String emptyMessage) {
            this.emptyMessage = emptyMessage;
            setOpaque(false);
        }

        public void setItems(List<BarItem> newItems) {
            this.items = (newItems != null) ? new ArrayList<>(newItems) : new ArrayList<>();
            int prefHeight = this.items.isEmpty() ? 110 : Math.max(120, this.items.size() * 58 + 8);
            setPreferredSize(new Dimension(260, prefHeight));
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();

            if (items.isEmpty()) {
                g2.setFont(FONT_BODY);
                g2.setColor(TEXT_MUTED);
                FontMetrics fm = g2.getFontMetrics();
                int tx = Math.max(8, (width - fm.stringWidth(emptyMessage)) / 2);
                int ty = Math.max(24, height / 2);
                g2.drawString(emptyMessage, tx, ty);
                g2.dispose();
                return;
            }

            double maxVal = 0.0;
            for (BarItem item : items) {
                if (item.value > maxVal) {
                    maxVal = item.value;
                }
            }
            if (maxVal <= 0.0) {
                maxVal = 1.0;
            }

            int y = 6;
            int barHeight = 12;
            int rowStride = 58;
            int padX = 2;
            int usableWidth = Math.max(40, width - padX * 2);

            for (BarItem item : items) {
                // Baris label kiri dan nilai kanan
                g2.setFont(FONT_BODY_BOLD);
                g2.setColor(TEXT_PRIMARY);
                FontMetrics fmBold = g2.getFontMetrics();
                g2.drawString(item.label, padX, y + 14);

                g2.setFont(FONT_LABEL);
                g2.setColor(TEXT_SECONDARY);
                FontMetrics fmVal = g2.getFontMetrics();
                int valWidth = fmVal.stringWidth(item.valueText);
                g2.drawString(item.valueText, padX + usableWidth - valWidth, y + 14);

                // Track & isi bar
                int barY = y + 21;
                g2.setColor(new Color(226, 232, 240));
                g2.fillRoundRect(padX, barY, usableWidth, barHeight, barHeight, barHeight);

                if (item.value > 0) {
                    int fillW = (int) Math.round((usableWidth * item.value) / maxVal);
                    fillW = Math.max(barHeight, Math.min(usableWidth, fillW));
                    g2.setColor(item.color != null ? item.color : PRIMARY);
                    g2.fillRoundRect(padX, barY, fillW, barHeight, barHeight, barHeight);
                }

                // Detail kecil di bawah bar
                if (item.detailText != null && !item.detailText.isEmpty()) {
                    g2.setFont(FONT_CAPTION);
                    g2.setColor(TEXT_MUTED);
                    g2.drawString(item.detailText, padX, barY + barHeight + 15);
                }

                y += rowStride;
            }
            g2.dispose();
        }
    }

    // Jenis ikon vektor kustom agar selalu tajam tanpa masalah font emoji
    public enum NavIconType {
        LOGO,
        FORM,
        PROGRES,
        DURASI,
        RIWAYAT,
        REFRESH
    }

    // Ikon vektor Java2D kustom untuk sidebar dan tombol
    public static class VectorIcon implements Icon {
        private final NavIconType type;
        private final int size;
        private final Color color;

        public VectorIcon(NavIconType type, int size, Color color) {
            this.type = type;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);

            switch (type) {
                case LOGO:
                    g2.setColor(PRIMARY);
                    g2.fillRoundRect(0, 0, size, size, 10, 10);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    // Bentuk buku terbuka minimalis
                    int mid = size / 2;
                    g2.drawRoundRect(6, 7, mid - 7, size - 14, 3, 3);
                    g2.drawRoundRect(mid + 1, 7, mid - 7, size - 14, 3, 3);
                    break;
                case FORM:
                    g2.setColor(color);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawRoundRect(2, 2, size - 5, size - 5, 4, 4);
                    g2.drawLine(6, 7, size - 6, 7);
                    g2.drawLine(6, 11, size - 6, 11);
                    g2.drawLine(6, 15, size - 9, 15);
                    break;
                case PROGRES:
                    g2.setColor(color);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawOval(2, 2, size - 5, size - 5);
                    g2.drawLine(6, size / 2 + 1, size / 2 - 1, size - 6);
                    g2.drawLine(size / 2 - 1, size - 6, size - 5, 6);
                    break;
                case DURASI:
                    g2.setColor(color);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawOval(2, 2, size - 5, size - 5);
                    int cx = size / 2;
                    int cy = size / 2;
                    g2.drawLine(cx, cy, cx, 5);
                    g2.drawLine(cx, cy, size - 6, cy + 2);
                    break;
                case RIWAYAT:
                    g2.setColor(color);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(3, 5, size - 3, 5);
                    g2.drawLine(3, 10, size - 3, 10);
                    g2.drawLine(3, 15, size - 3, 15);
                    g2.fillOval(2, 4, 2, 2);
                    break;
                case REFRESH:
                    g2.setColor(color);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawArc(3, 3, size - 6, size - 6, 35, 290);
                    g2.drawLine(size - 5, 3, size - 3, 7);
                    g2.drawLine(size - 7, 6, size - 3, 7);
                    break;
            }
            g2.dispose();
        }
    }

    public static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    // Warna progres berdasarkan persentase penyelesaian
    public static Color colorForProgress(double persen) {
        if (persen >= 80.0) {
            return SUCCESS;
        }
        if (persen >= 40.0) {
            return PRIMARY;
        }
        return WARNING;
    }

    // Warna konsisten untuk setiap jenis sesi
    public static Color colorForJenisSesi(String jenis) {
        if ("PRAKTIKUM".equalsIgnoreCase(jenis)) {
            return TEAL;
        }
        if ("REVIEW_UJIAN".equalsIgnoreCase(jenis)) {
            return PURPLE;
        }
        return INFO;
    }
}
