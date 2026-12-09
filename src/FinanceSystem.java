import java.io.IOException;

public class FinanceSystem {

    private static final int INITIAL_CAPACITY = 50;
    private User[] users;
    private int userCount;
    private User currentUser;      // null when nobody is logged in

    private int nextStudentNumber; // for generating S001, S002, ...

    public FinanceSystem() {
        users = new User[INITIAL_CAPACITY];
        userCount = 0;
        currentUser = null;
        nextStudentNumber = 1;
    }

   // register, cannot duplicate with other username or invalid characters.
    public Student register(String fullName, String username, String password,
                            String matricNo) throws DuplicateUserException {

        checkField(fullName, "Full name");
        checkField(username, "Username");
        checkField(password, "Password");
        checkField(matricNo, "Matric number");

        if (findByUsername(username) != null) {
            throw new DuplicateUserException(
                    "Username '" + username + "' is already taken.");
        }
        if (matricNumberExists(matricNo)) {
            throw new DuplicateUserException(
                    "Matric number '" + matricNo + "' is already registered.");
        }

        String id = String.format("S%03d", nextStudentNumber);
        Student student = new Student(id, fullName.trim(), username.trim(),
                                      password, matricNo.trim());
        addUser(student);
        nextStudentNumber++;
        return student;
    }

// login, invalid if no username exists, empty spaces or password wrong
    public User login(String username, String password) throws InvalidLoginException {
        if (username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()) {
            throw new InvalidLoginException("Please enter both username and password.");
        }

        User user = findByUsername(username);
        if (user == null) {
            throw new InvalidLoginException("No account found with that username.");
        }
        if (!user.checkPassword(password)) {
            throw new InvalidLoginException("Incorrect password.");
        }

        currentUser = user;
        return user;
    }

    public void logout() {
        currentUser = null;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    //add user to array
    private void addUser(User user) {
        if (userCount == users.length) {
            growArray();
        }
        users[userCount] = user;
        userCount++;
    }

    //double the array size if more users, then copies the old elements
    private void growArray() {
        User[] bigger = new User[users.length * 2];
        for (int i = 0; i < userCount; i++) {
            bigger[i] = users[i];
        }
        users = bigger;
    }

    // returns user with the username or null
    private User findByUsername(String username) {
        if (username == null) {
            return null;
        }
        String wanted = username.trim();
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUsername().equalsIgnoreCase(wanted)) {
                return users[i];
            }
        }
        return null;
    }

    private boolean matricNumberExists(String matricNo) {
        String wanted = matricNo.trim();
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Student) {
                Student s = (Student) users[i];
                if (s.getMatricNo().equalsIgnoreCase(wanted)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void checkField(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " cannot be empty.");
        }
        if (value.contains(",")) {
            throw new IllegalArgumentException(label + " cannot contain a comma.");
        }
    }

// return the number of registered students, only admin can see this
    public int countStudents() {
        int count = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Student) {
                count++;
            }
        }
        return count;
    }

   
    // default admin if no admin created yet with password of admin123
    public void ensureDefaultAdmin() {
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Admin) {
                return;
            }
        }
        addUser(new Admin("A001", "System Admin", "admin", "admin123", "STAFF001"));
    }

  // file manager, only first getUser filled in this internal aray
    public User[] getUsers() {
        return users;
    }

    public int getUserCount() {
        return userCount;
    }

    public void addLoadedUser(User user) {
        addUser(user);

        if (user instanceof Student) {
            String id = user.getUserId();            // e.g. "S007"
            try {
                int number = Integer.parseInt(id.substring(1));
                if (number >= nextStudentNumber) {
                    nextStudentNumber = number + 1;
                }
            } catch (NumberFormatException e) {
                // ignore ids that don't follow the pattern
            }
        }
    }

    // ------------------------------------------------------------------
    //  Bridge methods for the panels (BudgetPanel, GoalPanel, AdvisorPanel).
    //  These store data in plain arrays (no collections) and use the
    //  Budget / SavingsGoal / AIAdvisor classes from the other members.
    // ------------------------------------------------------------------

    private Budget[] budgets;              // plain array of budgets
    private int budgetCount;
    private SavingsGoal[] goals;           // plain array of savings goals
    private int goalCount;
    private FileManager fileManager;       // used for AI advisor + saving files
    private AIAdvisor advisor = new AIAdvisor();

    // Sets (or replaces) the budget limit for one category of the current user.
    public void setBudget(String category, double limit) {
        String username = currentUser.getUsername();
        for (int i = 0; i < budgetCount; i++) {
            if (budgets[i].getUsername().equalsIgnoreCase(username)
                    && budgets[i].getCategory().equalsIgnoreCase(category)) {
                budgets[i] = new Budget(username, category, limit);  // replace
                saveDataQuietly();
                return;
            }
        }
        if (budgets == null) budgets = new Budget[50];
        if (budgetCount == budgets.length) {
            Budget[] bigger = new Budget[budgets.length * 2];
            for (int i = 0; i < budgetCount; i++) bigger[i] = budgets[i];
            budgets = bigger;
        }
        budgets[budgetCount] = new Budget(username, category, limit);
        budgetCount++;
        saveDataQuietly();
    }

    // Sets (or replaces) the savings goal of the current user.
    // Throws InvalidGoalException when the target is not a positive number.
    public void setSavingsGoal(double target, String month) throws InvalidGoalException {
        String username = currentUser.getUsername();
        // replace the user's existing goal for that month (same user AND month)
        for (int i = 0; i < goalCount; i++) {
            if (goals[i].getMonth().equalsIgnoreCase(month)
                    && goals[i].getUsername().equalsIgnoreCase(username)) {
                goals[i] = new SavingsGoal(username, target, month);
                saveDataQuietly();
                return;
            }
        }
        if (goals == null) goals = new SavingsGoal[50];
        if (goalCount == goals.length) {
            SavingsGoal[] bigger = new SavingsGoal[goals.length * 2];
            for (int i = 0; i < goalCount; i++) bigger[i] = goals[i];
            goals = bigger;
        }
        goals[goalCount] = new SavingsGoal(username, target, month);
        goalCount++;
        saveDataQuietly();
    }

    // Returns AI advice text built from the current user's transactions
    // (uses AIAdvisor polymorphically over Income/Expense).
    public String getAdvice() {
        if (fileManager == null) {
            fileManager = new FileManager();
            try {
                fileManager.loadTransactions();
            } catch (Exception e) {
                return "Could not load transactions: " + e.getMessage();
            }
        }
        Transaction[] all = fileManager.getTransactions();
        int count = fileManager.getTransactionCount();
        String username = currentUser.getUsername();

        // keep only this user's transactions in a plain array
        Transaction[] mine = new Transaction[count];
        int mineCount = 0;
        for (int i = 0; i < count; i++) {
            if (all[i].getUsername().equalsIgnoreCase(username)) {
                mine[mineCount] = all[i];
                mineCount++;
            }
        }

        double balance = 0;
        for (int i = 0; i < mineCount; i++) {
            balance += mine[i].getSignedAmount();  // polymorphic
        }
        double goal = 0;
        for (int i = 0; i < goalCount; i++) {
            if (goals[i].getUsername().equalsIgnoreCase(username)) {
                goal = goals[i].getTargetAmount();
            }
        }
        // real monthly saving = total income - total expense (never negative)
        double monthlySaving = 0;
        for (int i = 0; i < mineCount; i++) {
            monthlySaving += mine[i].getSignedAmount();
        }
        if (monthlySaving < 0) monthlySaving = 0;
        // real calendar math: days left in the CURRENT month
        java.time.LocalDate today = java.time.LocalDate.now();
        int daysLeftInMonth = today.lengthOfMonth() - today.getDayOfMonth();
        double savedTowardGoal = getTotalSavedAmount();
        return advisor.getAdvice(mine, mineCount, balance, goal, daysLeftInMonth,
                monthlySaving, savedTowardGoal, goalDate());
    }

    // Lets a launcher wire the shared FileManager (for MainFrame + getAdvice).
    // Also pulls any budgets/goals the FileManager loaded from .txt into
    // this system's own plain arrays, so they display after a restart.
    public void setFileManager(FileManager fileManager) {
        this.fileManager = fileManager;

        if (budgets == null) budgets = new Budget[50];
        String[] bu = fileManager.getBudgetUsernames();
        String[] bc = fileManager.getBudgetCategories();
        double[] bl = fileManager.getBudgetLimits();
        for (int i = 0; i < fileManager.getBudgetCount(); i++) {
            budgets[i] = new Budget(bu[i], bc[i], bl[i]);
            if (i >= budgetCount) budgetCount = i + 1;
        }

        if (goals == null) goals = new SavingsGoal[50];
        String[] gu = fileManager.getGoalUsernames();
        String[] gt = fileManager.getGoalTargets();
        String[] gd = fileManager.getGoalMonths();
        for (int i = 0; i < fileManager.getGoalCount(); i++) {
            try {
                goals[i] = new SavingsGoal(gu[i],
                        Double.parseDouble(gt[i]), gd[i]);
                if (i >= goalCount) goalCount = i + 1;
            } catch (InvalidGoalException | NumberFormatException e) {
                // skip broken goal lines
            }
        }
    }

    // ---- accessors used by BudgetPanel / GoalPanel (plain arrays only) ----

    // transactions of the current user, from the shared FileManager
    public Transaction[] getTransactions() {
        if (fileManager == null) return new Transaction[0];
        return fileManager.getTransactions();
    }

    public int getTransactionCount() {
        if (fileManager == null) return 0;
        return fileManager.getTransactionCount();
    }

    public String[] getBudgetUsernames() {
        if (budgets == null) return new String[0];
        String[] out = new String[budgetCount];
        for (int i = 0; i < budgetCount; i++) out[i] = budgets[i].getUsername();
        return out;
    }

    public String[] getBudgetCategories() {
        if (budgets == null) return new String[0];
        String[] out = new String[budgetCount];
        for (int i = 0; i < budgetCount; i++) out[i] = budgets[i].getCategory();
        return out;
    }

    public double[] getBudgetLimits() {
        if (budgets == null) return new double[0];
        double[] out = new double[budgetCount];
        for (int i = 0; i < budgetCount; i++) out[i] = budgets[i].getLimit();
        return out;
    }

    public int getBudgetCount() { return budgetCount; }

    // the current user's savings goal target for a month (0 = none)
    public double getGoalTarget(String month) {
        for (int i = 0; i < goalCount; i++) {
            if (goals[i].getMonth().equalsIgnoreCase(month)
                    && goals[i].getUsername().equalsIgnoreCase(
                            currentUser.getUsername())) {
                return goals[i].getTargetAmount();
            }
        }
        return 0;
    }

    // the active goal's full target date (dd/MM/yyyy), or ""
    private String goalDate() {
        String m = getGoalMonth();
        return m;   // stored as dd/MM/yyyy since the goal-date update
    }

    // Total saved toward the goal: sums Math.abs(amount) of EVERY
    // transaction of the current user whose category CONTAINS "savings"
    // (case-insensitive), so names like "\uD83C\uDFE6 Savings" or
    // "Bank Savings" still match. Never reads a stored field - always
    // computed live from the Transaction[] array.
    public double getTotalSavedAmount() {
        return calculateSavingsTotal(
                currentUser == null ? "" : currentUser.getUserId());
    }

    // Sums Math.abs(amount) over the ENTIRE transactions array for the
    // logged-in user where the category CONTAINS "Saving" (case-
    // insensitive), so "Savings" and "\uD83C\uDFE6 Savings" both match.
    // Prints a DEBUG line so the console shows the calculated total.
    public double calculateSavingsTotal(String userId) {
        double total = 0;
        Transaction[] all = getTransactions();
        int count = getTransactionCount();
        String username = currentUser == null ? "" : currentUser.getUsername();
        for (int i = 0; i < count; i++) {
            if (!all[i].getUsername().equalsIgnoreCase(username)) continue;
            String cat = all[i].getCategory();
            if (cat != null && cat.toLowerCase().contains("saving")) {
                total += Math.abs(all[i].getAmount());
            }
        }
        System.out.println("DEBUG Savings Total: " + total);
        return total;
    }

    // returns the user's most recent goal month (last one added)
    public String getGoalMonth() {
        for (int i = goalCount - 1; i >= 0; i--) {
            if (goals[i].getUsername().equalsIgnoreCase(
                    currentUser.getUsername())) {
                return goals[i].getMonth();
            }
        }
        return "";
    }

    // Saves users quietly (used by LoginFrame after registering)
    public void saveUsersQuietly() {
        if (fileManager == null) {
            return;
        }
        try {
            fileManager.saveUsers(this);
        } catch (IOException e) {
            // ignored on purpose: GUI keeps working without the file
        }
    }

    // Saves users/budgets/goals quietly - file problems must not crash the GUI
    private void saveDataQuietly() {
        if (fileManager == null) {
            return;
        }
        try {
            fileManager.saveUsers(this);
            // save from THIS system's own arrays (FileManager arrays are
            // only filled by loadBudgets, so they would be stale here)
            String[] bu = new String[budgetCount];
            String[] bc = new String[budgetCount];
            double[] bl = new double[budgetCount];
            for (int i = 0; i < budgetCount; i++) {
                bu[i] = budgets[i].getUsername();
                bc[i] = budgets[i].getCategory();
                bl[i] = budgets[i].getLimit();
            }
            fileManager.saveBudgets(bu, bc, bl, budgetCount);

            // goals: plain-array accessors -> parallel arrays for the file
            String[] gu = new String[goalCount];
            String[] gt = new String[goalCount];
            String[] gd = new String[goalCount];
            for (int i = 0; i < goalCount; i++) {
                gu[i] = goals[i].getUsername();
                gt[i] = String.valueOf(goals[i].getTargetAmount());
                gd[i] = goals[i].getMonth();   // full dd/MM/yyyy date
            }
            fileManager.saveGoals(gu, gt, gd, goalCount);
        } catch (IOException e) {
            // ignored on purpose: GUI keeps working without the file
        }
    }
}
