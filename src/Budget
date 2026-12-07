public class Budget {
    private String username, category;
    private double limit;

    public Budget(String username, String category, double limit) {
        this.username = username;
        this.category = category;
        this.limit = limit;
    }

    public boolean isNearLimit(double spent) { return spent >= 0.8 * limit; }
    public boolean isOver(double spent) { return spent > limit; }

    public String getUsername() { return username; }
    public String getCategory() { return category; }
    public double getLimit() { return limit; }

    // Format: username,category,limit
    public String toFileString() { return username + "," + category + "," + limit; }
}
