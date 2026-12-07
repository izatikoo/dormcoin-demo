import javax.swing.*;
import java.awt.*;

// ASSUMPTION: FinanceSystem has setBudget(String category, double limit)
//
// Styled with the MindMarket design system (see Theme.java / STYLE_GUIDE.md):
// white 50px card on cream, sandstone inputs, coral action pill, and a
// sandstone-track budget progress bar with Fresh Grass / Sky Pop /
// Coral Pop / Sunshine Pop fills.
public class BudgetPanel extends JPanel {
    private JTextField categoryField = new JTextField(15);
    private JTextField limitField = new JTextField(10);
    private JProgressBar budgetBar = buildBudgetBar();

    public BudgetPanel(FinanceSystem system) {
        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);

        // white rounded card holds the form (elevated on the cream canvas)
        JPanel card = Theme.card();
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 8, 0);

        JLabel title = new JLabel("My Budgets");
        title.setFont(Theme.fontMedium(30));
        title.setForeground(Theme.INK);
        card.add(title, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 24, 0);
        card.add(Theme.mutedLabel("Set a monthly spending limit per category", 15), gbc);

        gbc.gridwidth = 1;
        gbc.insets = new Insets(8, 0, 8, 8);
        gbc.gridy++;
        card.add(Theme.mutedLabel("Category (e.g. Food)", 15), gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(8, 0, 8, 0);
        Theme.styleInput(categoryField);
        card.add(categoryField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.insets = new Insets(8, 0, 8, 8);
        card.add(Theme.mutedLabel("Limit (RM)", 15), gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(8, 0, 8, 0);
        Theme.styleInput(limitField);
        card.add(limitField, gbc);

        // coral pill is the action trigger, with a white dot
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 0, 0, 0);
        JButton save = Theme.actionPill("Set Budget");
        card.add(save, gbc);

        add(card, BorderLayout.NORTH);

        // budget progress bar: sandstone track, chromatic fill
        JPanel barPanel = Theme.surface(Theme.WHITE, Theme.RADIUS_SMALL, true);
        barPanel.setLayout(new BorderLayout());
        barPanel.setBorder(BorderFactory.createEmptyBorder(16, 21, 16, 21));
        barPanel.add(budgetBar, BorderLayout.CENTER);
        add(barPanel, BorderLayout.SOUTH);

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

    // Flat editorial progress bar: sandstone track, Fresh Grass fill.
    // (Hook: when spent-amount data is available, the fill can switch to
    // Coral Pop when the budget is exceeded, per Budget.isOver().)
    private JProgressBar buildBudgetBar() {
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
                    g2.setColor(Theme.GREEN);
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
