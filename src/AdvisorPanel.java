import javax.swing.*;
import java.awt.*;

// AdvisorPanel - the Financial Advisor screen.
//
// Shows the offline DORMCOIN ADVISOR summary (balance, spending breakdown,
// tips, savings goal progress) built by FinanceSystem.getAdvice(), and adds
// an AI chat layer on top: quick-prompt pills, a question input row and a
// sky-blue Send pill. Questions go to Google Gemini through AIService when
// config.txt has a real key; otherwise the offline summary is the graceful
// fallback. All network calls run on SwingWorkers so the UI never freezes.
public class AdvisorPanel extends JPanel {
    private final FinanceSystem system;
    private final AIService ai = new AIService();
    private final JTextArea output = new JTextArea(12, 40);
    private final JTextField questionField = new JTextField();
    private JButton getAdviceButton;
    private JButton sendButton;

    public AdvisorPanel(FinanceSystem system) {
        this.system = system;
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
        header.add(Theme.mutedLabel(
                "Personalized AI & offline tips from your real transactions", 15),
                BorderLayout.SOUTH);
        ((java.awt.BorderLayout) header.getLayout()).setVgap(8);
        add(headerWrap(header), BorderLayout.NORTH);

        // ---- scrollable response area (unchanged styling) ----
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
        scroll.getVerticalScrollBar().setUnitIncrement(16);  // smooth scrolling
        card.add(scroll, BorderLayout.CENTER);

        // ---- below the response box: quick prompts + question row + Get Advice ----
        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));

        controls.add(quickPromptRow());
        controls.add(Box.createVerticalStrut(8));
        controls.add(questionRow());
        controls.add(getAdviceRow());

        card.add(controls, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        // ---- actions ----
        getAdviceButton.addActionListener(e -> refreshOfflineAdvice());
        sendButton.addActionListener(e -> sendQuestion(questionField.getText()));
        questionField.addActionListener(e -> sendQuestion(questionField.getText()));

        // show the offline summary immediately when the window opens
        refreshOfflineAdvice();
    }

    // Three quick-prompt pill buttons in DormCoin theme colors; clicking one
    // immediately sends that question to the AI.
    private JPanel quickPromptRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);

        JButton spending = Theme.pill("Analyze my spending",
                Theme.SANDSTONE, Theme.INK, null);
        JButton goal = Theme.pill("How to hit my savings goal faster?",
                Theme.SANDSTONE, Theme.INK, null);
        JButton budget = Theme.pill("Check my budget health",
                Theme.SANDSTONE, Theme.INK, null);

        spending.addActionListener(e -> sendQuestion(spending.getText()));
        goal.addActionListener(e -> sendQuestion(goal.getText()));
        budget.addActionListener(e -> sendQuestion(budget.getText()));

        row.add(spending);
        row.add(goal);
        row.add(budget);
        return row;
    }

    // Wide rounded question field ("Ask DormCoin AI about your money...",
    // Enter-to-send) paired with a sky-blue Send pill on the right.
    private JPanel questionRow() {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);

        Theme.styleInput(questionField);
        questionField.setColumns(28);

        // sandstone input is rectangular; wrap it in the rounded theme look
        // by reusing the theme's input styling as-is (consistent with other
        // panels) - placeholder via FocusListener-free approach below.
        questionField.setForeground(Theme.STONE);
        questionField.setText("Ask DormCoin AI about your money...");

        questionField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                if (questionField.getText().equals(
                        "Ask DormCoin AI about your money...")) {
                    questionField.setText("");
                    questionField.setForeground(Theme.INK);
                }
            }
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                if (questionField.getText().trim().isEmpty()) {
                    questionField.setForeground(Theme.STONE);
                    questionField.setText("Ask DormCoin AI about your money...");
                }
            }
        });

        sendButton = Theme.pill("Send", Theme.SKY, Theme.WHITE, null);

        row.add(questionField, BorderLayout.CENTER);
        row.add(sendButton, BorderLayout.EAST);
        return row;
    }

    // Coral Get Advice pill, neatly aligned below the question row; it
    // refreshes the offline DormCoin summary anytime.
    private JPanel getAdviceRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 12));
        row.setOpaque(false);
        getAdviceButton = Theme.actionPill("Get Advice");
        row.add(getAdviceButton);
        return row;
    }

    // ---- offline summary (fallback + the text shown when the window opens) ----

    private void refreshOfflineAdvice() {
        setBusy(true, "Getting your offline DormCoin summary...");
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                try {
                    return system.getAdvice();
                } catch (Exception ex) {
                    return "Could not get advice: " + ex.getMessage();
                }
            }
            @Override protected void done() {
                String text;
                try {
                    text = get();
                } catch (Exception e) {
                    text = "Could not get advice: " + e.getMessage();
                }
                if (ai.isConfigured()) {
                    output.setText(text);
                } else {
                    output.setText(ai.configNote() + "\n\n---\n\n" + text);
                }
                scrollToTop();
                setBusy(false, null);
            }
        }.execute();
    }

    // ---- AI questions (Gemini via AIService, offline fallback on failure) ----

    private void sendQuestion(String rawQuestion) {
        String question = rawQuestion.trim();
        if (question.isEmpty()
                || question.equals("Ask DormCoin AI about your money...")) {
            return;
        }
        questionField.setText("");
        questionField.setForeground(Theme.INK);
        setBusy(true, "DormCoin AI is thinking...");

        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() throws Exception {
                return ai.ask(question, buildFinanceContext());
            }
            @Override protected void done() {
                String reply;
                try {
                    reply = get();
                    appendExchange(question, reply);
                } catch (Exception e) {
                    // graceful fallback: offline summary + why AI failed
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    String note = (cause instanceof AIServiceException)
                            ? cause.getMessage() : e.getMessage();
                    appendExchange(question,
                            "AI is unavailable right now (" + note + ")\n\n"
                          + "Here is your offline DormCoin summary instead:\n\n"
                          + system.getAdvice());
                }
                scrollToTop();
                setBusy(false, null);
            }
        }.execute();
    }

    // Builds a compact plain-text context of the current user's real data:
    // transactions, category budgets and the savings goal + saved progress.
    private String buildFinanceContext() {
        StringBuilder sb = new StringBuilder();
        try {
            sb.append("User: ").append(system.getCurrentUser().getUsername())
              .append("\n\nTRANSACTIONS (date | type | category | RM | note):\n");
            Transaction[] all = system.getTransactions();
            int count = system.getTransactionCount();
            String username = system.getCurrentUser().getUsername();
            int shown = 0;
            for (int i = 0; i < count && shown < 60; i++) {
                if (all[i].getUsername().equalsIgnoreCase(username)) {
                    sb.append(all[i].describe()).append("\n");
                    shown++;
                }
            }

            sb.append("\nCATEGORY BUDGETS (category | monthly limit RM):\n");
            int budgetCount = system.getBudgetCount();
            if (budgetCount == 0) {
                sb.append("(none set)\n");
            }
            for (int i = 0; i < budgetCount; i++) {
                if (system.getBudgetUsernames()[i].equalsIgnoreCase(username)) {
                    sb.append(system.getBudgetCategories()[i]).append(" | RM ")
                      .append(String.format("%.2f", system.getBudgetLimits()[i]))
                      .append("\n");
                }
            }

            double goal = system.getGoalTarget(system.getGoalMonth());
            double saved = system.getTotalSavedAmount();
            sb.append("\nSAVINGS GOAL: target RM ")
              .append(String.format("%.2f", goal))
              .append(" for ").append(system.getGoalMonth())
              .append(" | saved so far RM ")
              .append(String.format("%.2f", saved)).append("\n");
        } catch (Exception e) {
            sb.append("(could not read all finance data: ").append(e.getMessage())
              .append(")\n");
        }
        return sb.toString();
    }

    // ---- small UI helpers ----

    private void appendExchange(String question, String answer) {
        output.setText("You: " + question + "\n\nDormCoin AI: " + answer);
    }

    private void setBusy(boolean busy, String message) {
        if (busy && message != null && output.getText().isEmpty()) {
            output.setText(message);
        } else if (busy && message != null) {
            output.setText(output.getText() + "\n\n" + message);
        }
        getAdviceButton.setEnabled(!busy);
        sendButton.setEnabled(!busy);
        questionField.setEnabled(!busy);
    }

    private void scrollToTop() {
        output.setCaretPosition(0);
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
