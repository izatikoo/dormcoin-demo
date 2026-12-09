// Theme.java
// DormCoin design system applied to the Swing UI.
//
// Central place for the design tokens and shared styled components so every
// screen (LoginFrame, MainFrame, BudgetPanel, GoalPanel, AdvisorPanel) reads
// as one system: warm cream canvas, white rounded cards, flat colors,
// pill buttons, no shadows.
//
// Palette comes from the DormCoin logo: warm cream, deep navy, sky blue,
// coral red, warm gold and mint green.

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;

public final class Theme {

    // ---------- Colors (from the DormCoin logo) ----------
    public static final Color CREAM     = new Color(0xFAF7F0);  // Warm Cream - page canvas
    public static final Color WHITE     = new Color(0xFFFFFF);  // Pure White - elevated cards / nav pill
    public static final Color INK       = new Color(0x1E2B3C);  // Deep Navy  - primary text & borders
    public static final Color SKY       = new Color(0x6BB5E8);  // Sky Blue   - balance / info accent
    public static final Color CORAL     = new Color(0xF47B73);  // Coral Red  - expense / main action
    public static final Color GOLD      = new Color(0xF7C643);  // Warm Gold  - coin / count accent
    public static final Color MINT      = new Color(0x34B78F);  // Mint Green - income / success accent

    // convenience aliases (older panels still reference these names)
    public static final Color GREEN     = MINT;
    public static final Color BLUE      = SKY;
    public static final Color YELLOW    = GOLD;

    public static final Color STONE     = new Color(0x6B7686);  // muted navy-gray labels
    public static final Color SANDSTONE = new Color(0xEFEBE2);  // recessed inputs / tracks
    public static final Color HAIRLINE  = new Color(0xE4DFD4);  // subtle card borders

    // ---------- Category styles (emoji + color), shared by the donut
    // chart, category rows and all dropdowns ----------
    public static final String[] CATEGORY_NAMES = {
        "Food & Drinks", "Transport", "Books & Study", "Rent & Dorm",
        "Shopping", "Entertainment", "Allowance", "Bonus", "Side Income",
        "Savings", "Other"
    };
    public static final String[] CATEGORY_EMOJIS = {
        "\uD83C\uDF54", "\uD83D\uDE97", "\uD83D\uDCDA", "\uD83C\uDFE0",
        "\uD83D\uDED2", "\uD83C\uDFAC", "\uD83D\uDCB0", "\uD83C\uDF81", "\uD83D\uDCB5",
        "\uD83C\uDFE6", "\uD83D\uDCE6"
    };
    public static final Color[] CATEGORY_COLORS = {
        new Color(0xF47B73),  // Food - Coral
        new Color(0x34B78F),  // Transport - Mint
        new Color(0xF7C643),  // Books & Study - Gold
        new Color(0x6BB5E8),  // Rent & Dorm - Sky
        new Color(0xFFAB76),  // Shopping - Peach
        new Color(0xB39DDB),  // Entertainment - Lavender
        new Color(0x4DB6AC),  // Allowance - Teal
        new Color(0x9CCC65),  // Bonus - Light Green
        new Color(0x7986CB),  // Side Income - Indigo
        new Color(0x34B78F),  // Savings - Mint Green
        new Color(0x90A4AE)   // Other - Slate
    };

    // Emoji + color for one category name (falls back to Other).
    public static String categoryEmoji(String name) {
        for (int i = 0; i < CATEGORY_NAMES.length; i++) {
            if (CATEGORY_NAMES[i].equalsIgnoreCase(name)) return CATEGORY_EMOJIS[i];
        }
        return CATEGORY_EMOJIS[CATEGORY_EMOJIS.length - 1];
    }

    public static Color categoryColor(String name) {
        for (int i = 0; i < CATEGORY_NAMES.length; i++) {
            if (CATEGORY_NAMES[i].equalsIgnoreCase(name)) return CATEGORY_COLORS[i];
        }
        return CATEGORY_COLORS[CATEGORY_COLORS.length - 1];
    }

    // The dropdown options shared by Transaction and Budget panels.
    public static final String[] DROPDOWN_CATEGORIES = {
        "Food & Drinks", "Transport", "Books & Study", "Rent & Dorm",
        "Shopping", "Entertainment", "Savings", "Other"
    };

    // ---------- Radii ----------
    public static final int RADIUS_PILL = 50;   // nav / cards / buttons
    public static final int RADIUS_SMALL = 20;  // dense data rows / tables

    private static Font regular;   // body text
    private static Font medium;    // medium weight text
    private static Font display;   // bold display font for hero headings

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

    // Expressive display font for hero headings (Avenir Next / Helvetica
    // Neue / Georgia, bold) in deep navy - high readability, never tiny.
    public static Font fontDisplay(int size) {
        return display.deriveFont(Font.BOLD, (float) size);
    }

    // Loads the DormCoin logo (Image.jpeg) RETINA-SHARP: the full-
    // resolution BufferedImage is kept in memory and drawn at paint time
    // with bicubic interpolation, so macOS Retina displays get a crisp
    // render instead of a pre-downscaled pixelated ImageIcon. Aspect
    // ratio is preserved and the background is transparent.
    // Checks project root AND src/ so it loads from any working directory.
    private static java.awt.image.BufferedImage logoImage;

    public static JComponent loadLogo(int height) {
        // load the full-resolution image ONCE, cached outside paint code
        // (guarded so concurrent first paints cannot double-load)
        if (logoImage == null) {
            synchronized (Theme.class) {
                if (logoImage == null) {
                    String[] candidates = { "Image.jpeg", "src/Image.jpeg",
                            "../Image.jpeg", "dormcoin_logo.png",
                            "src/dormcoin_logo.png", "../dormcoin_logo.png" };
                    for (String path : candidates) {
                        File f = new File(path);
                        if (f.exists()) {
                            try {
                                logoImage = javax.imageio.ImageIO.read(f);
                                break;
                            } catch (java.io.IOException e) {
                                // try the next candidate path
                            }
                        }
                    }
                }
            }
        }

        final int targetH = height;
        if (logoImage != null) {
            // transparent holder; the full-res image is drawn fresh on every
            // paint with quality hints - sharp at any screen DPI
            JComponent holder = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    if (logoImage == null) return;
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                            RenderingHints.VALUE_RENDER_QUALITY);
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    // scale to target height, keep aspect ratio
                    int imgW = logoImage.getWidth(), imgH = logoImage.getHeight();
                    int drawH = targetH;
                    int drawW = Math.max(1, Math.round((float) imgW * drawH / imgH));
                    g2.drawImage(logoImage,
                            (getWidth() - drawW) / 2, (getHeight() - drawH) / 2,
                            drawW, drawH, null);
                    g2.dispose();
                }
            };
            holder.setOpaque(false);  // blends with the card / navbar
            int imgW = logoImage.getWidth(), imgH = logoImage.getHeight();
            int drawW = Math.max(1, Math.round((float) imgW * targetH / imgH));
            holder.setPreferredSize(new Dimension(drawW, targetH));
            return holder;
        }
        // fallback: a drawn DormCoin coin (warm gold circle, navy D)
        JComponent coin = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int s = Math.min(getWidth(), getHeight());
                int x = (getWidth() - s) / 2, y = (getHeight() - s) / 2;
                g2.setColor(GOLD);
                g2.fillOval(x, y, s, s);
                g2.setColor(new Color(0xE0A928));  // darker gold rim
                g2.fillOval(x + s / 8, y + s / 8, s * 3 / 4, s * 3 / 4);
                g2.setColor(GOLD);
                g2.fillOval(x + s / 5, y + s / 5, s * 3 / 5, s * 3 / 5);
                g2.setColor(INK);
                g2.setFont(fontDisplay((int) (s * 0.45)));
                FontMetrics fm = g2.getFontMetrics();
                String d = "D";
                g2.drawString(d, x + (s - fm.stringWidth(d)) / 2,
                        y + (s + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        coin.setOpaque(false);
        coin.setPreferredSize(new Dimension(
                Math.round(height * 1.4f), height));  // matches logo aspect
        return coin;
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
        // display font: first bold modern sans available, else Georgia serif
        display = pickFamily(new String[]{"Avenir Next", "Helvetica Neue", "Arial"});
        if (display == null) {
            display = pickFamily(new String[]{"Georgia"});
        }
        if (display == null) {
            display = regular;
        }
    }

    // returns a bold font of the first installed family, or null
    private static Font pickFamily(String[] families) {
        for (String family : families) {
            for (String f : GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getAvailableFontFamilyNames()) {
                if (f.equals(family)) {
                    return new Font(family, Font.BOLD, 15);
                }
            }
        }
        return null;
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

    // Filled pill with CENTERED text (used on the login card).
    public static JButton centeredPill(String text, Color bg, Color fg) {
        JButton button = pill(text, bg, fg, null);
        button.setHorizontalAlignment(SwingConstants.CENTER);
        return button;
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
