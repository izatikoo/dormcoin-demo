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
// Styled with the MindMarket design system (see Theme.java / STYLE_GUIDE.md):
// floating white pill nav bar on the cream canvas, white KPI cards, ghost
// pill buttons with single chromatic dots, flat surfaces, no shadows.
//
// Integration hooks: FinanceSystem does not store transactions yet, so this
// frame pulls them from FileManager (which loads them from transactions.txt).
// When the TransactionPanel teammate adds getTransactions()/getTransactionCount()
// (or similar) to FinanceSystem, swap the source in refreshSummary() and it
// all keeps working the same way.

import javax.swing.BorderFactory;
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

    public MainFrame(FinanceSystem financeSystem, FileManager fileManager) {
        this.financeSystem = financeSystem;
        this.fileManager = fileManager;

        Theme.init();

        setTitle("Personal Finance System - Main Menu");
        setSize(760, 560);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);  // center on screen
        buildLayout();
        refreshSummary();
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

        // brand logo container + wordmark
        JPanel logoBox = new JPanel() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.GREEN);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.setColor(Theme.INK);
                g2.fillOval(getWidth() / 2 - 5, getHeight() / 2 - 5, 10, 10);
                g2.dispose();
            }
        };
        logoBox.setPreferredSize(new java.awt.Dimension(40, 40));
        logoBox.setOpaque(false);
        navPill.add(logoBox);

        JLabel brand = new JLabel("MindMarket");
        brand.setFont(Theme.fontMedium(17));
        brand.setForeground(Theme.INK);
        navPill.add(brand);

        // nav links as ghost pills, each with one chromatic dot
        JButton transactionBtn = Theme.ghostPill("Transactions", Theme.BLUE);
        JButton budgetBtn = Theme.ghostPill("Budgets", Theme.GREEN);
        JButton goalBtn = Theme.ghostPill("Goals", Theme.YELLOW);
        JButton advisorBtn = Theme.ghostPill("Advisor", Theme.CORAL);
        navPill.add(transactionBtn);
        navPill.add(budgetBtn);
        navPill.add(goalBtn);
        navPill.add(advisorBtn);

        // Fresh Grass circular menu button before the CTA
        navPill.add(Theme.circleButton(Theme.GREEN, Theme.INK, 40));

        // main action: coral pill with a white dot
        JButton logoutBtn = Theme.actionPill("Logout");
        navPill.add(logoutBtn);

        // ----- center: hero greeting + KPI cards -----
        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(Theme.CREAM);
        center.setBorder(BorderFactory.createEmptyBorder(24, 24, 8, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 16, 0);

        welcomeLabel = new JLabel();
        welcomeLabel.setFont(Theme.fontMedium(53));
        welcomeLabel.setForeground(Theme.INK);
        center.add(welcomeLabel, gbc);

        gbc.gridy++;
        roleLabel = new JLabel();
        roleLabel.setFont(Theme.font(18));
        roleLabel.setForeground(Theme.STONE);
        center.add(roleLabel, gbc);

        // KPI cards row: white 50px-radius cards on cream, no shadows
        gbc.gridy++;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(24, 0, 0, 0);
        center.add(buildKpiRow(), gbc);

        // wire the buttons to their handlers (logic unchanged)
        transactionBtn.addActionListener(e -> openPanel("Transactions"));
        budgetBtn.addActionListener(e -> openPanel("Budgets"));
        goalBtn.addActionListener(e -> openPanel("Goals"));
        advisorBtn.addActionListener(e -> openPanel("Advisor"));
        logoutBtn.addActionListener(e -> doLogout());

        setLayout(new BorderLayout());
        add(canvas, BorderLayout.CENTER);
        canvas.add(navPill, BorderLayout.NORTH);
        canvas.add(center, BorderLayout.CENTER);
    }

    // Builds the white KPI cards: Transactions / Income / Expense / Balance.
    // Balance total uses the signature tight tracking at large scale.
    private JPanel buildKpiRow() {
        JPanel row = new JPanel(new java.awt.GridLayout(1, 4, 16, 0));
        row.setOpaque(false);

        incomeValue = kpiCard(row, "Total Income", Theme.GREEN);
        expenseValue = kpiCard(row, "Total Expense", Theme.CORAL);
        balanceValue = kpiCard(row, "Balance", Theme.BLUE);
        countValue = kpiCard(row, "Transactions", Theme.YELLOW);
        return row;
    }

    // One white rounded KPI card with a muted label and an oversized value.
    private JLabel kpiCard(JPanel row, String title, Color dotColor) {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel value = new JLabel("RM 0.00");
        value.setFont(Theme.fontMedium(30));
        value.setForeground(Theme.INK);

        JPanel header = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        header.setOpaque(false);
        header.add(new JLabel(Theme.circleIcon(dotColor, 10)));
        JLabel titleLabel = Theme.mutedLabel(title, 15);
        header.add(titleLabel);

        card.add(header, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        row.add(card);
        return value;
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
                    // TransactionPanel is still being built by a teammate.
                    // For now, show the transaction list in a simple text view
                    // using the polymorphic describe() method.
                    showTransactionsSimple();
                    break;

                case "Budgets":
                    if (budgetPanel == null) {
                        budgetPanel = new BudgetPanel(financeSystem);
                    }
                    showPanel(budgetPanel, "My Budgets");
                    break;

                case "Goals":
                    if (goalPanel == null) {
                        goalPanel = new GoalPanel(financeSystem);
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

    // Simple placeholder transaction list until TransactionPanel is ready.
    // Uses describe() polymorphically on Income and Expense objects.
    // Rendered as a white 20px-radius dense-data surface (readable rows).
    private void showTransactionsSimple() {
        javax.swing.JTextArea area = new javax.swing.JTextArea(15, 45);
        area.setEditable(false);
        area.setFont(Theme.font(14));
        area.setBackground(Theme.WHITE);
        area.setForeground(Theme.INK);
        area.setLineWrap(false);

        Transaction[] all = fileManager.getTransactions();
        int count = fileManager.getTransactionCount();
        String username = financeSystem.getCurrentUser().getUsername();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (all[i].getUsername().equalsIgnoreCase(username)) {
                sb.append(all[i].describe()).append("\n");
            }
        }
        if (sb.length() == 0) {
            sb.append("No transactions yet.");
        }
        area.setText(sb.toString());

        JPanel holder = Theme.surface(Theme.WHITE, Theme.RADIUS_SMALL, true);
        holder.setLayout(new BorderLayout());
        holder.setBorder(BorderFactory.createEmptyBorder(21, 21, 21, 21));
        holder.add(new javax.swing.JScrollPane(area), BorderLayout.CENTER);

        JOptionPane.showMessageDialog(this, holder,
                "My Transactions", JOptionPane.PLAIN_MESSAGE);
    }

    private void showPanel(javax.swing.JComponent panel, String title) {
        // simple approach: show the panel in its own window.
        // (Teams using a CardLayout main window can swap this later.)
        JOptionPane.showMessageDialog(this, panel, title,
                JOptionPane.PLAIN_MESSAGE);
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
