import javax.swing.*;
import java.awt.*;

// ASSUMPTION: FinanceSystem has setBudget(String category, double limit)
public class BudgetPanel extends JPanel {
    private JTextField categoryField = new JTextField(15);
    private JTextField limitField = new JTextField(10);

    public BudgetPanel(FinanceSystem system) {
        setLayout(new GridLayout(3, 2, 8, 8));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(new JLabel("Category (e.g. Food):"));
        add(categoryField);
        add(new JLabel("Limit (RM):"));
        add(limitField);

        JButton save = new JButton("Set Budget");
        add(new JLabel());
        add(save);

        save.addActionListener(e -> {
            try {
                String category = categoryField.getText().trim();
                if (category.isEmpty()) throw new Exception("Please enter a category");
                double limit = Double.parseDouble(limitField.getText().trim());
                if (limit <= 0) throw new Exception("Limit must be more than 0");
                system.setBudget(category, limit);
                JOptionPane.showMessageDialog(this, "Budget saved!");
                categoryField.setText("");
                limitField.setText("");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Limit must be a number",
                        "Error", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
