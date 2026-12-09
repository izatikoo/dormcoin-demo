public class SavingsGoal {
    private String username, month;
    private double targetAmount;

    public SavingsGoal(String username, double targetAmount, String month)
            throws InvalidGoalException {
        if (targetAmount <= 0) throw new InvalidGoalException("Goal must be more than 0");
        this.username = username;
        this.targetAmount = targetAmount;
        this.month = month;
    }

    public String getUsername() { return username; }
    public double getTargetAmount() { return targetAmount; }
    public String getMonth() { return month; }

    // Format: username,target,date  (date = full dd/MM/yyyy, e.g. 31/01/2027)
    public String toFileString() { return username + "," + targetAmount + "," + month; }
}
