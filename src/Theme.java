// Theme.java
// MindMarket design system (see STYLE_GUIDE.md) applied to the Swing UI.
//
// Central place for the design tokens and shared styled components so every
// screen (LoginFrame, MainFrame, BudgetPanel, GoalPanel, AdvisorPanel) reads
// as one system: cream canvas, white pill surfaces, flat colors, no shadows.
//
// Fonts: Inter weights 400/500 are loaded from fonts/Inter-Regular.ttf and
// fonts/Inter-Medium.ttf if present; otherwise it falls back to an installed
// Inter family, then SansSerif. Drop the Google Fonts TTFs into a fonts/
// folder next to the project root to get the exact typeface.

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;

public final class Theme {

    // ---------- Colors (from STYLE_GUIDE.md) ----------
    public static final Color CREAM     = new Color(0xF5F1E4);  // Cream Paper - page canvas
    public static final Color WHITE     = new Color(0xFFFFFF);  // Pure White  - elevated cards / nav pill
    public static final Color INK       = new Color(0x2C2E2A);  // Ink Black   - primary text & borders
    public static final Color STONE     = new Color(0x80827F);  // Stone Gray  - muted labels
    public static final Color SANDSTONE = new Color(0xE0DBCE);  // Sandstone   - recessed inputs / tracks
    public static final Color HAIRLINE  = new Color(0xD5D5D4);  // Hairline Mist - subtle borders
    public static final Color GREEN     = new Color(0x8ED462);  // Fresh Grass - structural accent
    public static final Color BLUE      = new Color(0x2BA0FF);  // Sky Pop     - decorative dot
    public static final Color CORAL     = new Color(0xFF705D);  // Coral Pop   - main action
    public static final Color YELLOW    = new Color(0xF5E211);  // Sunshine Pop- warm accent

    // ---------- Radii ----------
    public static final int RADIUS_PILL = 50;   // nav / cards / buttons
    public static final int RADIUS_SMALL = 20;  // dense data rows / tables

    private static Font regular;   // Inter 400
    private static Font medium;    // Inter 500

    private Theme() {}

    // ---------- Setup ----------
    // Call once at startup (main method) before any window is shown.
    public static void init() {
        loadInter();
        applyUiDefaults();
    }

    public static Font font(int size) {
        return regular.deriveFont((float) size);
    }

    public static Font fontMedium(int size) {
        return medium.deriveFont((float) size);
    }

    // Inter 400/500: prefer bundled TTFs, then a system-installed Inter,
    // then SansSerif so the app always builds and runs.
    private static void loadInter() {
        regular = loadTtf("fonts/Inter-Regular.ttf");
        medium = loadTtf("fonts/Inter-Medium.ttf");
        if (regular == null || medium == null) {
            String family = "SansSerif";
            for (String f : GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getAvailableFontFamilyNames()) {
                if (f.equals("Inter")) { family = "Inter"; break; }
            }
            if (regular == null) regular = new Font(family, Font.PLAIN, 15);
            if (medium == null) medium = regular;
        }
    }

    private static Font loadTtf(String path) {
        // check both the project root and the src folder
        for (String base : new String[] {".", "src"}) {
            File file = new File(base, path);
            if (file.exists()) {
                try {
                    Font f = Font.createFont(Font.TRUETYPE_FONT, file);
                    GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
                    return f;
                } catch (Exception ignored) {
                    // fall through to the next candidate / fallback
                }
            }
        }
        return null;
    }

    private static void applyUiDefaults() {
        UIManager.put("Label.font", font(15));
        UIManager.put("Label.foreground", INK);
        UIManager.put("Button.font", fontMedium(15));
        UIManager.put("Button.foreground", INK);
        UIManager.put("TextField.font", font(15));
        UIManager.put("TextField.foreground", INK);
        UIManager.put("PasswordField.font", font(15));
        UIManager.put("PasswordField.foreground", INK);
        UIManager.put("TextArea.font", font(15));
        UIManager.put("TextArea.foreground", INK);
        UIManager.put("TitledBorder.font", fontMedium(15));
        UIManager.put("OptionPane.messageFont", font(15));
        UIManager.put("OptionPane.buttonFont", fontMedium(15));
        // dialogs sit on the cream canvas too, with ink text - no shadows
        UIManager.put("OptionPane.background", CREAM);
        UIManager.put("Panel.background", CREAM);
        UIManager.put("OptionPane.messageForeground", INK);
        UIManager.put("OptionPane.errorForeground", CORAL);
    }

    // ---------- Shared styled components ----------

    // Flat rounded surface: white card on cream, or cream pill on white.
    // Elevation comes from surface color + hairline only - never shadows.
    public static JPanel surface(Color bg, int radius, boolean hairlineBorder) {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(),
                        radius, radius));
                if (hairlineBorder) {
                    g2.setColor(HAIRLINE);
                    g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1,
                            radius, radius));
                }
                g2.dispose();
            }
        };
        panel.setBackground(bg);
        panel.setOpaque(false);
        return panel;
    }

    // White rounded card (the default elevated surface).
    public static JPanel card() {
        return surface(WHITE, RADIUS_PILL, false);
    }

    // Pill button: flat rounded fill, optional chromatic action dot on the
    // right edge (Sky Pop / Fresh Grass / Coral Pop), exactly one accent.
    public static JButton pill(String text, Color bg, Color fg, Color dot) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), RADIUS_PILL, RADIUS_PILL);
                if (dot != null && getIcon() != null) {
                    // repaint the icon antialiased (circle dot affordance)
                    getIcon().paintIcon(this, g2,
                            getWidth() - getIcon().getIconWidth() - 14,
                            (getHeight() - getIcon().getIconHeight()) / 2);
                }
                g2.dispose();
                // draw text without the default icon handling
                FontMetrics fm = g.getFontMetrics(getFont());
                int textX = 20;
                if (getIcon() != null) textX += getIcon().getIconWidth() + 8;
                g.setColor(getForeground());
                g.drawString(getText(), textX,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            }
            @Override
            protected void paintBorder(Graphics g) {
                if (dot == null) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(HAIRLINE);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1,
                            RADIUS_PILL, RADIUS_PILL);
                    g2.dispose();
                }
            }
        };
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFont(fontMedium(15));
        button.setBorder(BorderFactory.createEmptyBorder(11, 20, 11, 20));
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (dot != null) {
            button.setIcon(circleIcon(dot, 10));
            button.setHorizontalTextPosition(SwingConstants.LEFT);
        }
        return button;
    }

    // Light ghost pill (nav / secondary actions). The chromatic dot
    // parameter is kept for older callers but is no longer drawn, so the
    // dot never overlaps the button text.
    public static JButton ghostPill(String text, Color dot) {
        return pill(text, WHITE, INK, null);
    }

    // Filled action pill - coral for the main action, no dot.
    public static JButton actionPill(String text) {
        return pill(text, CORAL, WHITE, null);
    }

    // Circular accent button (e.g. the Fresh Grass green menu button).
    public static JButton circleButton(Color fill, Color iconColor, int diameter) {
        JButton button = new JButton("≡") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(fill);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.setColor(iconColor);
                int barWidth = Math.max(10, getWidth() / 3);
                int x = (getWidth() - barWidth) / 2;
                g2.fillRect(x, getHeight() / 2 - 5, barWidth, 2);
                g2.fillRect(x, getHeight() / 2 - 1, barWidth, 2);
                g2.fillRect(x, getHeight() / 2 + 3, barWidth, 2);
                g2.dispose();
            }
            @Override
            protected void paintBorder(Graphics g) {}
        };
        button.setPreferredSize(new Dimension(diameter, diameter));
        button.setBackground(fill);
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    // Small circular color dot used as an action affordance inside pills.
    public static Icon circleIcon(Color color, int size) {
        return new Icon() {
            public int getIconWidth() { return size; }
            public int getIconHeight() { return size; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(x, y, size, size);
                g2.dispose();
            }
        };
    }

    // Recessed sandstone input: flat fill, ink text, no heavy borders.
    public static void styleInput(JTextField field) {
        field.setBackground(SANDSTONE);
        field.setForeground(INK);
        field.setCaretColor(INK);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(HAIRLINE),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        field.setFont(font(15));
    }

    // Muted secondary label in Stone Gray.
    public static JLabel mutedLabel(String text, int size) {
        JLabel label = new JLabel(text);
        label.setForeground(STONE);
        label.setFont(font(size));
        return label;
    }
}
