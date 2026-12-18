import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.ComboPopup;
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
    public static final Color BORDER_HOVER = new Color(148, 163, 184);      // Slate 400
    public static final Color SHADOW_SOFT = new Color(15, 23, 42, 16);      // Bayangan tipis kartu

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);         // Slate 900
    public static final Color TEXT_SECONDARY = new Color(71, 85, 105);      // Slate 600
    public static final Color TEXT_MUTED = new Color(100, 116, 139);        // Slate 500
    public static final Color TEXT_PLACEHOLDER = new Color(148, 163, 184);  // Slate 400

    public static final Color PRIMARY = new Color(79, 70, 229);             // Indigo 600
    public static final Color PRIMARY_HOVER = new Color(67, 56, 202);       // Indigo 700
    public static final Color PRIMARY_PRESSED = new Color(55, 48, 163);     // Indigo 800
    public static final Color PRIMARY_SOFT = new Color(238, 242, 255);      // Indigo 50

    public static final Color SUCCESS = new Color(5, 150, 105);             // Emerald 600
    public static final Color SUCCESS_HOVER = new Color(4, 120, 87);        // Emerald 700
    public static final Color SUCCESS_PRESSED = new Color(6, 95, 70);       // Emerald 800
    public static final Color SUCCESS_SOFT = new Color(236, 253, 245);      // Emerald 50
    public static final Color SUCCESS_TEXT = new Color(6, 95, 70);          // Emerald 800

    public static final Color WARNING = new Color(217, 119, 6);             // Amber 600
    public static final Color WARNING_SOFT = new Color(255, 251, 235);      // Amber 50
    public static final Color WARNING_TEXT = new Color(146, 64, 14);        // Amber 800

    public static final Color DANGER = new Color(220, 38, 38);              // Red 600
    public static final Color DANGER_HOVER = new Color(185, 28, 28);        // Red 700
    public static final Color DANGER_PRESSED = new Color(153, 27, 27);      // Red 800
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

    public static final Color ORANGE = new Color(234, 88, 12);              // Orange 600 (TUGAS)
    public static final Color ORANGE_SOFT = new Color(255, 247, 237);       // Orange 50
    public static final Color ORANGE_TEXT = new Color(154, 52, 18);         // Orange 800

    public static final Color ROSE = new Color(225, 29, 72);                // Rose 600 (QUIZ)
    public static final Color ROSE_SOFT = new Color(255, 241, 242);         // Rose 50
    public static final Color ROSE_TEXT = new Color(159, 18, 57);           // Rose 800

    // Skala tipografi konsisten
    private static final String FONT_FAMILY = resolveFontFamily();
    private static final String MONO_FAMILY = resolveMonoFamily();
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

    private StudyMateTheme() {
    }

    private static String resolveFontFamily() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return "Segoe UI";
        }
        return "SansSerif";
    }

    private static String resolveMonoFamily() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return "Consolas";
        }
        return Font.MONOSPACED;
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
        UIManager.put("OptionPane.background", BG_SURFACE);
        UIManager.put("Panel.background", BG_CANVAS);
        UIManager.put("ToolTip.font", FONT_CAPTION);
        UIManager.put("ToolTip.background", SIDEBAR_BG);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(5, 9, 5, 9));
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
        if (jenis == null || jenis.trim().isEmpty()) {
            return "-";
        }
        if ("SEMUA".equalsIgnoreCase(jenis.trim())) {
            return "Semua Jenis";
        }
        return JenisSesi.fromDatabase(jenis).getLabelTampil();
    }

    // Border membulat halus untuk input dan kartu ringan
    public static class RoundedLineBorder extends AbstractBorder {
        private final Color color;
        private final int thickness;
        private final int radius;
        private final Insets insets;

        public RoundedLineBorder(Color color, int thickness, int radius, Insets padding) {
            this.color = color;
            this.thickness = thickness;
            this.radius = radius;
            this.insets = new Insets(
                    padding.top + thickness,
                    padding.left + thickness,
                    padding.bottom + thickness,
                    padding.right + thickness
            );
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(thickness));
            int offset = thickness / 2;
            g2.drawRoundRect(
                    x + offset,
                    y + offset,
                    width - thickness - 1,
                    height - thickness - 1,
                    radius,
                    radius
            );
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return (Insets) insets.clone();
        }

        @Override
        public Insets getBorderInsets(Component c, Insets target) {
            target.top = insets.top;
            target.left = insets.left;
            target.bottom = insets.bottom;
            target.right = insets.right;
            return target;
        }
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
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });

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

        public boolean isErrorState() {
            return errorState;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Color bg = !isEnabled()
                    ? BG_SUBTLE
                    : (errorState ? new Color(255, 250, 250) : Color.WHITE);
            g2.setColor(bg);
            g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);

            g2.dispose();
            super.paintComponent(g);

            // Gambar placeholder jika input kosong
            if ((getText() == null || getText().isEmpty()) && placeholder != null && !placeholder.isEmpty()) {
                Graphics2D g2p = (Graphics2D) g.create();
                g2p.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2p.setFont(getFont());
                g2p.setColor(TEXT_PLACEHOLDER);
                Insets ins = getInsets();
                FontMetrics fm = g2p.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2p.drawString(placeholder, ins.left, y);
                g2p.dispose();
            }
        }

        @Override
        protected void paintBorder(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color borderCol;
            float strokeW = 1.2f;
            if (errorState) {
                borderCol = DANGER;
                strokeW = 1.8f;
            } else if (isFocusOwner()) {
                borderCol = PRIMARY;
                strokeW = 1.8f;
            } else if (hovered && isEnabled()) {
                borderCol = BORDER_HOVER;
            } else {
                borderCol = BORDER_INPUT;
            }

            g2.setColor(borderCol);
            g2.setStroke(new BasicStroke(strokeW));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 10, 10);
            g2.dispose();
        }
    }

    // Menambahkan styling konsisten pada JTextField biasa dengan border membulat & highlight saat fokus
    public static void styleTextField(JTextField field) {
        if (field instanceof ModernTextField) {
            return;
        }
        field.setFont(FONT_BODY);
        field.setForeground(TEXT_PRIMARY);
        field.setBackground(Color.WHITE);
        field.setCaretColor(PRIMARY);
        field.setPreferredSize(new Dimension(field.getPreferredSize().width, 38));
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
        if (comp instanceof ModernTextField) {
            ((ModernTextField) comp).setErrorState(false);
            return;
        }
        comp.setBorder(new RoundedLineBorder(BORDER_INPUT, 1, 10, new Insets(6, 10, 6, 10)));
    }

    public static void setFieldFocusBorder(JComponent comp) {
        if (comp instanceof ModernTextField) {
            ((ModernTextField) comp).setErrorState(false);
            return;
        }
        comp.setBorder(new RoundedLineBorder(PRIMARY, 2, 10, new Insets(5, 9, 5, 9)));
    }

    public static void setFieldErrorBorder(JComponent comp) {
        if (comp instanceof ModernTextField) {
            ((ModernTextField) comp).setErrorState(true);
            return;
        }
        comp.setBorder(new RoundedLineBorder(DANGER, 2, 10, new Insets(5, 9, 5, 9)));
    }

    // UI kustom JComboBox modern tanpa tombol kotak Windows/Metal klasik
    private static class ModernComboBoxUI extends BasicComboBoxUI {
        private boolean hovered = false;

        @Override
        protected void installListeners() {
            super.installListeners();
            comboBox.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    comboBox.repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    comboBox.repaint();
                }
            });
            comboBox.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    comboBox.repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    comboBox.repaint();
                }
            });
        }

        @Override
        protected JButton createArrowButton() {
            JButton btn = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth();
                    int h = getHeight();
                    int cx = w / 2;
                    int cy = h / 2;
                    g2.setColor(comboBox.isEnabled() ? TEXT_SECONDARY : TEXT_PLACEHOLDER);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                    g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                    g2.dispose();
                }
            };
            btn.setBorder(BorderFactory.createEmptyBorder());
            btn.setContentAreaFilled(false);
            btn.setFocusPainted(false);
            btn.setOpaque(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return btn;
        }

        @Override
        protected ComboPopup createPopup() {
            BasicComboPopup popup = new BasicComboPopup(comboBox) {
                @Override
                protected JScrollPane createScroller() {
                    JScrollPane sc = super.createScroller();
                    sc.setBorder(BorderFactory.createEmptyBorder());
                    sc.getVerticalScrollBar().setUI(new ModernScrollBarUI());
                    sc.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
                    return sc;
                }
            };
            popup.setBorder(BorderFactory.createLineBorder(BORDER_SOFT, 1));
            return popup;
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(c.isEnabled() ? Color.WHITE : BG_SUBTLE);
            g2.fillRoundRect(1, 1, c.getWidth() - 2, c.getHeight() - 2, 10, 10);

            Color borderCol = comboBox.isFocusOwner()
                    ? PRIMARY
                    : (hovered && c.isEnabled() ? BORDER_HOVER : BORDER_INPUT);
            float strokeW = comboBox.isFocusOwner() ? 1.8f : 1.2f;
            g2.setColor(borderCol);
            g2.setStroke(new BasicStroke(strokeW));
            g2.drawRoundRect(1, 1, c.getWidth() - 3, c.getHeight() - 3, 10, 10);
            g2.dispose();

            Rectangle r = rectangleForCurrentValue();
            paintCurrentValue(g, r, false);
        }

        @Override
        public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
            ListCellRenderer<Object> renderer = comboBox.getRenderer();
            Component c = renderer.getListCellRendererComponent(
                    listBox, comboBox.getSelectedItem(), -1, false, false
            );
            c.setFont(comboBox.getFont());
            if (c instanceof JComponent) {
                ((JComponent) c).setOpaque(false);
            }
            c.setForeground(comboBox.isEnabled() ? TEXT_PRIMARY : TEXT_MUTED);
            currentValuePane.paintComponent(
                    g, c, comboBox, bounds.x + 2, bounds.y + 1, bounds.width - 4, bounds.height - 2, true
            );
        }
    }

    // Menambahkan styling modern pada JComboBox
    public static void styleComboBox(JComboBox<?> combo) {
        combo.setFont(FONT_BODY);
        combo.setForeground(TEXT_PRIMARY);
        combo.setBackground(Color.WHITE);
        combo.setOpaque(false);
        combo.setUI(new ModernComboBoxUI());
        combo.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 4));
        combo.setPreferredSize(new Dimension(Math.max(120, combo.getPreferredSize().width + 18), 36));
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setFont(FONT_BODY);
                lbl.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                if (index >= 0) {
                    lbl.setOpaque(true);
                    lbl.setBackground(isSelected ? PRIMARY_SOFT : Color.WHITE);
                    lbl.setForeground(isSelected ? PRIMARY : TEXT_PRIMARY);
                } else {
                    lbl.setOpaque(false);
                    lbl.setForeground(TEXT_PRIMARY);
                }
                return lbl;
            }
        });
    }

    // Renderer ComboBox khusus Jenis Sesi dengan indikator titik warna
    public static void applyJenisSesiComboRenderer(JComboBox<String> combo) {
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                String raw = (value == null) ? "" : value.toString();
                lbl.setFont(FONT_BODY);
                lbl.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                lbl.setIconTextGap(8);

                if ("SEMUA".equalsIgnoreCase(raw)) {
                    lbl.setText("Semua Jenis");
                    lbl.setIcon(new DotIcon(TEXT_MUTED, 8));
                } else {
                    JenisSesi js = JenisSesi.fromDatabase(raw);
                    lbl.setText(js.getLabelTampil() + " (" + js.getKode() + ")");
                    lbl.setIcon(new DotIcon(colorForJenisSesi(js.getKode()), 9));
                }

                if (index >= 0) {
                    lbl.setOpaque(true);
                    lbl.setBackground(isSelected ? PRIMARY_SOFT : Color.WHITE);
                    lbl.setForeground(isSelected ? PRIMARY : TEXT_PRIMARY);
                } else {
                    lbl.setOpaque(false);
                    lbl.setForeground(TEXT_PRIMARY);
                }
                return lbl;
            }
        });
    }

    // Renderer ComboBox khusus Status (BELUM / SELESAI / SEMUA) dengan titik warna
    public static void applyStatusComboRenderer(JComboBox<String> combo) {
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                String raw = (value == null) ? "" : value.toString();
                lbl.setFont(FONT_BODY);
                lbl.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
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

                if (index >= 0) {
                    lbl.setOpaque(true);
                    lbl.setBackground(isSelected ? PRIMARY_SOFT : Color.WHITE);
                    lbl.setForeground(isSelected ? PRIMARY : TEXT_PRIMARY);
                } else {
                    lbl.setOpaque(false);
                    lbl.setForeground(TEXT_PRIMARY);
                }
                return lbl;
            }
        });
    }

    // Ikon titik warna bulat kecil untuk renderer dropdown & legenda
    public static class DotIcon implements Icon {
        private final Color color;
        private final int size;

        public DotIcon(Color color, int size) {
            this.color = color;
            this.size = size;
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
            g2.setColor(color);
            g2.fillOval(x, y, size, size);
            g2.dispose();
        }
    }

    // Scrollbar modern tipis dan membulat tanpa tombol panah lawas
    private static class ModernScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(148, 163, 184, 150);
            thumbDarkShadowColor = thumbColor;
            thumbHighlightColor = thumbColor;
            thumbLightShadowColor = thumbColor;
            trackColor = new Color(0, 0, 0, 0);
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return createZeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return createZeroButton();
        }

        private JButton createZeroButton() {
            JButton btn = new JButton();
            btn.setPreferredSize(new Dimension(0, 0));
            btn.setMinimumSize(new Dimension(0, 0));
            btn.setMaximumSize(new Dimension(0, 0));
            return btn;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            // Track transparan agar minimalis
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isThumbRollover() ? new Color(100, 116, 139, 190) : new Color(148, 163, 184, 130));
            g2.fillRoundRect(
                    thumbBounds.x + 1,
                    thumbBounds.y + 1,
                    Math.max(4, thumbBounds.width - 2),
                    Math.max(4, thumbBounds.height - 2),
                    8,
                    8
            );
            g2.dispose();
        }
    }

    // Menambahkan styling modern pada JScrollPane agar border rapi dan scroll halus
    public static void styleScrollPane(JScrollPane scrollPane) {
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_SOFT, 1));
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(16);
        scrollPane.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        scrollPane.getHorizontalScrollBar().setUI(new ModernScrollBarUI());
        scrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(9, 0));
        scrollPane.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 9));
    }

    // Menambahkan styling modern pada JScrollPane transparan (untuk scroll halaman/konten kartu)
    public static void stylePageScrollPane(JScrollPane scrollPane) {
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        scrollPane.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        scrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(9, 0));
        scrollPane.getVerticalScrollBar().setOpaque(false);
    }

    // Helper pembuat header bagian form yang rapi dengan nomor langkah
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

    // Menambahkan styling modern pada JTable beserta header dan zebra stripes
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

    // Renderer badge berwarna (pill) yang langsung menggambar pill secara native di JTable (cepat & anti-blank)
    public static class BadgeCellRenderer extends DefaultTableCellRenderer {
        private final boolean modeStatus;
        private Color pillBg = BG_SUBTLE;
        private Color pillFg = TEXT_SECONDARY;
        private Color cellBg = Color.WHITE;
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
                    pillBg = SUCCESS_SOFT;
                    pillFg = SUCCESS_TEXT;
                    pillText = "SELESAI";
                } else if (teks.toUpperCase().contains("TERLAMBAT")) {
                    pillBg = DANGER_SOFT;
                    pillFg = DANGER_TEXT;
                    pillText = "TERLAMBAT";
                } else {
                    pillBg = WARNING_SOFT;
                    pillFg = WARNING_TEXT;
                    pillText = "BELUM";
                }
            } else {
                JenisSesi js = JenisSesi.fromDatabase(teks);
                pillBg = softColorForJenisSesi(js.getKode());
                pillFg = textColorForJenisSesi(js.getKode());
                pillText = js.getLabelTampil().toUpperCase();
            }

            cellBg = isSelected ? PRIMARY_SOFT : (row % 2 == 0 ? Color.WHITE : BG_SUBTLE);
            setBackground(cellBg);
            setForeground(pillFg);
            setText("");
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Latar sel tabel
            g2.setColor(cellBg);
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Ukuran & posisi pill tepat di tengah sel
            g2.setFont(FONT_BADGE);
            FontMetrics fm = g2.getFontMetrics();
            int textW = fm.stringWidth(pillText);
            int pillW = Math.min(getWidth() - 10, textW + 18);
            int pillH = 22;
            int px = (getWidth() - pillW) / 2;
            int py = (getHeight() - pillH) / 2;

            g2.setColor(pillBg);
            g2.fillRoundRect(px, py, pillW, pillH, pillH, pillH);

            g2.setColor(pillFg);
            int tx = px + (pillW - textW) / 2;
            int ty = py + (pillH - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(pillText, tx, ty);

            g2.dispose();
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

    // Panel kartu dengan sudut membulat, bayangan lembut, dan border tipis modern
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private Color borderColor;

        public RoundedPanel() {
            this(14, BG_SURFACE, BORDER_SOFT);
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
            int w = getWidth();
            int h = getHeight();

            // Garis bayangan lembut di tepi bawah untuk kedalaman visual kartu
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

    // Variasi tombol modern
    public enum ButtonVariant {
        PRIMARY,
        SECONDARY,
        SUCCESS,
        DANGER,
        CHIP
    }

    // Tombol kustom modern dengan efek hover, pressed, selected chip, sudut membulat, dan dukungan disabled state
    public static class ModernButton extends JButton {
        private final ButtonVariant variant;
        private boolean hovered = false;
        private boolean pressed = false;
        private boolean selectedChip = false;

        public ModernButton(String text, ButtonVariant variant) {
            super(text);
            this.variant = variant;
            setFont(variant == ButtonVariant.CHIP ? FONT_LABEL : FONT_BODY_BOLD);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if (variant == ButtonVariant.CHIP) {
                setMargin(new Insets(4, 9, 4, 9));
            } else {
                setMargin(new Insets(8, 15, 8, 15));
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
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (isEnabled()) {
                        pressed = true;
                        repaint();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        public void setSelectedChip(boolean selected) {
            if (this.selectedChip != selected) {
                this.selectedChip = selected;
                repaint();
            }
        }

        public boolean isSelectedChip() {
            return selectedChip;
        }

        private void applyForeground() {
            switch (variant) {
                case PRIMARY:
                case SUCCESS:
                case DANGER:
                    setForeground(Color.WHITE);
                    break;
                case CHIP:
                    setForeground(selectedChip ? Color.WHITE : PRIMARY);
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
                pressed = false;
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
                        bg = pressed ? PRIMARY_PRESSED : (hovered ? PRIMARY_HOVER : PRIMARY);
                        fg = Color.WHITE;
                        break;
                    case SUCCESS:
                        bg = pressed ? SUCCESS_PRESSED : (hovered ? SUCCESS_HOVER : SUCCESS);
                        fg = Color.WHITE;
                        break;
                    case DANGER:
                        bg = pressed ? DANGER_PRESSED : (hovered ? DANGER_HOVER : DANGER);
                        fg = Color.WHITE;
                        break;
                    case CHIP:
                        if (selectedChip) {
                            bg = pressed ? PRIMARY_PRESSED : (hovered ? PRIMARY_HOVER : PRIMARY);
                            border = PRIMARY;
                            fg = Color.WHITE;
                        } else {
                            bg = pressed ? new Color(199, 210, 254) : (hovered ? new Color(224, 231, 255) : PRIMARY_SOFT);
                            border = new Color(199, 210, 254);
                            fg = PRIMARY;
                        }
                        break;
                    case SECONDARY:
                    default:
                        bg = pressed ? BORDER_SOFT : (hovered ? BG_SUBTLE : Color.WHITE);
                        border = hovered ? BORDER_HOVER : BORDER_INPUT;
                        fg = TEXT_PRIMARY;
                        break;
                }
            }

            int arc = (variant == ButtonVariant.CHIP) ? 16 : 10;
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

    // Warna aksen konsisten untuk setiap jenis sesi
    public static Color colorForJenisSesi(String jenis) {
        switch (JenisSesi.fromDatabase(jenis)) {
            case PRAKTIKUM:
                return TEAL;
            case REVIEW_UJIAN:
                return PURPLE;
            case TUGAS:
                return ORANGE;
            case QUIZ:
                return ROSE;
            case TEORI:
            default:
                return INFO;
        }
    }

    // Warna latar pill lembut untuk setiap jenis sesi
    public static Color softColorForJenisSesi(String jenis) {
        switch (JenisSesi.fromDatabase(jenis)) {
            case PRAKTIKUM:
                return TEAL_SOFT;
            case REVIEW_UJIAN:
                return PURPLE_SOFT;
            case TUGAS:
                return ORANGE_SOFT;
            case QUIZ:
                return ROSE_SOFT;
            case TEORI:
            default:
                return INFO_SOFT;
        }
    }

    // Warna teks pill kontras tinggi untuk setiap jenis sesi
    public static Color textColorForJenisSesi(String jenis) {
        switch (JenisSesi.fromDatabase(jenis)) {
            case PRAKTIKUM:
                return TEAL_TEXT;
            case REVIEW_UJIAN:
                return PURPLE_TEXT;
            case TUGAS:
                return ORANGE_TEXT;
            case QUIZ:
                return ROSE_TEXT;
            case TEORI:
            default:
                return INFO_TEXT;
        }
    }
}
