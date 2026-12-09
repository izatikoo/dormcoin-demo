// BreakdownPanel.java
// Dedicated "Transactions Breakdown" screen, opened by the Transactions
// button in the top navbar, with a "Back to Dashboard" pill.
//
// Contents (all DormCoin-themed):
//   - Total Expense / Total Income summary cards
//   - Expense / Income pill toggles that switch the chart + list below
//   - a custom Graphics2D anti-aliased DONUT chart of each category's
//     share, with white circular emoji badges on the outer ring of each
//     slice (system emoji font, no image files needed)
//   - one row per active category: [colored circle + emoji], name,
//     color-coded progress bar, rounded % pill, RM total
//   - the full transaction history underneath
//
// Pure Java: plain arrays + counters from FinanceSystem/FileManager,
// custom exceptions only, no java.util collections.

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.util.Calendar;   // allowed: java.util.Date/Calendar for pickers

public class BreakdownPanel extends JPanel {

    // true = show EXPENSES, false = show INCOME
    private boolean showingExpense = true;

    private FinanceSystem financeSystem;
    private FileManager fileManager;
    private Runnable backAction;      // returns to the dashboard card

    // ---------- summary cards ----------
    private JLabel expenseValue;
    private JLabel incomeValue;

    // ---------- toggle pills ----------
    private JButton expenseToggle;
    private JButton incomeToggle;

    // ---------- chart + rows ----------
    private DonutChart donutChart;
    private JPanel rowsPanel;
    private JTextArea historyArea;

    // categories that currently have money in them, biggest share first
    private String[] activeNames = new String[0];
    private double[] activeTotals = new double[0];
    private double grandTotal = 0;

    public BreakdownPanel(FinanceSystem financeSystem, FileManager fileManager,
                          Runnable backAction) {
        this.financeSystem = financeSystem;
        this.fileManager = fileManager;
        this.backAction = backAction;

        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);
        refreshData();
    }

    // ---------- top bar: back button + title ----------
    private JPanel buildTopBar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.CREAM);
        // 18px top margin under the navbar, 16px bottom margin between the
        // subtitle and the summary cards
        top.setBorder(new EmptyBorder(18, 32, 16, 32));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 4));
        titles.setOpaque(false);
        JLabel title = new JLabel("Transactions Breakdown");
        title.setFont(Theme.fontDisplay(26));
        title.setForeground(Theme.INK);
        titles.add(title);
        titles.add(Theme.mutedLabel(
                "Where your money goes - expenses and income by category", 14));
        top.add(titles, BorderLayout.CENTER);
        return top;
    }

    // ---------- middle: summary cards + toggles, then chart + rows ----------
    private JPanel buildContent() {
        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(Theme.CREAM);
        // 16px top gap after the toggles, generous side/bottom padding
        content.setBorder(new EmptyBorder(16, 32, 28, 32));

        // summary card row: Total Expense | Total Income, then the
        // toggle pills on their own line BELOW the cards (18px gap),
        // then a 16px gap before the chart / rows cards
        JPanel summary = new JPanel(new BorderLayout(16, 18));
        summary.setOpaque(false);

        JPanel cards = new JPanel(new GridLayout(1, 2, 16, 0));
        cards.setOpaque(false);
        expenseValue = summaryCard(cards, "TOTAL EXPENSE", Theme.CORAL, Color.WHITE);
        incomeValue = summaryCard(cards, "TOTAL INCOME", Theme.MINT, Color.WHITE);
        summary.add(cards, BorderLayout.CENTER);

        // toggle pills below the cards, 10px horizontal gap between them
        JPanel toggles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        toggles.setOpaque(false);
        expenseToggle = Theme.actionPill("Expense");
        incomeToggle = Theme.ghostPill("Income", Theme.SKY);
        expenseToggle.addActionListener(e -> switchType(true));
        incomeToggle.addActionListener(e -> switchType(false));
        toggles.add(expenseToggle);
        toggles.add(incomeToggle);
        summary.add(toggles, BorderLayout.SOUTH);

        content.add(summary, BorderLayout.NORTH);

        // chart card (left) is resizable with the window
        JPanel chartCard = Theme.card();
        chartCard.setLayout(new BorderLayout());
        chartCard.setBorder(new EmptyBorder(20, 20, 20, 20));
        donutChart = new DonutChart();
        // center the fixed-size chart inside the card
        JPanel chartHolder = new JPanel(new java.awt.FlowLayout(
                java.awt.FlowLayout.CENTER, 8, 8));
        chartHolder.setOpaque(false);
        chartHolder.add(donutChart);
        chartCard.add(chartHolder, BorderLayout.CENTER);

        // rows card (right): category progress rows
        JPanel rowsCard = Theme.card();
        rowsCard.setLayout(new BorderLayout());
        rowsCard.setBorder(new EmptyBorder(20, 24, 20, 24));
        JLabel rowsTitle = new JLabel("By category");
        rowsTitle.setFont(Theme.fontDisplay(18));
        rowsTitle.setForeground(Theme.INK);
        rowsCard.add(rowsTitle, BorderLayout.NORTH);
        rowsPanel = new JPanel();
        rowsPanel.setLayout(new BoxLayout(rowsPanel, BoxLayout.Y_AXIS));
        rowsPanel.setBackground(Theme.WHITE);
        rowsPanel.setBorder(new EmptyBorder(10, 0, 0, 0));
        // NO inner JScrollPane: the rows expand naturally and the single
        // outer page scroll handles all scrolling (fixes wheel trapping)
        rowsCard.add(rowsPanel, BorderLayout.CENTER);

        JPanel chartAndRows = new JPanel(new GridLayout(1, 2, 16, 0));
        chartAndRows.setOpaque(false);
        chartAndRows.add(chartCard);
        chartAndRows.add(rowsCard);
        content.add(chartAndRows, BorderLayout.CENTER);

        // ----- history card at the bottom -----
        JPanel historyCard = Theme.card();
        historyCard.setLayout(new BorderLayout(8, 8));
        historyCard.setBorder(new EmptyBorder(20, 24, 20, 24));
        JLabel histTitle = new JLabel("Transaction History");
        histTitle.setFont(Theme.fontDisplay(18));
        histTitle.setForeground(Theme.INK);
        historyCard.add(histTitle, BorderLayout.NORTH);

        historyArea = new JTextArea(10, 40);
        historyArea.setEditable(false);
        historyArea.setFont(Theme.font(13));
        historyArea.setBackground(Theme.WHITE);
        historyArea.setForeground(Theme.INK);
        historyArea.setLineWrap(true);
        historyArea.setWrapStyleWord(true);
        // NO inner JScrollPane: the area expands to fit all rows so the
        // outer page scroll is the only scroller (never trapped)
        historyCard.add(historyArea, BorderLayout.CENTER);

        content.add(historyCard, BorderLayout.SOUTH);
        return content;
    }

    // One solid-colored rounded summary card; returns the value label.
    private JLabel summaryCard(JPanel row, String title, Color fill, Color fg) {
        JPanel card = Theme.surface(fill, Theme.RADIUS_SMALL, false);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.fontMedium(13));
        titleLabel.setForeground(new Color(
                (fg.getRed() + Theme.CREAM.getRed()) / 2,
                (fg.getGreen() + Theme.CREAM.getGreen()) / 2,
                (fg.getBlue() + Theme.CREAM.getBlue()) / 2));

        JLabel value = new JLabel("RM 0.00");
        value.setFont(Theme.fontDisplay(30));
        value.setForeground(fg);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        row.add(card);
        return value;
    }

    // Switches between Expense and Income views - all UI work batched on
    // the EDT with a single revalidate/repaint pass.
    private void switchType(boolean expense) {
        SwingUtilities.invokeLater(() -> {
            showingExpense = expense;
            // highlight the active toggle
            expenseToggle.setBackground(expense ? Theme.CORAL : Theme.WHITE);
            expenseToggle.setForeground(expense ? Color.WHITE : Theme.INK);
            incomeToggle.setBackground(!expense ? Theme.MINT : Theme.WHITE);
            incomeToggle.setForeground(!expense ? Color.WHITE : Theme.INK);
            incomeToggle.setOpaque(false);
            refreshData();
        });
    }

    // Recomputes totals + category shares from the plain transaction array.
    public void refreshData() {
        String username = financeSystem.getCurrentUser() == null ? ""
                : financeSystem.getCurrentUser().getUsername();
        Transaction[] all = fileManager.getTransactions();
        int count = fileManager.getTransactionCount();

        double totalExpense = 0;
        double totalIncome = 0;

        // per-type category totals (plain parallel arrays, Theme table order)
        double[] expenseTotals = new double[Theme.CATEGORY_NAMES.length];
        double[] incomeTotals = new double[Theme.CATEGORY_NAMES.length];

        for (int i = 0; i < count; i++) {
            if (!all[i].getUsername().equalsIgnoreCase(username)) continue;
            double signed = all[i].getSignedAmount();  // polymorphic
            if (signed >= 0) {
                totalIncome += signed;
                incomeTotals[categoryIndex(all[i].getCategory())] += signed;
            } else {
                totalExpense += -signed;
                expenseTotals[categoryIndex(all[i].getCategory())] += -signed;
            }
        }

        expenseValue.setText("RM " + String.format("%.2f", totalExpense));
        incomeValue.setText("RM " + String.format("%.2f", totalIncome));

        // pick the totals for the active toggle
        double[] chosen = showingExpense ? expenseTotals : incomeTotals;
        grandTotal = showingExpense ? totalExpense : totalIncome;

        // keep only categories with money, sorted biggest share first
        int n = 0;
        for (int i = 0; i < chosen.length; i++) {
            if (chosen[i] > 0) n++;
        }
        activeNames = new String[n];
        activeTotals = new double[n];
        int idx = 0;
        for (int i = 0; i < chosen.length; i++) {
            if (chosen[i] > 0) {
                activeNames[idx] = Theme.CATEGORY_NAMES[i];
                activeTotals[idx] = chosen[i];
                idx++;
            }
        }
        // simple selection sort by total, descending
        for (int i = 0; i < n - 1; i++) {
            int best = i;
            for (int k = i + 1; k < n; k++) {
                if (activeTotals[k] > activeTotals[best]) best = k;
            }
            String tn = activeNames[i]; activeNames[i] = activeNames[best];
            activeNames[best] = tn;
            double tv = activeTotals[i]; activeTotals[i] = activeTotals[best];
            activeTotals[best] = tv;
        }

        donutChart.repaint();
        refreshRows();
        refreshHistory(username, all, count);
    }

    private int categoryIndex(String name) {
        for (int i = 0; i < Theme.CATEGORY_NAMES.length; i++) {
            if (Theme.CATEGORY_NAMES[i].equalsIgnoreCase(name)) return i;
        }
        return Theme.CATEGORY_NAMES.length - 1;  // Other
    }

    // ---------- category rows ----------
    private void refreshRows() {
        rowsPanel.removeAll();
        if (activeNames.length == 0) {
            JLabel empty = Theme.mutedLabel(
                    "No " + (showingExpense ? "expenses" : "income")
                    + " yet - add one from the dashboard below!", 14);
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            rowsPanel.add(empty);
        }
        for (int i = 0; i < activeNames.length; i++) {
            rowsPanel.add(categoryRow(activeNames[i], activeTotals[i]));
            rowsPanel.add(Box.createVerticalStrut(12));
        }
        rowsPanel.revalidate();
        rowsPanel.repaint();
    }

    // [colored circle + emoji] name, progress bar, % pill, RM total.
    private JPanel categoryRow(String name, double total) {
        int percent = grandTotal > 0 ? (int) Math.round((total / grandTotal) * 100) : 0;
        Color color = Theme.categoryColor(name);

        JPanel row = new JPanel(new BorderLayout(10, 4));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);

        // colored circle with the emoji inside
        JLabel circle = new JLabel(Theme.categoryEmoji(name)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        circle.setOpaque(false);
        circle.setForeground(Color.WHITE);
        circle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        circle.setPreferredSize(new Dimension(30, 30));
        circle.setHorizontalAlignment(SwingConstants.CENTER);
        top.add(circle);

        JLabel nameLabel = new JLabel(name);
        nameLabel.setFont(Theme.fontMedium(15));
        nameLabel.setForeground(Theme.INK);
        top.add(nameLabel);
        row.add(top, BorderLayout.NORTH);

        // right side: % pill + RM total
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(percentPill(percent, color));
        JLabel rm = new JLabel("RM " + String.format("%.2f", total));
        rm.setFont(Theme.fontMedium(15));
        rm.setForeground(Theme.INK);
        right.add(rm);
        row.add(right, BorderLayout.EAST);

        row.add(progressBar(percent, color), BorderLayout.SOUTH);
        return row;
    }

    // Rounded percentage pill (e.g. "47%").
    private JLabel percentPill(int percent, Color color) {
        JLabel pill = new JLabel(percent + "%") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(),
                        getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        pill.setOpaque(false);
        pill.setForeground(Color.WHITE);
        pill.setFont(Theme.fontMedium(12));
        pill.setBorder(new EmptyBorder(4, 12, 4, 12));
        return pill;
    }

    // Rounded progress bar in the category color.
    private JProgressBar progressBar(int percent, Color color) {
        JProgressBar bar = new JProgressBar(0, 100) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int height = Math.min(10, getHeight());
                int y = (getHeight() - height) / 2;
                g2.setColor(Theme.SANDSTONE);
                g2.fillRoundRect(0, y, getWidth(), height, height, height);
                int w = (int) (getWidth() * Math.min(1.0, getPercentComplete()));
                if (w > 0) {
                    g2.setColor(color);
                    g2.fillRoundRect(0, y, w, height, height, height);
                }
                g2.dispose();
            }
        };
        bar.setValue(percent);
        bar.setOpaque(false);
        bar.setBorderPainted(false);
        bar.setStringPainted(false);
        bar.setPreferredSize(new Dimension(400, 14));
        return bar;
    }

    // Full transaction list, newest first, polymorphic describe().
    private void refreshHistory(String username, Transaction[] all, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = count - 1; i >= 0; i--) {
            if (all[i].getUsername().equalsIgnoreCase(username)) {
                sb.append(Theme.categoryEmoji(all[i].getCategory())).append("  ");
                sb.append(all[i].describe()).append("\n");
            }
        }
        if (sb.length() == 0) {
            sb.append("No transactions yet.");
        }
        historyArea.setText(sb.toString());
        historyArea.setCaretPosition(0);
    }

    // ================================================================
    //  Custom Graphics2D DONUT CHART with emoji badges on the ring
    // ================================================================
    private class DonutChart extends JComponent {

        // strict fixed size: revalidate()/scrolling can never stretch it
        private static final int PANEL_W = 420;
        private static final int PANEL_H = 320;

        @Override
        public java.awt.Dimension getPreferredSize() {
            return new java.awt.Dimension(PANEL_W, PANEL_H);
        }
        @Override
        public java.awt.Dimension getMinimumSize() {
            return new java.awt.Dimension(PANEL_W, PANEL_H);
        }
        @Override
        public java.awt.Dimension getMaximumSize() {
            return new java.awt.Dimension(PANEL_W, PANEL_H);
        }

        // fixed ring constants (compact, identical for Expense and Income)
        private static final int OUTER_RADIUS = 90;
        private static final int RING_THICKNESS = 38;   // inner radius = 52

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            g2.setColor(Theme.WHITE);
            g2.fillRect(0, 0, w, h);

            if (activeNames.length == 0 || grandTotal <= 0) {
                g2.setColor(Theme.STONE);
                g2.setFont(Theme.font(15));
                String msg = "Nothing to chart yet";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
                g2.dispose();
                return;
            }

            // ----- geometry: fixed constants, centered in the panel.
            // The ring never scales off getHeight(), so Expense and Income
            // charts are always the exact same compact size.
            int cx = w / 2, cy = h / 2;
            int outer = OUTER_RADIUS;           // 90
            int thickness = RING_THICKNESS;     // inner radius = 52

            double start = 90;                  // 12 o'clock, clockwise
            for (int i = 0; i < activeNames.length; i++) {
                double sweep = -360.0 * activeTotals[i] / grandTotal;

                // ring slice: thick-stroked arc centered on (cx, cy)
                g2.setColor(Theme.categoryColor(activeNames[i]));
                g2.setStroke(new BasicStroke(thickness, BasicStroke.CAP_BUTT,
                        BasicStroke.JOIN_BEVEL));
                float rMid = outer - thickness / 2.0f; // stroke centerline
                g2.draw(new Arc2D.Double(cx - rMid, cy - rMid,
                        rMid * 2, rMid * 2, start, sweep, Arc2D.OPEN));
                start += sweep;
            }

            // clean labels OUTSIDE the ring at each slice's midpoint:
            // line 1 = emoji, line 2 = category name in navy bold.
            // No circles/bubbles - the colored ring stays fully visible.
            Font nameFont = Theme.fontDisplay(11);
            Font emojiFont = new Font("SansSerif", Font.PLAIN, 16);
            double mid = 90;
            for (int i = 0; i < activeNames.length; i++) {
                double sweep = -360.0 * activeTotals[i] / grandTotal;
                mid += sweep / 2;
                double angle = Math.toRadians(mid);

                // anchor just outside the fixed ring edge
                double lx = cx + (outer + 14) * Math.cos(angle);
                double ly = cy - (outer + 14) * Math.sin(angle);

                // line 1: emoji centered on the anchor
                g2.setFont(emojiFont);
                String emoji = Theme.categoryEmoji(activeNames[i]);
                FontMetrics em = g2.getFontMetrics();
                int ex = (int) (lx - em.stringWidth(emoji) / 2.0);
                int ey = (int) ly;

                // line 2: category name underneath, deep navy bold
                g2.setFont(nameFont);
                g2.setColor(Theme.INK);
                FontMetrics nm = g2.getFontMetrics();
                int nx = (int) (lx - nm.stringWidth(activeNames[i]) / 2.0);
                int ny = (int) (ly + nm.getAscent() + 1);

                // clamp both lines inside the panel so nothing clips
                // (every slice gets its label, even thin 2-5% ones)
                int labelHalf = Math.max(em.stringWidth(emoji),
                        nm.stringWidth(activeNames[i])) / 2;
                ex = Math.max(2, Math.min(w - labelHalf * 2 - 2, ex));
                ey = Math.max(em.getAscent(), Math.min(h - 4, ey));
                nx = Math.max(2, Math.min(w - labelHalf * 2 - 2, nx));
                ny = Math.max(nm.getAscent() + em.getHeight(),
                        Math.min(h - 2, ny));

                g2.setFont(emojiFont);
                g2.drawString(emoji, ex, ey);
                g2.setFont(nameFont);
                g2.drawString(activeNames[i], nx, ny);
                mid += sweep / 2;
            }

            // ----- center label: total + type, truly centered -----
            g2.setColor(Theme.INK);
            g2.setFont(Theme.fontDisplay(22));
            String total = "RM " + String.format("%.0f", grandTotal);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(total, cx - fm.stringWidth(total) / 2,
                    cy - 4);
            g2.setColor(Theme.STONE);
            g2.setFont(Theme.font(13));
            String type = showingExpense ? "expenses" : "income";
            fm = g2.getFontMetrics();
            g2.drawString(type, cx - fm.stringWidth(type) / 2, cy + 18);

            g2.dispose();
        }

    }
}