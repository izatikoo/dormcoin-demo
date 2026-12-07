import javax.swing.*;
import java.awt.*;

// ASSUMPTION: FinanceSystem.getAdvice() returns a String (it calls AIAdvisor.getAdvice)
public class AdvisorPanel extends JPanel {
    private JTextArea output = new JTextArea(10, 40);

    public AdvisorPanel(FinanceSystem system) {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);

        JButton ask = new JButton("Get AI Advice");
        add(ask, BorderLayout.NORTH);
        add(new JScrollPane(output), BorderLayout.CENTER);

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
}
