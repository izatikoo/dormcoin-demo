// MainFrame.java
// Member 4 component: the main Swing window shown after a successful login.
//
// What it does:
//   - shows the logged-in user's welcome message and details
//     (polymorphically via getWelcomeMessage(), getRole(), canManageUsers())
//   - shows a balance / summary of the user's transactions
//     (total income - total expense, using getSignedAmount() polymorphically)
//   - navigation buttons: Transactions, Budgets, Goals, Advisor, Logout
//   - Logout calls financeSystem.logout() and returns to LoginFrame
//   - exceptions are caught and shown with JOptionPane.showMessageDialog(...)
//
// Styled with the DormCoin design system (see Theme.java / STYLE_GUIDE.md):
// floating white pill nav bar on the cream canvas, white KPI cards, ghost
// pill buttons with single chromatic dots, flat surfaces, no shadows.
//
// Integration hooks: FinanceSystem does not store transactions yet, so this
// frame pulls them from FileManager (which loads them from transactions.txt).
// When the TransactionPanel teammate adds getTransactions()/getTransactionCount()
// (or similar) to FinanceSystem, swap the source in refreshSummary() and it
// all keeps working the same way.

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class MainFrame extends JFrame {

    private FinanceSystem financeSystem;
    private FileManager fileManager;

    // panels made by the other members; created lazily if not injected
    private TransactionPanel transactionPanel;
    private BreakdownPanel breakdownPanel;
    private BudgetPanel budgetPanel;
    private GoalPanel goalPanel;
    private AdvisorPanel advisorPanel;

    // ---------- GUI components ----------
    private JLabel welcomeLabel;
    private JLabel roleLabel;

    // KPI card value labels, refreshed in refreshSummary()
    private JLabel incomeValue;
    private JLabel expenseValue;
    private JLabel balanceValue;
    private JLabel countValue;

    private java.awt.CardLayout cardsLayout;
    private JPanel cardsHolder;

    public MainFrame(FinanceSystem financeSystem, FileManager fileManager) {
        this.financeSystem = financeSystem;
        this.fileManager = fileManager;
        // CRITICAL: connect FinanceSystem to the shared FileManager so its
        // calculateSavingsTotal() / getAdvice() can read the transactions.
        // Without this, FinanceSystem sees an empty array -> RM 0.00 bug.
        financeSystem.setFileManager(fileManager);

        Theme.init();

        setTitle("Personal Finance System - Main Menu");
        setSize(1160, 800);                       // roomy default
        setMinimumSize(new java.awt.Dimension(1120, 740));  // never clip
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);  // center on screen
        buildLayout();
        refreshSummary();
        refreshGoalCard();
    }

    // Lets teammates pass in their own panels if they want
    public void setPanels(BudgetPanel budgetPanel,
                          GoalPanel goalPanel, AdvisorPanel advisorPanel) {
        this.budgetPanel = budgetPanel;
        this.goalPanel = goalPanel;
        this.advisorPanel = advisorPanel;
    }

    private void buildLayout() {
        // cream canvas as the page background
        JPanel canvas = new JPanel(new BorderLayout());
        canvas.setBackground(Theme.CREAM);
        canvas.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // ----- top: floating white pill navigation bar -----
        JPanel navPill = Theme.surface(Theme.WHITE, Theme.RADIUS_PILL, false);
        navPill.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 8));
        navPill.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));

        // DormCoin logo image (falls back to a drawn coin if file missing)
        javax.swing.JComponent logo = Theme.loadLogo(40);
        logo.setOpaque(false);
        navPill.add(logo);

        // wordmark + tagline in the bold display font
        JPanel brandBox = new JPanel(new java.awt.GridLayout(2, 1, 0, 0));
        brandBox.setOpaque(false);
        JLabel brand = new JLabel("DormCoin");
        brand.setFont(Theme.fontDisplay(17));
        brand.setForeground(Theme.INK);
        JLabel tagline = new JLabel("BUDGET \u00B7 ADVISE \u00B7 SAVE");
        tagline.setFont(Theme.font(9));
        tagline.setForeground(Theme.STONE);
        brandBox.add(brand);
        brandBox.add(tagline);
        navPill.add(brandBox);

        // Home pill (first nav item): returns to the Welcome / Dashboard
        JButton homeBtn = Theme.ghostPill("Home", Theme.SKY);

        // nav links as ghost pills
        JButton transactionBtn = Theme.ghostPill("Transactions", Theme.BLUE);
        JButton budgetBtn = Theme.ghostPill("Budgets", Theme.GREEN);
        JButton goalBtn = Theme.ghostPill("Goals", Theme.YELLOW);
        JButton advisorBtn = Theme.ghostPill("Advisor", Theme.CORAL);
        navPill.add(homeBtn);
        navPill.add(transactionBtn);
        navPill.add(budgetBtn);
        navPill.add(goalBtn);
        navPill.add(advisorBtn);

        // Fresh Grass circular menu button - opens a quick-action popup
        JButton menuBtn = Theme.circleButton(Theme.GREEN, Theme.INK, 40);
        navPill.add(menuBtn);

        // main action: coral pill
        JButton logoutBtn = Theme.actionPill("Logout");
        navPill.add(logoutBtn);

        // ----- center: hero greeting + KPI cards -----
        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(Theme.CREAM);
        center.setBorder(BorderFactory.createEmptyBorder(24, 32, 8, 32));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 16, 0);

        welcomeLabel = new JLabel();
        // expressive bold display font, deep navy - full sentence shown,
        // no fixed width so it can never truncate to "..."
        welcomeLabel.setFont(Theme.fontDisplay(26));
        welcomeLabel.setForeground(Theme.INK);
        center.add(welcomeLabel, gbc);

        gbc.gridy++;
        roleLabel = new JLabel();
        roleLabel.setFont(Theme.font(15));
        roleLabel.setForeground(Theme.STONE);
        center.add(roleLabel, gbc);

        // KPI cards row: white 50px-radius cards on cream, no shadows
        gbc.gridy++;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(24, 0, 0, 0);
        center.add(buildKpiRow(), gbc);

        // savings goal card: shows the latest goal + progress on the dashboard
        gbc.gridy++;
        gbc.insets = new Insets(16, 0, 0, 0);
        center.add(buildGoalCard(), gbc);

        // budgets summary list, directly below the goal card
        gbc.gridy++;
        gbc.insets = new Insets(16, 0, 0, 0);
        center.add(buildBudgetSummaryCard(), gbc);

        // wire the buttons to their handlers (logic unchanged)
        homeBtn.addActionListener(e -> showCard("dashboard"));
        transactionBtn.addActionListener(e -> openPanel("Transactions"));
        budgetBtn.addActionListener(e -> openPanel("Budgets"));
        goalBtn.addActionListener(e -> openPanel("Goals"));
        advisorBtn.addActionListener(e -> openPanel("Advisor"));
        logoutBtn.addActionListener(e -> doLogout());
        menuBtn.addActionListener(e -> showMenuPopup(menuBtn));

        // ----- dashboard content: greeting + KPIs + transaction panel,
        // all inside ONE full-page vertical scroll -----
        transactionPanel = new TransactionPanel(financeSystem, fileManager);
        transactionPanel.setDashboardListener(() -> refreshDashboard());

        JPanel dashboard = new JPanel(new BorderLayout());
        dashboard.setBackground(Theme.CREAM);
        dashboard.add(center, BorderLayout.NORTH);
        dashboard.add(transactionPanel, BorderLayout.CENTER);

        javax.swing.JScrollPane pageScroll = new javax.swing.JScrollPane(dashboard);
        pageScroll.setBorder(null);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);  // smooth scroll
        pageScroll.getViewport().setBackground(Theme.CREAM);

        // ----- two views on one card layout: Dashboard <-> Breakdown -----
        breakdownPanel = new BreakdownPanel(financeSystem, fileManager,
                () -> showCard("dashboard"));

        cardsLayout = new java.awt.CardLayout();
        cardsHolder = new JPanel(cardsLayout);
        cardsHolder.setOpaque(false);
        cardsHolder.add(pageScroll, "dashboard");
        cardsHolder.add(wrapInScroll(breakdownPanel, "Transactions Breakdown"),
                "breakdown");

        // frame layout: nav pill always on top, card views below it
        setLayout(new BorderLayout());
        canvas.add(navPill, BorderLayout.NORTH);   // navbar lives on canvas
        canvas.add(cardsHolder, BorderLayout.CENTER);
        add(canvas, BorderLayout.CENTER);          // canvas IS the frame body
        showCard("dashboard");
    }

    // shows one of the two cards (dashboard / breakdown)
    private void showCard(String name) {
        cardsLayout.show(cardsHolder, name);
    }

    // puts any panel in a smooth-scrolling cream page
    private javax.swing.JScrollPane wrapInScroll(JPanel panel, String title) {
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(panel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Theme.CREAM);
        return scroll;
    }

    // Recalculates the 4 KPI cards from the user's transactions.
    // Called by TransactionPanel after every add (and available for
    // future edit/delete hooks).
    public void refreshDashboard() {
        User user = financeSystem.getCurrentUser();
        System.out.println("DEBUG Savings Total: "
                + financeSystem.calculateSavingsTotal(
                        user == null ? "" : user.getUserId()));
        refreshSummary();
        refreshGoalCard();
        refreshBudgetSummary();
    }

    // Dashboard savings-goal card: goal month, saved vs target and a
    // progress bar. Refreshed by refreshDashboard().
    private JPanel goalCardPanel;
    private JLabel goalCardLabel;
    private javax.swing.JProgressBar goalCardBar;

    private JPanel buildGoalCard() {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(10, 8));
        card.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JLabel title = new JLabel("SAVINGS GOAL");
        title.setFont(Theme.fontMedium(13));
        title.setForeground(Theme.STONE);

        goalCardLabel = new JLabel("No goal set yet - open Goals to add one");
        goalCardLabel.setFont(Theme.fontDisplay(18));
        goalCardLabel.setForeground(Theme.INK);

        goalCardBar = new javax.swing.JProgressBar(0, 100);
        goalCardBar.setStringPainted(true);
        goalCardBar.setString("0%");
        goalCardBar.setForeground(Theme.SKY);
        goalCardBar.setBackground(Theme.SANDSTONE);

        JPanel text = new JPanel(new java.awt.GridLayout(2, 1, 0, 2));
        text.setOpaque(false);
        text.add(title);
        text.add(goalCardLabel);

        card.add(text, BorderLayout.NORTH);
        card.add(goalCardBar, BorderLayout.CENTER);
        card.setPreferredSize(new java.awt.Dimension(100, 96));

        goalCardPanel = card;
        return card;
    }

    // updates the dashboard goal card from FinanceSystem
    private void refreshGoalCard() {
        if (goalCardLabel == null) return;
        // month here stores the FULL target date (dd/MM/yyyy)
        String targetDate = financeSystem.getGoalMonth();
        if (targetDate.isEmpty()) {
            goalCardLabel.setText("No goal set yet - open Goals to add one");
            goalCardBar.setValue(0);
            goalCardBar.setString("0%");
            return;
        }
        double target = financeSystem.getGoalTarget(targetDate);
        // overwrite the saved amount with the live Savings-transaction sum
        User user = financeSystem.getCurrentUser();
        double totalSaved = financeSystem.calculateSavingsTotal(
                user == null ? "" : user.getUserId());   // prints DEBUG line

        // explicitly set the actual JLabel inside the SAVINGS GOAL card
        goalCardLabel.setText("Target " + targetDate + " - RM "
                + String.format("%.2f", totalSaved) + " of RM "
                + String.format("%.2f", target));
        int percent = target > 0 ? (int) Math.min(100,
                Math.max(0, totalSaved / target * 100)) : 0;
        goalCardBar.setValue(percent);
        goalCardBar.setString(percent + "%"
                + (percent >= 100 ? "  \u2713 REACHED" : ""));

        // force the card to repaint right now
        goalCardLabel.revalidate();
        goalCardLabel.repaint();
    }

    // Dashboard budgets summary: each saved category + RM limit, below
    // the goal card. Refreshed together with the goal card.
    private JPanel budgetSummaryPanel;
    private JPanel budgetSummaryList;

    private JPanel buildBudgetSummaryCard() {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(10, 8));
        card.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JLabel title = new JLabel("MY BUDGETS");
        title.setFont(Theme.fontMedium(13));
        title.setForeground(Theme.STONE);

        budgetSummaryList = new JPanel();
        budgetSummaryList.setLayout(new BoxLayout(budgetSummaryList, BoxLayout.Y_AXIS));
        budgetSummaryList.setOpaque(false);

        JPanel head = new JPanel(new java.awt.GridLayout(2, 1, 0, 2));
        head.setOpaque(false);
        head.add(title);
        head.add(Box.createVerticalStrut(2));

        card.add(head, BorderLayout.NORTH);
        card.add(budgetSummaryList, BorderLayout.CENTER);
        budgetSummaryPanel = card;
        refreshBudgetSummary();
        return card;
    }

    // rebuilds the budget rows on the dashboard from FinanceSystem
    private void refreshBudgetSummary() {
        if (budgetSummaryList == null) return;
        budgetSummaryList.removeAll();
        String username = financeSystem.getCurrentUser() == null ? ""
                : financeSystem.getCurrentUser().getUsername();
        String[] usernames = financeSystem.getBudgetUsernames();
        String[] categories = financeSystem.getBudgetCategories();
        double[] limits = financeSystem.getBudgetLimits();
        int count = financeSystem.getBudgetCount();

        boolean any = false;
        for (int i = 0; i < count; i++) {
            if (!usernames[i].equalsIgnoreCase(username)) continue;
            any = true;
            JLabel row = new JLabel(Theme.categoryEmoji(categories[i]) + "  "
                    + categories[i] + "  -  RM " + String.format("%.2f", limits[i]));
            row.setFont(Theme.font(14));
            row.setForeground(Theme.INK);
            row.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
            budgetSummaryList.add(row);
            budgetSummaryList.add(Box.createVerticalStrut(6));
        }
        if (!any) {
            JLabel empty = Theme.mutedLabel("No budgets yet - open Budgets to add one", 13);
            empty.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
            budgetSummaryList.add(empty);
        }
        budgetSummaryPanel.revalidate();
        budgetSummaryPanel.repaint();
    }

    // Builds the 4 fully colored KPI cards: Income / Expense / Balance /
    // Transactions. Each card is a solid pastel panel from STYLE_GUIDE.md
    // with contrasting text - no tiny dots.
    private JPanel buildKpiRow() {
        JPanel row = new JPanel(new java.awt.GridLayout(1, 4, 16, 0));
        row.setOpaque(false);

        incomeValue = kpiCard(row, "Total Income", Theme.MINT, Theme.WHITE);
        expenseValue = kpiCard(row, "Total Expense", Theme.CORAL, Theme.WHITE);
        balanceValue = kpiCard(row, "Balance", Theme.SKY, Theme.WHITE);
        countValue = kpiCard(row, "Transactions", Theme.GOLD, Theme.INK);
        return row;
    }

    // One fully colored rounded KPI card: solid pastel fill, muted darker
    // label on top and an oversized value below, all in a contrasting color.
    private JLabel kpiCard(JPanel row, String title, Color fill, Color fg) {
        JPanel card = Theme.surface(fill, Theme.RADIUS_SMALL, false);
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel titleLabel = new JLabel(title.toUpperCase());
        titleLabel.setFont(Theme.fontMedium(14));
        titleLabel.setForeground(new java.awt.Color(
                (fg.getRed() + Theme.CREAM.getRed()) / 2,
                (fg.getGreen() + Theme.CREAM.getGreen()) / 2,
                (fg.getBlue() + Theme.CREAM.getBlue()) / 2));

        JLabel value = new JLabel("RM 0.00");
        value.setFont(Theme.fontMedium(30));
        value.setForeground(fg);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        row.add(card);
        return value;
    }

    // Quick-action popup for the green menu button: Refresh / Profile /
    // Logout, shown just below the button.
    private void showMenuPopup(JButton menuBtn) {
        javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
        javax.swing.JMenuItem refresh = new javax.swing.JMenuItem("Refresh");
        javax.swing.JMenuItem profile = new javax.swing.JMenuItem("Profile");
        javax.swing.JMenuItem logout = new javax.swing.JMenuItem("Logout");

        refresh.addActionListener(e -> refreshSummary());
        profile.addActionListener(e -> {
            User u = financeSystem.getCurrentUser();
            JOptionPane.showMessageDialog(this,
                    u.getWelcomeMessage() + "\n\n" + u.toString()
                    + "\nStudents registered: " + financeSystem.countStudents(),
                    "Profile", JOptionPane.PLAIN_MESSAGE);
        });
        logout.addActionListener(e -> doLogout());

        menu.add(refresh);
        menu.add(profile);
        menu.addSeparator();
        menu.add(logout);
        menu.show(menuBtn, 0, menuBtn.getHeight() + 4);
    }

    // Fills in the welcome message, role details and balance summary.
    // Uses the User methods polymorphically - no if/else on user type needed
    // for the welcome message, and getRole()/canManageUsers() decide what
    // extra info to show.
    public void refreshSummary() {
        User user = financeSystem.getCurrentUser();
        if (user == null) {
            return;  // nobody logged in (shouldn't happen, but stay safe)
        }

        welcomeLabel.setText(user.getWelcomeMessage());

        // show different details depending on what the user CAN do
        if (user.canManageUsers()) {
            roleLabel.setText(user.getRole() + " | " + user.toString()
                    + " | You can manage user accounts.");
        } else {
            roleLabel.setText(user.getRole() + " | " + user.toString());
        }

        // ----- balance summary: income - expense across all transactions -----
        double totalIncome = 0;
        double totalExpense = 0;
        int mine = 0;

        Transaction[] all = fileManager.getTransactions();
        int count = fileManager.getTransactionCount();
        String username = user.getUsername();

        for (int i = 0; i < count; i++) {
            if (all[i].getUsername().equalsIgnoreCase(username)) {
                // polymorphic: income adds, expense subtracts
                double signed = all[i].getSignedAmount();
                if (signed >= 0) {
                    totalIncome += signed;
                } else {
                    totalExpense += -signed;
                }
                mine++;
            }
        }
        double balance = totalIncome - totalExpense;

        // same data, now shown as KPI card values on white cards
        incomeValue.setText("RM " + String.format("%.2f", totalIncome));
        expenseValue.setText("RM " + String.format("%.2f", totalExpense));
        balanceValue.setText("RM " + String.format("%.2f", balance));
        countValue.setText(String.valueOf(mine));

        // Hook for teammates: when FinanceSystem gains budget/goal getters
        // (e.g. financeSystem.getBudgetsFor(username)), display them here too.
    }

    // Opens (or switches to) one of the teammate panels. Panels are created
    // on first use, so MainFrame compiles even before the panels are wired up
    // to FinanceSystem - just replace "new TransactionPanel(...)" etc. with
    // the constructors the teammates actually provide.
    private void openPanel(String which) {
        try {
            switch (which) {
                case "Transactions":
                    // dedicated Breakdown screen (chart + category rows)
                    breakdownPanel.refreshData();
                    showCard("breakdown");
                    break;

                case "Budgets":
                    if (budgetPanel == null) {
                        budgetPanel = new BudgetPanel(financeSystem,
                                this::refreshDashboard);
                    }
                    showPanel(budgetPanel, "My Budgets");
                    break;

                case "Goals":
                    if (goalPanel == null) {
                        goalPanel = new GoalPanel(financeSystem,
                                this::refreshDashboard);
                    }
                    showPanel(goalPanel, "My Savings Goals");
                    break;

                case "Advisor":
                    if (advisorPanel == null) {
                        advisorPanel = new AdvisorPanel(financeSystem);
                    }
                    showPanel(advisorPanel, "Financial Advisor");
                    break;
            }
        } catch (Exception e) {
            // any problem opening a panel is shown as a friendly popup
            JOptionPane.showMessageDialog(this,
                    "Could not open " + which + ": " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Opens a panel in its own styled JDialog window - no OK button,
    // closes with the X or by picking another screen.
    private void showPanel(javax.swing.JComponent panel, String title) {
        java.awt.Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
        javax.swing.JDialog dialog = new javax.swing.JDialog(owner, title,
                java.awt.Dialog.ModalityType.MODELESS);
        dialog.setLayout(new BorderLayout());
        dialog.setBackground(Theme.CREAM);
        dialog.add(panel, BorderLayout.CENTER);
        dialog.setSize(760, 660);
        dialog.setMinimumSize(new java.awt.Dimension(720, 600));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        // refresh the panel's data now that it is visible
        if (panel instanceof BudgetPanel) ((BudgetPanel) panel).refreshBudgets();
        if (panel instanceof GoalPanel) ((GoalPanel) panel).refreshGoal();
    }

    // Logs out and returns to the login screen.
    private void doLogout() {
        try {
            financeSystem.logout();           // clear the logged-in user
            this.dispose();                   // close the main window
            LoginFrame loginFrame = new LoginFrame(financeSystem, fileManager);
            loginFrame.setVisible(true);      // back to the login screen
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Logout failed: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
