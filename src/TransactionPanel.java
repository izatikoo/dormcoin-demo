// TransactionPanel.java
// Shows the logged-in user's transactions and lets them add new ones
// (income or expense). Styled with the MindMarket design system.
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
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.IOException;

public class TransactionPanel extends JPanel {

    private FinanceSystem financeSystem;
    private FileManager fileManager;

    // ---------- form fields ----------
    private JComboBox<String> typeBox = new JComboBox<>(new String[]{"Income", "Expense"});
    private JComboBox<String> categoryBox;
    private JTextField dateField = new JTextField(10);     // e.g. 2026-12-09
    private JTextField amountField = new JTextField(10);
    private JTextField noteField = new JTextField(20);

    private JTextArea listArea = new JTextArea(12, 46);

    public TransactionPanel(FinanceSystem financeSystem, FileManager fileManager) {
        this.financeSystem = financeSystem;
        this.fileManager = fileManager;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(Theme.CREAM);

        categoryBox = new JComboBox<>(Transaction.CATEGORIES);

        add(buildFormCard(), BorderLayout.NORTH);
        add(buildListCard(), BorderLayout.CENTER);

        refreshList();
    }

    // ---------- form card ----------
    private JPanel buildFormCard() {
        JPanel card = Theme.card();
        card.setLayout(new GridLayout(3, 5, 8, 8));

        card.add(Theme.mutedLabel("Type", 13));
        card.add(Theme.mutedLabel("Category", 13));
        card.add(Theme.mutedLabel("Date (YYYY-MM-DD)", 13));
        card.add(Theme.mutedLabel("Amount (RM)", 13));
        card.add(Theme.mutedLabel("Note", 13));

        card.add(typeBox);
        card.add(categoryBox);
        Theme.styleInput(dateField);
        Theme.styleInput(amountField);
        Theme.styleInput(noteField);
        card.add(dateField);
        card.add(amountField);
        card.add(noteField);

        // second row: the add button spans under the fields
        JButton addBtn = Theme.actionPill("Add Transaction");
        card.add(addBtn);

        addBtn.addActionListener(e -> addTransaction());
        return card;
    }

    // ---------- list card ----------
    private JPanel buildListCard() {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(8, 8));
        card.add(Theme.mutedLabel("My transactions", 15), BorderLayout.NORTH);

        listArea.setEditable(false);
        listArea.setFont(Theme.font(13));
        listArea.setBackground(Theme.WHITE);
        listArea.setLineWrap(true);
        listArea.setWrapStyleWord(true);
        card.add(new JScrollPane(listArea), BorderLayout.CENTER);
        return card;
    }

    // ---------- add ----------
    private void addTransaction() {
        try {
            // collect input from the form
            String type = (String) typeBox.getSelectedItem();
            String category = (String) categoryBox.getSelectedItem();
            String date = Transaction.checkDate(dateField.getText());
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

            // clear the form and refresh the list
            dateField.setText("");
            amountField.setText("");
            noteField.setText("");
            refreshList();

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
