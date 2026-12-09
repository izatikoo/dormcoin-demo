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
        return getAdvice(t, count, balance, goal, daysLeft, monthlySaving, 0, "");
    }

    // Full version: also knows how much the user saved via "Savings"
    // transactions and the goal's target date (dd/MM/yyyy).
    public String getAdvice(Transaction[] t, int count, double balance,
                            double goal, int daysLeft, double monthlySaving,
                            double savedTowardGoal, String targetDate) {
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

        // Try the online AI helper first. If config.txt is missing or the
        // service is unreachable, fall back to the smart OFFLINE advisor
        // built from the user's real numbers - the user never sees a
        // config error.
        AIHelper helper = new AIHelper();
        if (helper.isConfigured()) {
            try {
                String reply = helper.ask(prompt);
                helper.logReply(reply);
                return reply;
            } catch (AIServiceException e) {
                // fall through to offline advice below
            }
        }
        return offlineAdvice(t, count, balance, goal, daysLeft, top, daily,
                monthlySaving, savedTowardGoal, targetDate);
    }

    // Smart offline student advisor: analyzes the actual transactions
    // (top category, unusual expenses, remaining budget) plus balance,
    // savings goal and days left, then produces personalized, actionable
    // advice - no internet or config needed.
    private String offlineAdvice(Transaction[] t, int count, double balance,
                                 double goal, int daysLeft, String top,
                                 double daily, double monthlySaving,
                                 double savedTowardGoal, String targetDate) {
        StringBuilder s = new StringBuilder();
        s.append("DORMCOIN ADVISOR\n");
        s.append("----------------\n\n");

        // 1. where the money stands (real days left in the month)
        s.append("Your balance is RM ").append(String.format("%.2f", balance));
        s.append(" with ").append(Math.max(0, daysLeft)).append(" day(s) left this month.\n");
        if (balance > 0) {
            s.append("That is about RM ").append(String.format("%.2f",
                    balance / Math.max(1, daysLeft)));
            s.append(" per day for food, transport and everything else.\n");
        }
        s.append("\n");

        // 2. spending breakdown - top categories with amounts
        double totalSpent = 0;
        String[] names = new String[count];
        double[] totals = new double[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (!t[i].getType().equals("EXPENSE")) continue;
            totalSpent += t[i].getAmount();
            int j = -1;
            for (int k = 0; k < n; k++) {
                if (names[k].equals(t[i].getCategory())) { j = k; break; }
            }
            if (j == -1) { names[n] = t[i].getCategory(); totals[n] = 0; j = n; n++; }
            totals[j] += t[i].getAmount();
        }
        if (n > 0) {
            s.append("SPENDING BREAKDOWN\n");
            // sort categories by total, biggest first (simple selection sort)
            for (int i = 0; i < n - 1; i++) {
                int best = i;
                for (int k = i + 1; k < n; k++) {
                    if (totals[k] > totals[best]) best = k;
                }
                String tn = names[i]; names[i] = names[best]; names[best] = tn;
                double tv = totals[i]; totals[i] = totals[best]; totals[best] = tv;
            }
            for (int i = 0; i < n && i < 3; i++) {
                s.append("  ").append(names[i]).append(": RM ")
                 .append(String.format("%.2f", totals[i])).append("\n");
            }
            s.append("\n");
        }

        // 3. actionable tip on the top category
        if (totalSpent > 0) {
            s.append("TIP 1 - Your biggest spending is ").append(top);
            s.append(". Cutting it by 20% would have saved you RM ");
            double topTotal = 0;
            for (int k = 0; k < n; k++) {
                if (names[k].equals(top)) topTotal = totals[k];
            }
            s.append(String.format("%.2f", topTotal * 0.2)).append(".\n");
        }

        // 4. daily limit vs the goal
        if (goal > 0) {
            if (daily > 0) {
                s.append("TIP 2 - To reach your RM ").append(String.format("%.2f", goal));
                s.append(" goal, keep daily spending under RM ");
                s.append(String.format("%.2f", daily)).append(".\n");
            } else {
                s.append("TIP 2 - Your goal of RM ").append(String.format("%.2f", goal));
                s.append(" needs more income this month - consider Allowance / Salary top-ups.\n");
            }
            s.append("TIP 3 - ");
            if (monthlySaving > 0) {
                s.append("At RM ").append(String.format("%.2f", monthlySaving));
                s.append(" saved per month, you need about ");
                s.append(monthsNeeded(goal, monthlySaving));
                s.append(" more month(s) to reach it.\n");
            } else {
                s.append("You are not saving anything yet - start by putting ");
                s.append("aside 10% of every RM you receive.\n");
            }
        } else {
            s.append("TIP 2 - No savings goal set yet. Aim to save 20% of your income ");
            s.append("(RM ").append(String.format("%.2f", Math.max(0, balance) * 0.2));
            s.append(" would be a great start).\n");
            s.append("TIP 3 - Track every expense for one week; students who log daily ");
            s.append("typically cut 15% of impulse spending.\n");
        }

        // 5. SAVINGS GOAL PROGRESS section
        s.append("\nSAVINGS GOAL PROGRESS\n");
        if (goal > 0) {
            double saved = Math.max(0, savedTowardGoal);
            double remaining = Math.max(0, goal - saved);
            int pct = (int) Math.min(100, saved / goal * 100);
            s.append("  Saved: RM ").append(String.format("%.2f", saved));
            s.append(" of RM ").append(String.format("%.2f", goal));
            s.append(" (").append(pct).append("%)\n");
            if (targetDate != null && !targetDate.isEmpty()) {
                s.append("  Target date: ").append(targetDate).append("\n");
            }
            if (pct >= 100) {
                s.append("  Great news - you reached 100% of your goal! ");
                s.append("Consider setting a bigger one.\n");
            } else if (saved > 0) {
                s.append("  You still need RM ").append(String.format("%.2f", remaining));
                s.append(".\n");
                // exact days until the target date (java.time calendar math)
                long daysToDate = daysUntil(targetDate);
                if (daysToDate > 0) {
                    double perDay = remaining / daysToDate;
                    s.append("  You have ").append(daysToDate)
                     .append(" day(s) until ").append(targetDate).append(".\n");
                    s.append("  Save about RM ").append(String.format("%.2f", perDay));
                    s.append(" per day (RM ").append(String.format("%.2f", perDay * 30));
                    s.append(" per month) to reach the goal on time.\n");
                } else if (daysToDate == 0) {
                    s.append("  Your target date is TODAY - RM ");
                    s.append(String.format("%.2f", remaining)).append(" still to go!\n");
                } else {
                    s.append("  Your target date has passed. Consider picking a ");
                    s.append("new date in Goals and updating this goal.\n");
                }
                s.append("  Good start - keep logging your Savings deposits so this ");
                s.append("card grows every time you add money.\n");
            } else {
                s.append("  You have not saved toward this goal yet. Log a ");
                s.append("Savings transaction to start - every RM counts!\n");
            }
        } else {
            s.append("  No savings goal set - open Goals to pick a target ");
            s.append("amount and date, then log Savings transactions to track it.\n");
        }

        // 6. unusual expenses warning
        String[] unusual = findUnusualExpenses(t, count);
        if (unusual.length > 0) {
            s.append("\nWatch out: unusually large expense(s) detected - ");
            for (int i = 0; i < unusual.length && i < 3; i++) {
                if (i > 0) s.append(", ");
                s.append(unusual[i]);
            }
            s.append(".\n");
        }
        return s.toString();
    }

    // exact days from today until a dd/MM/yyyy target date,
    // using java.time LocalDate + ChronoUnit (-1 if unparseable)
    private long daysUntil(String ddMMyyyy) {
        try {
            java.time.format.DateTimeFormatter fmt =
                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
            java.time.LocalDate target = java.time.LocalDate.parse(ddMMyyyy, fmt);
            java.time.LocalDate today = java.time.LocalDate.now();
            return java.time.temporal.ChronoUnit.DAYS.between(today, target);
        } catch (Exception e) {
            return -1;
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
