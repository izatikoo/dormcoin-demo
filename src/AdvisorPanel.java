import javax.swing.*;
import java.awt.*;

// ASSUMPTION: FinanceSystem.getAdvice() returns a String (it calls AIAdvisor.getAdvice)
//
// Styled with the DormCoin design system:
// white 50px card on cream, coral action pill, ink text on a white dense-data
// surface (20px radius) inside a hairline-bordered scroll area.
public class AdvisorPanel extends JPanel {
    private JTextArea output = new JTextArea(12, 40);

    public AdvisorPanel(FinanceSystem system) {
        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);
        setMinimumSize(new Dimension(680, 560));   // roomy, never clips

        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(12, 12));
        card.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        // clean gap from the window's left edge, aligning with the card
        header.setBorder(BorderFactory.createEmptyBorder(0, 30, 0, 0));

        JLabel title = new JLabel("Financial Advisor");
        title.setFont(Theme.fontDisplay(28));
        title.setForeground(Theme.INK);
        header.add(title, BorderLayout.NORTH);
        header.add(Theme.mutedLabel("Personalized tips from your real transactions - works offline", 15),
                BorderLayout.SOUTH);
        ((java.awt.BorderLayout) header.getLayout()).setVgap(8);
        add(headerWrap(header), BorderLayout.NORTH);

        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        output.setBackground(Theme.WHITE);
        output.setForeground(Theme.INK);
        output.setCaretColor(Theme.INK);
        output.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.HAIRLINE));
        scroll.getViewport().setBackground(Theme.WHITE);
        card.add(scroll, BorderLayout.CENTER);

        // coral pill is the action trigger; the offline advisor answers
        // instantly when the online AI is not configured
        JButton ask = Theme.actionPill("Get Advice");
        JPanel footer = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 12));
        footer.setOpaque(false);
        footer.add(ask);
        card.add(footer, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);

        ask.addActionListener(e -> {
            output.setText("Thinking...");
            ask.setEnabled(false);
            // Run in background so the window does not freeze
            new Thread(() -> {
                String advice;
                try {
                    advice = system.getAdvice();
                } catch (Exception ex) {
                    advice = "Could not get advice: " + ex.getMessage();
                }
                final String result = advice;
                SwingUtilities.invokeLater(() -> {
                    output.setText(result);
                    ask.setEnabled(true);
                });
            }).start();
        });
    }

    // keeps the header spacing tidy on the cream canvas
    private JPanel headerWrap(JPanel header) {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        wrap.add(header, BorderLayout.CENTER);
        return wrap;
    }
}
