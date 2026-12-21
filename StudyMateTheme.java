import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;

// Utilitas tema dan komponen UI pure Java Swing untuk seluruh halaman StudyMate (tanpa enum)
public final class StudyMateTheme {

    // Palet warna
    public static final Color SIDEBAR_BG = new Color(30, 41, 59);
    public static final Color SIDEBAR_HOVER = new Color(45, 59, 82);
    public static final Color SIDEBAR_ACTIVE = new Color(51, 65, 85);
    public static final Color SIDEBAR_DIVIDER = new Color(51, 65, 85);
    public static final Color SIDEBAR_TEXT = new Color(226, 232, 240);
    public static final Color SIDEBAR_MUTED = new Color(148, 163, 184);
    public static final Color SIDEBAR_ACCENT = new Color(99, 102, 241);

    public static final Color BG_CANVAS = new Color(241, 245, 249);
    public static final Color BG_SURFACE = Color.WHITE;
    public static final Color BG_SUBTLE = new Color(248, 250, 252);
    public static final Color BORDER_SOFT = new Color(226, 232, 240);
    public static final Color BORDER_INPUT = new Color(203, 213, 225);
    public static final Color BORDER_HOVER = new Color(148, 163, 184);
    public static final Color SHADOW_SOFT = new Color(15, 23, 42, 16);

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_SECONDARY = new Color(71, 85, 105);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);
    public static final Color TEXT_PLACEHOLDER = new Color(148, 163, 184);

    public static final Color PRIMARY = new Color(79, 70, 229);
    public static final Color PRIMARY_HOVER = new Color(67, 56, 202);
    public static final Color PRIMARY_PRESSED = new Color(55, 48, 163);
    public static final Color PRIMARY_SOFT = new Color(238, 242, 255);

    public static final Color SUCCESS = new Color(5, 150, 105);
    public static final Color SUCCESS_HOVER = new Color(4, 120, 87);
    public static final Color SUCCESS_PRESSED = new Color(6, 95, 70);
    public static final Color SUCCESS_SOFT = new Color(236, 253, 245);
    public static final Color SUCCESS_TEXT = new Color(6, 95, 70);

    public static final Color WARNING = new Color(217, 119, 6);
    public static final Color WARNING_SOFT = new Color(255, 251, 235);
    public static final Color WARNING_TEXT = new Color(146, 64, 14);

    public static final Color DANGER = new Color(220, 38, 38);
    public static final Color DANGER_HOVER = new Color(185, 28, 28);
    public static final Color DANGER_PRESSED = new Color(153, 27, 27);
    public static final Color DANGER_SOFT = new Color(254, 242, 242);
    public static final Color DANGER_TEXT = new Color(153, 27, 27);

    public static final Color INFO = new Color(37, 99, 235);
    public static final Color INFO_SOFT = new Color(239, 246, 255);
    public static final Color INFO_TEXT = new Color(30, 64, 175);

    public static final Color TEAL = new Color(13, 148, 136);
    public static final Color TEAL_SOFT = new Color(240, 253, 250);
    public static final Color TEAL_TEXT = new Color(17, 94, 89);

    public static final Color PURPLE = new Color(124, 58, 237);
    public static final Color PURPLE_SOFT = new Color(245, 243, 255);
    public static final Color PURPLE_TEXT = new Color(91, 33, 182);

    public static final Color ORANGE = new Color(234, 88, 12);
    public static final Color ORANGE_SOFT = new Color(255, 247, 237);
    public static final Color ORANGE_TEXT = new Color(154, 52, 18);

    public static final Color ROSE = new Color(225, 29, 72);
    public static final Color ROSE_SOFT = new Color(255, 241, 242);
    public static final Color ROSE_TEXT = new Color(159, 18, 57);

    // Tipografi
    private static final boolean IS_WIN = System.getProperty("os.name", "").toLowerCase().contains("win");
    private static final String FONT_FAMILY = IS_WIN ? "Segoe UI" : "SansSerif";
    private static final String MONO_FAMILY = IS_WIN ? "Consolas" : Font.MONOSPACED;
    public static final Font FONT_BRAND = new Font(FONT_FAMILY, Font.BOLD, 19);
    public static final Font FONT_PAGE_TITLE = new Font(FONT_FAMILY, Font.BOLD, 21);
    public static final Font FONT_SECTION_TITLE = new Font(FONT_FAMILY, Font.BOLD, 15);
    public static final Font FONT_SUBSECTION = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_METRIC_VALUE = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_LABEL = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font FONT_CAPTION = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_BADGE = new Font(FONT_FAMILY, Font.BOLD, 11);
    public static final Font FONT_TIMER = new Font(MONO_FAMILY, Font.BOLD, 16);
    public static final Font FONT_TIMER_SMALL = new Font(MONO_FAMILY, Font.BOLD, 13);

    private StudyMateTheme() {}

    public static void applyGlobalLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("Label.font", FONT_BODY);
        UIManager.put("Button.font", FONT_BODY_BOLD);
        UIManager.put("TextField.font", FONT_BODY);
        UIManager.put("ComboBox.font", FONT_BODY);
        UIManager.put("Table.font", FONT_BODY);
        UIManager.put("TableHeader.font", FONT_LABEL);
        UIManager.put("OptionPane.messageFont", FONT_BODY);
        UIManager.put("OptionPane.buttonFont", FONT_BODY_BOLD);
        UIManager.put("OptionPane.background", BG_SURFACE);
        UIManager.put("Panel.background", BG_CANVAS);
        UIManager.put("ToolTip.font", FONT_CAPTION);
        UIManager.put("ToolTip.background", SIDEBAR_BG);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(5, 9, 5, 9));
    }

    public static String formatDurasiJamMenit(int totalMenit) {
        if (totalMenit <= 0) return "0 menit";
        int jam = totalMenit / 60;
        int sisa = totalMenit % 60;
        if (jam == 0) return sisa + " menit";
        return (sisa == 0) ? (jam + " jam") : (jam + " jam " + sisa + " menit");
    }

    public static String formatNamaJenisSesi(String jenis) {
        if (jenis == null || jenis.trim().isEmpty()) return "-";
        if ("SEMUA".equalsIgnoreCase(jenis.trim())) return "Semua Jenis";
        return JenisSesi.fromDatabase(jenis).getLabelTampil();
    }

    public static String potongTeks(String teks, int maks) {
        if (teks == null) return "-";
        String s = teks.trim();
        return (s.length() <= maks) ? s : s.substring(0, Math.max(0, maks - 3)) + "...";
    }

    public static String escapeHtml(String text) {
        return (text == null) ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static void onTextChange(JTextField field, Runnable aksi) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { aksi.run(); }
            @Override public void removeUpdate(DocumentEvent e) { aksi.run(); }
            @Override public void changedUpdate(DocumentEvent e) { aksi.run(); }
        });
    }

    // Membungkus komponen agar tinggi mengikuti preferredSize saat diletakkan di BoxLayout Y_AXIS
    public static JPanel wrapFitHeight(JComponent isi) {
        JPanel wrap = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        wrap.setOpaque(false);
        wrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrap.add(isi, BorderLayout.CENTER);
        return wrap;
    }

    public static JLabel buatBarisInfo(JPanel container, String label, String nilaiAwal) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SOFT),
                BorderFactory.createEmptyBorder(6, 0, 6, 0)
        ));
        JLabel lblKiri = new JLabel(label);
        lblKiri.setFont(FONT_CAPTION);
        lblKiri.setForeground(TEXT_MUTED);
        JLabel lblNilai = new JLabel(nilaiAwal, SwingConstants.RIGHT);
        lblNilai.setFont(FONT_BODY_BOLD);
        lblNilai.setForeground(TEXT_PRIMARY);
        row.add(lblKiri, BorderLayout.WEST);
        row.add(lblNilai, BorderLayout.CENTER);
        container.add(row);
        return lblNilai;
    }

    public static JPanel buatEmptyState(String judul, String keterangan) {
        JPanel empty = new JPanel();
        empty.setOpaque(false);
        empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));
        empty.setBorder(BorderFactory.createEmptyBorder(26, 18, 26, 18));
        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(FONT_SUBSECTION);
        lblJudul.setForeground(TEXT_SECONDARY);
        lblJudul.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblKet = new JLabel("<html><div style='text-align:center;'>" + escapeHtml(keterangan) + "</div></html>");
        lblKet.setFont(FONT_CAPTION);
        lblKet.setForeground(TEXT_MUTED);
        lblKet.setAlignmentX(Component.CENTER_ALIGNMENT);
        empty.add(lblJudul);
        empty.add(Box.createVerticalStrut(6));
        empty.add(lblKet);
        return empty;
    }

    public static JPanel buatHeaderBagianForm(String nomor, String judul, String subjudul) {
        JPanel wrap = new JPanel(new BorderLayout(10, 0));
        wrap.setOpaque(false);
        wrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SOFT),
                BorderFactory.createEmptyBorder(2, 0, 8, 0)
        ));
        PillBadge badgeNum = new PillBadge(nomor, PRIMARY_SOFT, PRIMARY);
        badgeNum.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        JPanel badgeHold = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        badgeHold.setOpaque(false);
        badgeHold.add(badgeNum);

        JPanel teks = new JPanel();
        teks.setOpaque(false);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(FONT_SUBSECTION);
        lblJudul.setForeground(TEXT_PRIMARY);
        teks.add(lblJudul);
        if (subjudul != null && !subjudul.isEmpty()) {
            JLabel lblSub = new JLabel(subjudul);
            lblSub.setFont(FONT_CAPTION);
            lblSub.setForeground(TEXT_MUTED);
            teks.add(lblSub);
        }
        wrap.add(badgeHold, BorderLayout.WEST);
        wrap.add(teks, BorderLayout.CENTER);
        return wrap;
    }

    // Input teks modern dengan sudut membulat, placeholder, hover, focus ring, dan state error
    public static class ModernTextField extends JTextField {
        private String placeholder;
        private boolean hovered = false;
        private boolean errorState = false;

        public ModernTextField(int columns, String placeholder) {
            super(columns);
            this.placeholder = placeholder;
            setFont(FONT_BODY);
            setForeground(TEXT_PRIMARY);
            setBackground(Color.WHITE);
            setCaretColor(PRIMARY);
            setOpaque(false);
            setPreferredSize(new Dimension(getPreferredSize().width, 36));
            setBorder(BorderFactory.createEmptyBorder(6, 11, 6, 11));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        public void setPlaceholder(String placeholder) {
            this.placeholder = placeholder;
            repaint();
        }

        public void setErrorState(boolean error) {
            if (this.errorState != error) {
                this.errorState = error;
                repaint();
            }
        }

        public boolean isErrorState() { return errorState; }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(!isEnabled() ? BG_SUBTLE : (errorState ? new Color(255, 250, 250) : Color.WHITE));
            g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);
            g2.dispose();
            super.paintComponent(g);

            if ((getText() == null || getText().isEmpty()) && placeholder != null && !placeholder.isEmpty()) {
                Graphics2D g2p = (Graphics2D) g.create();
                g2p.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2p.setFont(getFont());
                g2p.setColor(TEXT_PLACEHOLDER);
                FontMetrics fm = g2p.getFontMetrics();
                g2p.drawString(placeholder, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2p.dispose();
            }
        }

        @Override
        protected void paintBorder(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color col = errorState ? DANGER : (isFocusOwner() ? PRIMARY : (hovered && isEnabled() ? BORDER_HOVER : BORDER_INPUT));
            g2.setColor(col);
            g2.setStroke(new BasicStroke((errorState || isFocusOwner()) ? 1.8f : 1.2f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 10, 10);
            g2.dispose();
        }
    }

    public static JLabel buatLabel(String teks, Font font, Color color) {
        JLabel l = new JLabel(teks);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    public static JPanel buatHeaderKartu(String judul, String subjudul) {
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.add(buatLabel(judul, FONT_SECTION_TITLE, TEXT_PRIMARY));
        if (subjudul != null && !subjudul.isEmpty()) {
            box.add(Box.createVerticalStrut(3));
            box.add(buatLabel(subjudul, FONT_CAPTION, TEXT_MUTED));
        }
        return box;
    }

    public static void styleComboBox(JComboBox<?> combo) {
        combo.setFont(FONT_BODY);
        combo.setForeground(TEXT_PRIMARY);
        combo.setBackground(Color.WHITE);
        combo.setPreferredSize(new Dimension(Math.max(120, combo.getPreferredSize().width + 18), 36));
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.setRenderer(buatComboRenderer(0));
    }

    public static void applyJenisSesiComboRenderer(JComboBox<String> combo) {
        combo.setRenderer(buatComboRenderer(1));
    }

    public static void applyStatusComboRenderer(JComboBox<String> combo) {
        combo.setRenderer(buatComboRenderer(2));
    }

    // mode: 0 = biasa, 1 = jenis sesi, 2 = status
    private static ListCellRenderer<Object> buatComboRenderer(int mode) {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                String raw = (value == null) ? "" : value.toString();
                lbl.setFont(FONT_BODY);
                lbl.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                if (mode == 1) {
                    lbl.setIconTextGap(8);
                    if ("SEMUA".equalsIgnoreCase(raw)) {
                        lbl.setText("Semua Jenis");
                        lbl.setIcon(new DotIcon(TEXT_MUTED, 8));
                    } else {
                        JenisSesi js = JenisSesi.fromDatabase(raw);
                        lbl.setText(js.getLabelTampil() + " (" + js.getKode() + ")");
                        lbl.setIcon(new DotIcon(colorForJenisSesi(js.getKode()), 9));
                    }
                } else if (mode == 2) {
                    lbl.setIconTextGap(8);
                    if ("SELESAI".equalsIgnoreCase(raw)) {
                        lbl.setText("Selesai (SELESAI)");
                        lbl.setIcon(new DotIcon(SUCCESS, 9));
                    } else if ("BELUM".equalsIgnoreCase(raw)) {
                        lbl.setText("Belum Selesai (BELUM)");
                        lbl.setIcon(new DotIcon(WARNING, 9));
                    } else {
                        lbl.setText("Semua Status");
                        lbl.setIcon(new DotIcon(TEXT_MUTED, 8));
                    }
                }
                lbl.setOpaque(index >= 0);
                if (index >= 0) {
                    lbl.setBackground(isSelected ? PRIMARY_SOFT : Color.WHITE);
                    lbl.setForeground(isSelected ? PRIMARY : TEXT_PRIMARY);
                } else {
                    lbl.setForeground(TEXT_PRIMARY);
                }
                return lbl;
            }
        };
    }

    public static class DotIcon implements Icon {
        private final Color color;
        private final int size;

        public DotIcon(Color color, int size) {
            this.color = color;
            this.size = size;
        }

        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillOval(x, y, size, size);
            g2.dispose();
        }
    }

    public static void styleScrollPane(JScrollPane sp) {
        sp.setBorder(BorderFactory.createLineBorder(BORDER_SOFT, 1));
        sp.getViewport().setBackground(Color.WHITE);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.getHorizontalScrollBar().setUnitIncrement(16);
    }

    public static void stylePageScrollPane(JScrollPane sp) {
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(18);
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(Color.WHITE);
        table.setRowHeight(38);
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
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, sel, foc, r, c);
                lbl.setFont(FONT_LABEL);
                lbl.setForeground(TEXT_SECONDARY);
                lbl.setBackground(BG_SUBTLE);
                lbl.setOpaque(true);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SOFT),
                        BorderFactory.createEmptyBorder(0, 10, 0, 10)));
                return lbl;
            }
        });
        table.setDefaultRenderer(Object.class, new ZebraCellRenderer(SwingConstants.LEFT));
    }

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
            lbl.setBackground(isSelected ? PRIMARY_SOFT : (row % 2 == 0 ? Color.WHITE : BG_SUBTLE));
            lbl.setForeground(TEXT_PRIMARY);
            return lbl;
        }
    }

    public static class BadgeCellRenderer extends DefaultTableCellRenderer {
        private final boolean modeStatus;
        private Color pillBg = BG_SUBTLE, pillFg = TEXT_SECONDARY, cellBg = Color.WHITE;
        private String pillText = "";

        public BadgeCellRenderer(boolean modeStatus) {
            this.modeStatus = modeStatus;
            setOpaque(true);
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String teks = (value == null) ? "" : value.toString();
            if (modeStatus) {
                if ("SELESAI".equalsIgnoreCase(teks)) {
                    pillBg = SUCCESS_SOFT; pillFg = SUCCESS_TEXT; pillText = "SELESAI";
                } else if (teks.toUpperCase().contains("TERLAMBAT")) {
                    pillBg = DANGER_SOFT; pillFg = DANGER_TEXT; pillText = "TERLAMBAT";
                } else {
                    pillBg = WARNING_SOFT; pillFg = WARNING_TEXT; pillText = "BELUM";
                }
            } else {
                JenisSesi js = JenisSesi.fromDatabase(teks);
                pillBg = softColorForJenisSesi(js.getKode());
                pillFg = textColorForJenisSesi(js.getKode());
                pillText = js.getLabelTampil().toUpperCase();
            }
            cellBg = isSelected ? PRIMARY_SOFT : (row % 2 == 0 ? Color.WHITE : BG_SUBTLE);
            setBackground(cellBg);
            setText("");
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(cellBg);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setFont(FONT_BADGE);
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(pillText);
            int pw = Math.min(getWidth() - 10, tw + 18), ph = 22;
            int px = (getWidth() - pw) / 2, py = (getHeight() - ph) / 2;
            g2.setColor(pillBg);
            g2.fillRoundRect(px, py, pw, ph, ph, ph);
            g2.setColor(pillFg);
            g2.drawString(pillText, px + (pw - tw) / 2, py + (ph - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    public static class PillBadge extends JLabel {
        private Color pillBg;

        public PillBadge(String text, Color bg, Color fg) {
            super(text, SwingConstants.CENTER);
            this.pillBg = bg;
            setFont(FONT_BADGE);
            setForeground(fg);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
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

    public static class ScrollablePanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 60; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    public static class RoundedPanel extends JPanel {
        private final int radius;
        private Color borderColor;

        public RoundedPanel() { this(14, BG_SURFACE, BORDER_SOFT); }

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
            int w = getWidth(), h = getHeight();
            if (BG_SURFACE.equals(getBackground()) && h > 4) {
                g2.setColor(SHADOW_SOFT);
                g2.fillRoundRect(1, 2, w - 2, h - 2, radius, radius);
            }
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, w - 1, h - 2, radius, radius);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, w - 1, h - 2, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static final class ButtonVariant {
        public static final String PRIMARY = "PRIMARY";
        public static final String SECONDARY = "SECONDARY";
        public static final String SUCCESS = "SUCCESS";
        public static final String DANGER = "DANGER";
        public static final String CHIP = "CHIP";
        private ButtonVariant() {}
    }

    public static class ModernButton extends JButton {
        private final String variant;
        private boolean hovered = false, pressed = false, selectedChip = false;

        public ModernButton(String text, String variant) {
            super(text);
            this.variant = variant;
            boolean isChip = ButtonVariant.CHIP.equals(variant);
            setFont(isChip ? FONT_LABEL : FONT_BODY_BOLD);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(isChip ? new Insets(4, 9, 4, 9) : new Insets(8, 15, 8, 15));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { if (isEnabled()) { hovered = true; repaint(); } }
                @Override public void mouseExited(MouseEvent e) { hovered = false; pressed = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { if (isEnabled()) { pressed = true; repaint(); } }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        public void setSelectedChip(boolean selected) {
            if (this.selectedChip != selected) { this.selectedChip = selected; repaint(); }
        }

        public boolean isSelectedChip() { return selectedChip; }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            if (!enabled) { hovered = false; pressed = false; }
            setCursor(enabled ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg, border = null, fg = Color.WHITE;
            if (!isEnabled()) {
                bg = BORDER_SOFT;
                fg = SIDEBAR_MUTED;
            } else {
                switch (variant) {
                    case ButtonVariant.PRIMARY:
                        bg = pressed ? PRIMARY_PRESSED : (hovered ? PRIMARY_HOVER : PRIMARY);
                        break;
                    case ButtonVariant.SUCCESS:
                        bg = pressed ? SUCCESS_PRESSED : (hovered ? SUCCESS_HOVER : SUCCESS);
                        break;
                    case ButtonVariant.DANGER:
                        bg = pressed ? DANGER_PRESSED : (hovered ? DANGER_HOVER : DANGER);
                        break;
                    case ButtonVariant.CHIP:
                        bg = selectedChip
                                ? (pressed ? PRIMARY_PRESSED : (hovered ? PRIMARY_HOVER : PRIMARY))
                                : (pressed ? new Color(199, 210, 254) : (hovered ? new Color(224, 231, 255) : PRIMARY_SOFT));
                        border = selectedChip ? PRIMARY : new Color(199, 210, 254);
                        fg = selectedChip ? Color.WHITE : PRIMARY;
                        break;
                    default:
                        bg = pressed ? BORDER_SOFT : (hovered ? BG_SUBTLE : Color.WHITE);
                        border = hovered ? BORDER_HOVER : BORDER_INPUT;
                        fg = TEXT_PRIMARY;
                        break;
                }
            }
            int arc = ButtonVariant.CHIP.equals(variant) ? 16 : 10;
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

    public static class MetricCard extends RoundedPanel {
        private final JLabel lblValue, lblSubtitle;
        private Color accentColor;

        public MetricCard(String title, String initialValue, String subtitle, Color accentColor) {
            super(12, BG_SURFACE, BORDER_SOFT);
            this.accentColor = accentColor;
            setLayout(new BorderLayout(0, 6));
            setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 16));
            JLabel lblTitle = new JLabel(title);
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

    public static final class BannerType {
        public static final String INFO = "INFO";
        public static final String SUCCESS = "SUCCESS";
        public static final String WARNING = "WARNING";
        public static final String ERROR = "ERROR";
        private BannerType() {}
    }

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

        public void showMessage(String type, String message) {
            Color bg = INFO_SOFT, border = new Color(191, 219, 254), bCol = INFO, txt = INFO_TEXT;
            String label = "INFO";
            if (BannerType.SUCCESS.equals(type)) {
                bg = SUCCESS_SOFT; border = new Color(167, 243, 208); bCol = SUCCESS; txt = SUCCESS_TEXT; label = "SUKSES";
            } else if (BannerType.WARNING.equals(type)) {
                bg = WARNING_SOFT; border = new Color(253, 230, 138); bCol = WARNING; txt = WARNING_TEXT; label = "PERHATIAN";
            } else if (BannerType.ERROR.equals(type)) {
                bg = DANGER_SOFT; border = new Color(254, 202, 202); bCol = DANGER; txt = DANGER_TEXT; label = "ERROR";
            }
            setBackground(bg);
            setBorderColor(border);
            badge.setText(label);
            badge.setBadgeColors(bCol, Color.WHITE);
            lblPesan.setForeground(txt);
            lblPesan.setText("<html><div style='padding-right:4px;'>" + escapeHtml(message) + "</div></html>");
            setVisible(true);
            revalidate();
            repaint();
        }
    }

    public static class ModernProgressBar extends JComponent {
        private double percentage;
        private Color barColor;

        public ModernProgressBar(double percentage, Color barColor) {
            this.percentage = Math.max(0.0, Math.min(100.0, percentage));
            this.barColor = barColor;
            setPreferredSize(new Dimension(200, 12));
            setMinimumSize(new Dimension(80, 10));
        }

        public void setProgress(double percentage, Color barColor) {
            this.percentage = Math.max(0.0, Math.min(100.0, percentage));
            this.barColor = barColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(BORDER_SOFT);
            g2.fillRoundRect(0, 0, w, h, h, h);
            int fillW = (int) Math.round((w * percentage) / 100.0);
            if (fillW > 0) {
                g2.setColor(barColor != null ? barColor : PRIMARY);
                g2.fillRoundRect(0, 0, Math.max(fillW, Math.min(h, w)), h, h, h);
            }
            g2.dispose();
        }
    }

    public static class BarItem {
        public final String label, valueText, detailText;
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

    public static class HorizontalBarChartPanel extends JPanel {
        private List<BarItem> items = new ArrayList<>();
        private final String emptyMessage;

        public HorizontalBarChartPanel(String emptyMessage) {
            this.emptyMessage = emptyMessage;
            setOpaque(false);
        }

        public void setItems(List<BarItem> newItems) {
            this.items = (newItems != null) ? new ArrayList<>(newItems) : new ArrayList<>();
            setPreferredSize(new Dimension(260, this.items.isEmpty() ? 110 : Math.max(120, this.items.size() * 58 + 8)));
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            if (items.isEmpty()) {
                g2.setFont(FONT_BODY);
                g2.setColor(TEXT_MUTED);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(emptyMessage, Math.max(8, (w - fm.stringWidth(emptyMessage)) / 2), Math.max(24, h / 2));
                g2.dispose();
                return;
            }
            double maxVal = 1.0;
            for (BarItem item : items) maxVal = Math.max(maxVal, item.value);
            int y = 6, barH = 12, padX = 2, usableW = Math.max(40, w - 4);
            for (BarItem item : items) {
                g2.setFont(FONT_BODY_BOLD);
                g2.setColor(TEXT_PRIMARY);
                g2.drawString(item.label, padX, y + 14);
                g2.setFont(FONT_LABEL);
                g2.setColor(TEXT_SECONDARY);
                g2.drawString(item.valueText, padX + usableW - g2.getFontMetrics().stringWidth(item.valueText), y + 14);
                int barY = y + 21;
                g2.setColor(BORDER_SOFT);
                g2.fillRoundRect(padX, barY, usableW, barH, barH, barH);
                if (item.value > 0) {
                    int fillW = Math.max(barH, Math.min(usableW, (int) Math.round((usableW * item.value) / maxVal)));
                    g2.setColor(item.color != null ? item.color : PRIMARY);
                    g2.fillRoundRect(padX, barY, fillW, barH, barH, barH);
                }
                if (item.detailText != null && !item.detailText.isEmpty()) {
                    g2.setFont(FONT_CAPTION);
                    g2.setColor(TEXT_MUTED);
                    g2.drawString(item.detailText, padX, barY + barH + 15);
                }
                y += 58;
            }
            g2.dispose();
        }
    }

    public static final class NavIconType {
        public static final String LOGO = "LOGO";
        public static final String FORM = "FORM";
        public static final String PROGRES = "PROGRES";
        public static final String DURASI = "DURASI";
        public static final String RIWAYAT = "RIWAYAT";
        public static final String REFRESH = "REFRESH";
        private NavIconType() {}
    }

    public static class VectorIcon implements Icon {
        private final String type;
        private final int size;
        private final Color color;

        public VectorIcon(String type, int size, Color color) {
            this.type = type;
            this.size = size;
            this.color = color;
        }

        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (type) {
                case NavIconType.LOGO:
                    g2.setColor(PRIMARY);
                    g2.fillRoundRect(0, 0, size, size, 10, 10);
                    g2.setColor(Color.WHITE);
                    int mid = size / 2;
                    g2.drawRoundRect(6, 7, mid - 7, size - 14, 3, 3);
                    g2.drawRoundRect(mid + 1, 7, mid - 7, size - 14, 3, 3);
                    break;
                case NavIconType.FORM:
                    g2.drawRoundRect(2, 2, size - 5, size - 5, 4, 4);
                    g2.drawLine(6, 7, size - 6, 7);
                    g2.drawLine(6, 11, size - 6, 11);
                    g2.drawLine(6, 15, size - 9, 15);
                    break;
                case NavIconType.PROGRES:
                    g2.drawOval(2, 2, size - 5, size - 5);
                    g2.drawLine(6, size / 2 + 1, size / 2 - 1, size - 6);
                    g2.drawLine(size / 2 - 1, size - 6, size - 5, 6);
                    break;
                case NavIconType.DURASI:
                    g2.drawOval(2, 2, size - 5, size - 5);
                    int cx = size / 2, cy = size / 2;
                    g2.drawLine(cx, cy, cx, 5);
                    g2.drawLine(cx, cy, size - 6, cy + 2);
                    break;
                case NavIconType.RIWAYAT:
                    g2.drawLine(3, 5, size - 3, 5);
                    g2.drawLine(3, 10, size - 3, 10);
                    g2.drawLine(3, 15, size - 3, 15);
                    g2.fillOval(2, 4, 2, 2);
                    break;
                case NavIconType.REFRESH:
                    g2.drawArc(3, 3, size - 6, size - 6, 35, 290);
                    g2.drawLine(size - 5, 3, size - 3, 7);
                    g2.drawLine(size - 7, 6, size - 3, 7);
                    break;
            }
            g2.dispose();
        }
    }

    public static Color colorForProgress(double persen) {
        return (persen >= 80.0) ? SUCCESS : (persen >= 40.0 ? PRIMARY : WARNING);
    }

    private static Color[] paletteJenis(String jenis) {
        switch (JenisSesi.fromDatabase(jenis).getKode()) {
            case "PRAKTIKUM": return new Color[]{TEAL, TEAL_SOFT, TEAL_TEXT};
            case "REVIEW_UJIAN": return new Color[]{PURPLE, PURPLE_SOFT, PURPLE_TEXT};
            case "TUGAS": return new Color[]{ORANGE, ORANGE_SOFT, ORANGE_TEXT};
            case "QUIZ": return new Color[]{ROSE, ROSE_SOFT, ROSE_TEXT};
            default: return new Color[]{INFO, INFO_SOFT, INFO_TEXT};
        }
    }

    public static Color colorForJenisSesi(String jenis) { return paletteJenis(jenis)[0]; }
    public static Color softColorForJenisSesi(String jenis) { return paletteJenis(jenis)[1]; }
    public static Color textColorForJenisSesi(String jenis) { return paletteJenis(jenis)[2]; }
}
