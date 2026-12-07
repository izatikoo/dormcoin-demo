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
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;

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
    private JTextArea summaryArea;

    public MainFrame(FinanceSystem financeSystem, FileManager fileManager) {
        this.financeSystem = financeSystem;
        this.fileManager = fileManager;

        setTitle("Personal Finance System - Main Menu");
        setSize(560, 460);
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
        // ----- top: user info -----
        JPanel topPanel = new JPanel(new GridLayout(2, 1));
        welcomeLabel = new JLabel();
        welcomeLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        roleLabel = new JLabel();
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));
        topPanel.add(welcomeLabel);
        topPanel.add(roleLabel);

        // ----- middle: balance / summary -----
        summaryArea = new JTextArea(6, 40);
        summaryArea.setEditable(false);
        summaryArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        summaryArea.setBorder(BorderFactory.createTitledBorder("Balance Summary"));

        // ----- bottom: navigation buttons -----
        JPanel buttonPanel = new JPanel(new GridLayout(5, 1, 5, 5));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 10, 10));

        JButton transactionBtn = new JButton("Transactions");
        JButton budgetBtn = new JButton("Budgets");
        JButton goalBtn = new JButton("Goals");
        JButton advisorBtn = new JButton("Advisor");
        JButton logoutBtn = new JButton("Logout");

        buttonPanel.add(transactionBtn);
        buttonPanel.add(budgetBtn);
        buttonPanel.add(goalBtn);
        buttonPanel.add(advisorBtn);
        buttonPanel.add(logoutBtn);

        // wire the buttons to their handlers
        transactionBtn.addActionListener(e -> openPanel("Transactions"));
        budgetBtn.addActionListener(e -> openPanel("Budgets"));
        goalBtn.addActionListener(e -> openPanel("Goals"));
        advisorBtn.addActionListener(e -> openPanel("Advisor"));
        logoutBtn.addActionListener(e -> doLogout());

        setLayout(new BorderLayout());
        add(topPanel, BorderLayout.NORTH);
        add(summaryArea, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.EAST);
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

        summaryArea.setText(
                "Transactions: " + mine + "\n"
                + "Total Income : RM " + String.format("%.2f", totalIncome) + "\n"
                + "Total Expense: RM " + String.format("%.2f", totalExpense) + "\n"
                + "Balance      : RM " + String.format("%.2f", balance));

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
    private void showTransactionsSimple() {
        javax.swing.JTextArea area = new javax.swing.JTextArea(15, 45);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));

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
        JOptionPane.showMessageDialog(this, new javax.swing.JScrollPane(area),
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
