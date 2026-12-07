// ASSUMPTION: Transaction (Member 2) has getType(), getCategory(), getAmount().
// If their getter names differ, change them in this file.
public class AIAdvisor {

    // How much you can spend per day and still reach the goal
    public double dailyLimit(double balance, double goal, int daysLeft) {
        if (daysLeft <= 0) return 0;
        return (balance - goal) / daysLeft;
    }

    public String monthsNeeded(double goal, double monthlySaving) {
        if (monthlySaving <= 0) return "not possible yet";
        return String.format("%.1f", goal / monthlySaving);
    }

    // Category with the highest total expense
    public String topCategory(Transaction[] t, int count) {
        String[] names = new String[count];
        double[] totals = new double[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (!t[i].getType().equals("EXPENSE")) continue;
            int j = -1;
            for (int k = 0; k < n; k++) {
                if (names[k].equals(t[i].getCategory())) { j = k; break; }
            }
            if (j == -1) { names[n] = t[i].getCategory(); totals[n] = 0; j = n; n++; }
            totals[j] += t[i].getAmount();
        }
        int best = -1;
        for (int k = 0; k < n; k++) {
            if (best == -1 || totals[k] > totals[best]) best = k;
        }
        return best == -1 ? "none" : names[best];
    }

    // Expenses more than 2x the average of their category
    public String[] findUnusualExpenses(Transaction[] t, int count) {
        String[] result = new String[count];
        int found = 0;
        for (int i = 0; i < count; i++) {
            if (!t[i].getType().equals("EXPENSE")) continue;
            double sum = 0;
            int num = 0;
            for (int j = 0; j < count; j++) {
                if (t[j].getType().equals("EXPENSE")
                        && t[j].getCategory().equals(t[i].getCategory())) {
                    sum += t[j].getAmount();
                    num++;
                }
            }
            double avg = sum / num;
            if (t[i].getAmount() > 2 * avg) {
                result[found++] = t[i].getCategory() + ": RM "
                        + String.format("%.2f", t[i].getAmount());
            }
        }
        String[] trimmed = new String[found];
        for (int i = 0; i < found; i++) trimmed[i] = result[i];
        return trimmed;
    }

    // Asks the real AI. If it fails, returns simple rule-based advice instead.
    public String getAdvice(Transaction[] t, int count, double balance,
                            double goal, int daysLeft, double monthlySaving) {
        String top = topCategory(t, count);
        double daily = dailyLimit(balance, goal, daysLeft);
        String[] unusual = findUnusualExpenses(t, count);

        StringBuilder odd = new StringBuilder();
        for (int i = 0; i < unusual.length; i++) {
            if (i > 0) odd.append("; ");
            odd.append(unusual[i]);
        }
        if (unusual.length == 0) odd.append("none");

        String prompt = "You are a friendly finance advisor for a student. "
                + "Balance: RM " + String.format("%.2f", balance) + ". "
                + "Savings goal: RM " + String.format("%.2f", goal) + ". "
                + "Days left this month: " + daysLeft + ". "
                + "Safe daily spending: RM " + String.format("%.2f", daily) + ". "
                + "Biggest spending category: " + top + ". "
                + "Unusual expenses: " + odd + ". "
                + "Give 3 short, practical tips in plain text, under 80 words in total.";

        AIHelper helper = new AIHelper();
        try {
            String reply = helper.ask(prompt);
            helper.logReply(reply);
            return reply;
        } catch (AIServiceException e) {
            return "[AI is unavailable: " + e.getMessage() + "]\n"
                    + "Basic advice: " + ruleAdvice(top, daily, goal, monthlySaving, unusual.length);
        }
    }

    private String ruleAdvice(String top, double daily, double goal,
                              double monthlySaving, int unusualCount) {
        StringBuilder s = new StringBuilder();
        if (goal > 0 && daily < 0) {
            s.append("You cannot reach your goal this month at your current balance. ");
        } else if (goal > 0) {
            s.append("Spend no more than RM ").append(String.format("%.2f", daily))
              .append(" per day to reach your goal. ");
        }
        if (!top.equals("none")) {
            s.append("Your biggest spending is on ").append(top)
              .append(", so try cutting it by 20%. ");
        }
        if (unusualCount > 0) {
            s.append("You have ").append(unusualCount).append(" unusually large expense(s). ");
        }
        if (goal > 0) {
            s.append("Months needed at your current saving: ")
              .append(monthsNeeded(goal, monthlySaving)).append(".");
        }
        return s.toString().trim();
    }
}
