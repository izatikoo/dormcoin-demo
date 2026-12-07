import javax.swing.*;
import java.awt.*;

// ASSUMPTION: FinanceSystem has setSavingsGoal(double target, String month)
public class GoalPanel extends JPanel {
    private JTextField targetField = new JTextField(10);
    private JTextField monthField = new JTextField(10);

    public GoalPanel(FinanceSystem system) {
        setLayout(new GridLayout(3, 2, 8, 8));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(new JLabel("Target amount (RM):"));
        add(targetField);
        add(new JLabel("Month (e.g. 2026-12):"));
        add(monthField);

        JButton save = new JButton("Set Goal");
        add(new JLabel());
        add(save);

        save.addActionListener(e -> {
            try {
                double target = Double.parseDouble(targetField.getText().trim());
                String month = monthField.getText().trim();
                if (month.isEmpty()) throw new Exception("Please enter a month");
                system.setSavingsGoal(target, month);
                JOptionPane.showMessageDialog(this, "Goal saved!");
                targetField.setText("");
                monthField.setText("");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Target must be a number",
                        "Error", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                // InvalidGoalException message shows here
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
