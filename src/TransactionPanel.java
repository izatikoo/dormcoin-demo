// TransactionPanel.java
// Shows the logged-in user's transactions and lets them add new ones
// (income or expense). Styled with the DormCoin design system.
//
// Data flow: the form validates input using Transaction.parseAmount(...) and
// Transaction.checkDate(...), creates an Income or Expense object
// (polymorphism), hands it to FileManager.addAndSaveTransaction(...) which
// stores it in a plain array AND rewrites transactions.txt.
//
// NOTE: shows the user's own transactions only, using describe() and
// getSignedAmount() polymorphically.

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;

public class TransactionPanel extends JPanel {

    private FinanceSystem financeSystem;
    private FileManager fileManager;

    // ---------- form fields ----------
    private JComboBox<String> typeBox = new JComboBox<>(new String[]{"Income", "Expense"});
    private JComboBox<String> categoryBox;

    // income and expense have different category lists
    private static final String[] INCOME_CATEGORIES = {
        "Allowance", "Bonus", "Side Income", "Savings", "Other"};
    private static final String[] EXPENSE_CATEGORIES = {
        "Food & Drinks", "Transport", "Books & Study", "Rent & Dorm",
        "Shopping", "Entertainment", "Savings", "Other"};
    private DateChooser dateChooser;                       // calendar popup picker
    private JTextField amountField = new JTextField(10);
    private JTextField noteField = new JTextField(24);

    private JTextArea listArea = new JTextArea(12, 46);

    // notifies MainFrame when transactions change so the KPI cards update
    private Runnable dashboardListener;

    public void setDashboardListener(Runnable listener) {
        this.dashboardListener = listener;
    }

    // called after any transaction change (add/edit/delete)
    private void dashboardChanged() {
        if (dashboardListener != null) {
            dashboardListener.run();
        }
    }

    public TransactionPanel(FinanceSystem financeSystem, FileManager fileManager) {
        this.financeSystem = financeSystem;
        this.fileManager = fileManager;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(Theme.CREAM);

        // categories depend on the selected type (income vs expense)
        categoryBox = new JComboBox<>(INCOME_CATEGORIES);
        typeBox.addActionListener(e -> {
            categoryBox.removeAllItems();
            String[] list = typeBox.getSelectedItem().equals("Income")
                    ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
            for (String c : list) categoryBox.addItem(c);
        });

        // calendar popup date picker, defaulted to today
        dateChooser = new DateChooser(DateChooser.MODE_DATE);

        add(buildFormCard(), BorderLayout.NORTH);
        add(buildListCard(), BorderLayout.CENTER);

        refreshList();
    }

    // ---------- form card ----------
    // Clean 4-column grid with generous padding so no field clips.
    // Each label sits directly above its own input.
    //   Row 1: Type | Category | Date | Amount
    //   Row 2: Note (wide) ... + coral Add Transaction button
    private JPanel buildFormCard() {
        JPanel card = Theme.card();
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
                card.getBorder(),
                BorderFactory.createEmptyBorder(8, 14, 12, 14)));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 12, 6, 12);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        // ----- row 1: labels -----
        gbc.gridy = 0;
        gbc.gridx = 0; card.add(Theme.mutedLabel("Type", 13), gbc);
        gbc.gridx = 1; card.add(Theme.mutedLabel("Category", 13), gbc);
        gbc.gridx = 2; card.add(Theme.mutedLabel("Date (YYYY-MM-DD)", 13), gbc);
        gbc.gridx = 3; card.add(Theme.mutedLabel("Amount (RM)", 13), gbc);

        // ----- row 2: inputs (each under its own label) -----
        gbc.gridy = 1;
        Theme.styleInput(amountField);
        gbc.gridx = 0; gbc.weightx = 0.6; card.add(typeBox, gbc);
        gbc.gridx = 1; card.add(categoryBox, gbc);
        gbc.gridx = 2; card.add(dateChooser, gbc);
        gbc.gridx = 3; card.add(amountField, gbc);

        // ----- row 3: note label + wide field, button at the end -----
        gbc.gridy = 2;
        gbc.gridx = 0; card.add(Theme.mutedLabel("Note", 13), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; card.add(noteField, gbc);
        gbc.gridwidth = 1;
        gbc.gridx = 3; gbc.weightx = 0.0; gbc.fill = GridBagConstraints.NONE;
        JButton addBtn = Theme.actionPill("Add Transaction");
        card.add(addBtn, gbc);

        addBtn.addActionListener(e -> addTransaction());
        return card;
    }

    // ---------- list card ----------
    private JPanel buildListCard() {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(8, 8));
        // inner padding so heading and text sit cleanly inside the card
        // (matches the SAVINGS GOAL / MY BUDGETS cards)
        card.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                card.getBorder(),
                BorderFactory.createEmptyBorder(18, 22, 18, 22)));

        // 10px vertical gap below the "My transactions" label
        JLabel listTitle = Theme.mutedLabel("My transactions", 15);
        listTitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        card.add(listTitle, BorderLayout.NORTH);

        listArea.setEditable(false);
        listArea.setFont(Theme.font(13));
        listArea.setBackground(Theme.WHITE);
        listArea.setForeground(Theme.INK);
        listArea.setLineWrap(true);
        listArea.setWrapStyleWord(true);
        // internal margins so every line is inset from the card edges
        listArea.setMargin(new java.awt.Insets(10, 12, 10, 12));
        // NO inner JScrollPane: expands naturally; the outer page scroll
        // (MainFrame) is the single scroller, so the wheel never traps here
        card.add(listArea, BorderLayout.CENTER);
        return card;
    }

    // ---------- add ----------
    private void addTransaction() {
        try {
            // collect input from the form
            String type = (String) typeBox.getSelectedItem();
            String category = (String) categoryBox.getSelectedItem();
            String date = Transaction.checkDate(
                    new java.text.SimpleDateFormat("yyyy-MM-dd").format(dateChooser.getDate()));
            double amount = Transaction.parseAmount(amountField.getText());
            String note = noteField.getText().trim();
            String username = financeSystem.getCurrentUser().getUsername();
            int id = fileManager.nextTransactionId();

            // polymorphism: Income and Expense are both Transactions
            Transaction t;
            if (type.equals("Income")) {
                t = new Income(id, username, date, amount, category, note);
            } else {
                t = new Expense(id, username, date, amount, category, note);
            }

            // store in the plain array + rewrite transactions.txt
            fileManager.addAndSaveTransaction(t);

            // clear the form, reset the date picker to today, refresh everything
            dateChooser.setDate(new java.util.Date());
            amountField.setText("");
            noteField.setText("");
            refreshList();
            dashboardChanged();  // update the KPI cards on MainFrame instantly

            JOptionPane.showMessageDialog(this,
                    "Added " + type + " of RM " + String.format("%.2f", amount));
        } catch (InvalidAmountException | InvalidDateException e) {
            // friendly popup for validation errors
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Cannot add transaction", JOptionPane.ERROR_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "Saved in memory, but could not write file: " + e.getMessage(),
                    "File error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Re-renders the list using describe() polymorphically.
    public void refreshList() {
        String username = financeSystem.getCurrentUser().getUsername();
        Transaction[] all = fileManager.getTransactions();
        int count = fileManager.getTransactionCount();

        double balance = 0;
        StringBuilder sb = new StringBuilder();
        // newest first: walk the array backwards
        for (int i = count - 1; i >= 0; i--) {
            if (all[i].getUsername().equalsIgnoreCase(username)) {
                sb.append(all[i].describe()).append("\n");
                balance += all[i].getSignedAmount();
            }
        }
        if (sb.length() == 0) {
            sb.append("No transactions yet - add your first one above!");
        } else {
            sb.append("\nBalance: RM ").append(String.format("%.2f", balance));
        }
        listArea.setText(sb.toString());
    }
}
