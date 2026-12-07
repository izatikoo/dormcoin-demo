import javax.swing.*;
import java.awt.*;

// ASSUMPTION: FinanceSystem has setSavingsGoal(double target, String month)
//
// Styled with the MindMarket design system (see Theme.java / STYLE_GUIDE.md):
// white 50px card on cream, sandstone inputs, coral action pill, and a
// sandstone-track goal progress bar with a Fresh Grass fill.
public class GoalPanel extends JPanel {
    private JTextField targetField = new JTextField(10);
    private JTextField monthField = new JTextField(10);
    private JProgressBar goalBar = buildGoalBar();

    public GoalPanel(FinanceSystem system) {
        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);

        // white rounded card holds the form
        JPanel card = Theme.card();
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 8, 0);

        JLabel title = new JLabel("My Savings Goals");
        title.setFont(Theme.fontMedium(30));
        title.setForeground(Theme.INK);
        card.add(title, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 24, 0);
        card.add(Theme.mutedLabel("Set how much you want to save each month", 15), gbc);

        gbc.gridwidth = 1;
        gbc.insets = new Insets(8, 0, 8, 8);
        gbc.gridy++;
        card.add(Theme.mutedLabel("Target amount (RM)", 15), gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(8, 0, 8, 0);
        Theme.styleInput(targetField);
        card.add(targetField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.insets = new Insets(8, 0, 8, 8);
        card.add(Theme.mutedLabel("Month (e.g. 2026-12)", 15), gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(8, 0, 8, 0);
        Theme.styleInput(monthField);
        card.add(monthField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 0, 0, 0);
        JButton save = Theme.actionPill("Set Goal");
        card.add(save, gbc);

        add(card, BorderLayout.NORTH);

        // goal progress bar: sandstone track, Sky Pop fill
        JPanel barPanel = Theme.surface(Theme.WHITE, Theme.RADIUS_SMALL, true);
        barPanel.setLayout(new BorderLayout());
        barPanel.setBorder(BorderFactory.createEmptyBorder(16, 21, 16, 21));
        barPanel.add(goalBar, BorderLayout.CENTER);
        add(barPanel, BorderLayout.SOUTH);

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

    // Flat editorial progress bar: sandstone track, Sky Pop fill.
    private JProgressBar buildGoalBar() {
        JProgressBar bar = new JProgressBar() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int width = getWidth();
                int height = Math.min(14, getHeight());
                int y = (getHeight() - height) / 2;
                g2.setColor(Theme.SANDSTONE);
                g2.fillRoundRect(0, y, width, height, height, height);
                int fill = (int) (width * Math.min(1.0, getPercentComplete()));
                if (fill > 0) {
                    g2.setColor(Theme.BLUE);
                    g2.fillRoundRect(0, y, fill, height, height, height);
                }
                g2.dispose();
            }
        };
        bar.setOpaque(false);
        bar.setBorderPainted(false);
        bar.setStringPainted(false);
        return bar;
    }
}
