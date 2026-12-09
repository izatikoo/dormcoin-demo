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
        top.setBorder(new EmptyBorder(16, 24, 8, 24));

        JButton back = Theme.ghostPill("\u2190 Back to Dashboard", Theme.SKY);
        back.addActionListener(e -> { if (backAction != null) backAction.run(); });
        top.add(back, BorderLayout.WEST);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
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
        content.setBorder(new EmptyBorder(8, 24, 24, 24));

        // summary card row: Total Expense | Total Income | toggle pills
        JPanel summary = new JPanel(new BorderLayout(16, 0));
        summary.setOpaque(false);

        JPanel cards = new JPanel(new GridLayout(1, 2, 16, 0));
        cards.setOpaque(false);
        expenseValue = summaryCard(cards, "TOTAL EXPENSE", Theme.CORAL, Color.WHITE);
        incomeValue = summaryCard(cards, "TOTAL INCOME", Theme.MINT, Color.WHITE);
        summary.add(cards, BorderLayout.CENTER);

        // toggle pills on the right
        JPanel toggles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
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
        chartCard.add(donutChart, BorderLayout.CENTER);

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
        JScrollPane rowsScroll = new JScrollPane(rowsPanel);
        rowsScroll.setBorder(null);
        rowsScroll.getVerticalScrollBar().setUnitIncrement(16);
        rowsScroll.getViewport().setBackground(Theme.WHITE);
        rowsCard.add(rowsScroll, BorderLayout.CENTER);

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
        JScrollPane histScroll = new JScrollPane(historyArea);
        histScroll.setBorder(BorderFactory.createLineBorder(Theme.HAIRLINE));
        histScroll.getVerticalScrollBar().setUnitIncrement(16);
        historyCard.add(histScroll, BorderLayout.CENTER);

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

    // Switches between Expense and Income views.
    private void switchType(boolean expense) {
        showingExpense = expense;
        // highlight the active toggle: coral pill for expenses, mint-ish
        // ghost styling stays for the inactive one
        expenseToggle.setBackground(expense ? Theme.CORAL : Theme.WHITE);
        expenseToggle.setForeground(expense ? Color.WHITE : Theme.INK);
        incomeToggle.setBackground(!expense ? Theme.MINT : Theme.WHITE);
        incomeToggle.setForeground(!expense ? Color.WHITE : Theme.INK);
        incomeToggle.setOpaque(false);
        refreshData();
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

            // donut geometry: centered, leaving room for the badges
            int size = Math.min(w, h) - 70;
            int x = (w - size) / 2;
            int y = (h - size) / 2;
            int thickness = size / 3;
            int badgeR = size / 9;          // emoji badge radius
            double start = 90;              // start at 12 o'clock, clockwise

            for (int i = 0; i < activeNames.length; i++) {
                double sweep = -360.0 * activeTotals[i] / grandTotal;  // clockwise
                Color color = Theme.categoryColor(activeNames[i]);

                // donut slice as a filled arc ring (donut = thick stroke)
                g2.setColor(color);
                g2.setStroke(new BasicStroke(thickness, BasicStroke.CAP_BUTT,
                        BasicStroke.JOIN_BEVEL));
                double mid = start + sweep / 2;
                // draw the arc slightly inside so the stroke forms the ring
                int ringSize = size - thickness;
                int ringXY = (getWidth() - ringSize) / 2;
                g2.draw(new Arc2D.Double(ringXY, ringXY, ringSize, ringSize,
                        start, sweep, Arc2D.OPEN));
                start += sweep;

                // white circular emoji badge at the middle angle of the slice
                double badgeAngle = Math.toRadians(mid);
                double cx = getWidth() / 2.0
                        + (size / 2.0 - thickness / 2.0) * Math.cos(badgeAngle);
                double cy = getHeight() / 2.0
                        - (size / 2.0 - thickness / 2.0) * Math.sin(badgeAngle);

                g2.setColor(Color.WHITE);
                g2.fillOval((int) cx - badgeR, (int) cy - badgeR,
                        badgeR * 2, badgeR * 2);
                g2.setColor(Theme.HAIRLINE);
                g2.drawOval((int) cx - badgeR, (int) cy - badgeR,
                        badgeR * 2, badgeR * 2);

                // emoji, centered in the badge
                String emoji = Theme.categoryEmoji(activeNames[i]);
                g2.setFont(new Font("SansSerif", Font.PLAIN, badgeR + 4));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(Theme.INK);
                g2.drawString(emoji,
                        (int) (cx - fm.stringWidth(emoji) / 2.0),
                        (int) (cy + fm.getAscent() / 2.0 - 1));
            }

            // center label: total for the active type
            g2.setColor(Theme.INK);
            g2.setFont(Theme.fontDisplay(20));
            String total = "RM " + String.format("%.0f", grandTotal);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(total, (w - fm.stringWidth(total)) / 2,
                    h / 2 + fm.getAscent() / 2 - 4);
            g2.setColor(Theme.STONE);
            g2.setFont(Theme.font(12));
            String type = showingExpense ? "expenses" : "income";
            fm = g2.getFontMetrics();
            g2.drawString(type, (w - fm.stringWidth(type)) / 2, h / 2 + 22);

            g2.dispose();
        }
    }
}
