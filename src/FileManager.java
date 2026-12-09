// FileManager.java
// Member 4 component: handles ALL file input/output for the app.
//
// Files used (all live in a "data" folder next to the project):
//   users.txt        -> one line per user, 6 parts, matches User.toFileLine():
//                       ROLE,userId,fullName,username,password,matricOrStaffId
//   transactions.txt -> one line per transaction, 7 parts, matches Transaction.toFileString():
//                       TYPE,id,username,date,amount,category,note
//   budgets.txt      -> one line per budget, 3 parts: username,category,limit
//   goals.txt        -> one line per goal, 3 parts: username,target,month
//
// Rules followed here:
//   - BufferedReader / BufferedWriter, reading and writing ONE line at a time
//   - line.split(",") to produce plain String[] arrays
//   - NO Files.readAllLines(), NO Java Collections (no ArrayList/HashMap...)
//   - plain arrays + int counters only
//   - DataFormatException is thrown for broken / malformed lines
//
// NOTE FOR TEAMMATES: FinanceSystem does not store transactions/budgets/goals
// yet, so this class keeps them in its own plain arrays with counters. When
// the TransactionPanel / BudgetPanel / GoalPanel teammates add storage
// (e.g. Transaction[] and getTransactionCount() on FinanceSystem), the load
// methods below can hand the loaded objects straight to the system instead.

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class FileManager {

    private static final String DATA_FOLDER = "data";

    // ---------- plain arrays + counters for transactions ----------
    private Transaction[] transactions;
    private int transactionCount;

    // ---------- plain arrays + counters for budgets (parallel arrays) ----------
    private String[] budgetUsernames;
    private String[] budgetCategories;
    private double[] budgetLimits;
    private int budgetCount;

    // ---------- plain arrays + counters for goals (parallel arrays) ----------
    private String[] goalUsernames;
    private String[] goalTargets;
    private String[] goalMonths;
    private int goalCount;

    public FileManager() {
        transactions = new Transaction[50];
        transactionCount = 0;

        budgetUsernames = new String[50];
        budgetCategories = new String[50];
        budgetLimits = new double[50];
        budgetCount = 0;

        goalUsernames = new String[50];
        goalTargets = new String[50];
        goalMonths = new String[50];
        goalCount = 0;
    }

    // ================================================================
    //  USERS
    // ================================================================

    // Saves every user in the system, one line at a time, using the
    // polymorphic user.toFileLine(). We must NOT call user.getPassword()
    // here because that method is protected in User - only subclasses
    // (Student/Admin) may use it, and they already do inside toFileLine().
    public void saveUsers(FinanceSystem financeSystem) throws IOException {
        File folder = new File(DATA_FOLDER);
        if (!folder.exists()) {
            folder.mkdirs();  // create the data folder if missing
        }

        BufferedWriter writer = new BufferedWriter(
                new FileWriter(new File(folder, "users.txt")));
        try {
            User[] users = financeSystem.getUsers();
            // save only the slots that actually hold a user
            for (int i = 0; i < financeSystem.getUserCount(); i++) {
                writer.write(users[i].toFileLine());
                writer.newLine();
            }
        } finally {
            writer.close();
        }
    }

    // Loads users one line at a time. Each valid line is turned into a
    // Student or Admin object (polymorphism: both are User) and handed to
    // financeSystem.addLoadedUser(...).
    public void loadUsers(FinanceSystem financeSystem)
            throws IOException, DataFormatException {

        File file = new File(DATA_FOLDER, "users.txt");
        if (!file.exists()) {
            return;  // first run: no file yet, nothing to load
        }

        BufferedReader reader = new BufferedReader(new FileReader(file));
        try {
            String line = reader.readLine();   // read ONE line at a time
            int lineNo = 0;
            while (line != null) {
                lineNo++;
                if (!line.trim().isEmpty()) {
                    User user = parseUserLine(line, lineNo);
                    financeSystem.addLoadedUser(user);
                }
                line = reader.readLine();
            }
        } finally {
            reader.close();
        }
    }

    // Turns one 6-part user line into a Student or Admin object.
    private User parseUserLine(String line, int lineNo) throws DataFormatException {
        String[] parts = line.split(",", -1);
        if (parts.length != 6) {
            throw new DataFormatException(
                    "users.txt line " + lineNo + ": expected 6 parts but found "
                    + parts.length + " -> " + line);
        }

        String role = parts[0].trim();
        String userId = parts[1].trim();
        String fullName = parts[2].trim();
        String username = parts[3].trim();
        String password = parts[4];
        String matricOrStaffId = parts[5].trim();

        // Polymorphism: Student and Admin are both Users.
        if (role.equals("STUDENT")) {
            return new Student(userId, fullName, username, password, matricOrStaffId);
        } else if (role.equals("ADMIN")) {
            return new Admin(userId, fullName, username, password, matricOrStaffId);
        }
        throw new DataFormatException(
                "users.txt line " + lineNo + ": unknown role '" + role + "'");
    }

    // ================================================================
    //  TRANSACTIONS
    // ================================================================

    public void saveTransactions(Transaction[] transactions, int count) throws IOException {
        File folder = new File(DATA_FOLDER);
        if (!folder.exists()) {
            folder.mkdirs();
        }

        BufferedWriter writer = new BufferedWriter(
                new FileWriter(new File(folder, "transactions.txt")));
        try {
            for (int i = 0; i < count; i++) {
                writer.write(transactions[i].toFileString());
                writer.newLine();
            }
        } finally {
            writer.close();
        }
    }

    // Loads transactions one line at a time into this FileManager's own
    // plain array. Uses Transaction.checkDate(...) and
    // Transaction.parseAmount(...) to validate each line, then instantiates
    // Income or Expense depending on the TYPE part.
    public void loadTransactions() throws IOException, DataFormatException {
        transactionCount = 0;  // start fresh on every load

        File file = new File(DATA_FOLDER, "transactions.txt");
        if (!file.exists()) {
            return;  // first run: no file yet
        }

        BufferedReader reader = new BufferedReader(new FileReader(file));
        try {
            String line = reader.readLine();   // read ONE line at a time
            int lineNo = 0;
            while (line != null) {
                lineNo++;
                if (!line.trim().isEmpty()) {
                    Transaction t = parseTransactionLine(line, lineNo);
                    addTransaction(t);
                }
                line = reader.readLine();
            }
        } finally {
            reader.close();
        }
    }

    // Turns one 7-part transaction line into an Income or Expense object.
    private Transaction parseTransactionLine(String line, int lineNo)
            throws DataFormatException {
        String[] parts = line.split(",", -1);
        if (parts.length != 7) {
            throw new DataFormatException(
                    "transactions.txt line " + lineNo + ": expected 7 parts but found "
                    + parts.length + " -> " + line);
        }

        String type = parts[0].trim();
        int id;
        double amount;
        String date;

        try {
            id = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            throw new DataFormatException(
                    "transactions.txt line " + lineNo + ": id is not a number -> " + line);
        }

        // validate the date and amount using the Transaction helpers
        try {
            date = Transaction.checkDate(parts[3]);
        } catch (InvalidDateException e) {
            throw new DataFormatException(
                    "transactions.txt line " + lineNo + ": " + e.getMessage());
        }
        try {
            amount = Transaction.parseAmount(parts[4]);
        } catch (InvalidAmountException e) {
            throw new DataFormatException(
                    "transactions.txt line " + lineNo + ": " + e.getMessage());
        }

        String username = parts[2].trim();
        String category = parts[5].trim();
        String note = parts[6].replace(";", ",");  // restore commas saved as ';'

        // Polymorphism: Income and Expense are both Transactions.
        try {
            if (type.equals("INCOME")) {
                return new Income(id, username, date, amount, category, note);
            } else if (type.equals("EXPENSE")) {
                return new Expense(id, username, date, amount, category, note);
            }
        } catch (InvalidAmountException e) {
            throw new DataFormatException(
                    "transactions.txt line " + lineNo + ": " + e.getMessage());
        }
        throw new DataFormatException(
                "transactions.txt line " + lineNo + ": unknown type '" + type + "'");
    }

    // plain-array add with counter (doubles the array when full)
    public void addTransaction(Transaction t) {
        if (transactionCount == transactions.length) {
            Transaction[] bigger = new Transaction[transactions.length * 2];
            for (int i = 0; i < transactionCount; i++) {
                bigger[i] = transactions[i];
            }
            transactions = bigger;
        }
        transactions[transactionCount] = t;
        transactionCount++;
    }

    // Adds one transaction to the in-memory array AND saves the whole file,
    // so panels can call this one method after creating an Income/Expense.
    public void addAndSaveTransaction(Transaction t) throws IOException {
        addTransaction(t);
        saveTransactions(transactions, transactionCount);
    }

    // Suggests the next free id: one more than the biggest id in the array.
    public int nextTransactionId() {
        int max = 0;
        for (int i = 0; i < transactionCount; i++) {
            if (transactions[i].getId() > max) {
                max = transactions[i].getId();
            }
        }
        return max + 1;
    }

    // ================================================================
    //  BUDGETS  (username,category,limit)
    // ================================================================

    public void saveBudgets(String[] usernames, String[] categories,
                            double[] limits, int count) throws IOException {
        File folder = new File(DATA_FOLDER);
        if (!folder.exists()) {
            folder.mkdirs();
        }

        BufferedWriter writer = new BufferedWriter(
                new FileWriter(new File(folder, "budgets.txt")));
        try {
            for (int i = 0; i < count; i++) {
                writer.write(usernames[i] + "," + categories[i] + "," + limits[i]);
                writer.newLine();
            }
        } finally {
            writer.close();
        }
    }

    public void loadBudgets() throws IOException, DataFormatException {
        budgetCount = 0;  // start fresh on every load

        File file = new File(DATA_FOLDER, "budgets.txt");
        if (!file.exists()) {
            return;
        }

        BufferedReader reader = new BufferedReader(new FileReader(file));
        try {
            String line = reader.readLine();   // read ONE line at a time
            int lineNo = 0;
            while (line != null) {
                lineNo++;
                if (!line.trim().isEmpty()) {
                    addBudget(parseBudgetLine(line, lineNo));
                }
                line = reader.readLine();
            }
        } finally {
            reader.close();
        }
    }

    private String[] parseBudgetLine(String line, int lineNo) throws DataFormatException {
        String[] parts = line.split(",", -1);
        if (parts.length != 3) {
            throw new DataFormatException(
                    "budgets.txt line " + lineNo + ": expected 3 parts but found "
                    + parts.length + " -> " + line);
        }
        try {
            double limit = Transaction.parseAmount(parts[2]);
            return new String[] { parts[0].trim(), parts[1].trim(), String.valueOf(limit) };
        } catch (InvalidAmountException e) {
            throw new DataFormatException(
                    "budgets.txt line " + lineNo + ": limit must be a number > 0 -> " + line);
        }
    }

    private void addBudget(String[] parsed) {
        if (budgetCount == budgetUsernames.length) {
            // grow all three parallel arrays together
            budgetUsernames = growString(budgetUsernames, budgetCount);
            budgetCategories = growString(budgetCategories, budgetCount);
            budgetLimits = growDouble(budgetLimits, budgetCount);
        }
        budgetUsernames[budgetCount] = parsed[0];
        budgetCategories[budgetCount] = parsed[1];
        budgetLimits[budgetCount] = parseQuietly(parsed[2]);
        budgetCount++;
    }

    // ================================================================
    //  GOALS  (username,target,month)
    // ================================================================

    public void saveGoals(String[] usernames, String[] targets,
                          String[] months, int count) throws IOException {
        File folder = new File(DATA_FOLDER);
        if (!folder.exists()) {
            folder.mkdirs();
        }

        BufferedWriter writer = new BufferedWriter(
                new FileWriter(new File(folder, "goals.txt")));
        try {
            for (int i = 0; i < count; i++) {
                writer.write(usernames[i] + "," + targets[i] + "," + months[i]);
                writer.newLine();
            }
        } finally {
            writer.close();
        }
    }

    public void loadGoals() throws IOException, DataFormatException {
        goalCount = 0;  // start fresh on every load

        File file = new File(DATA_FOLDER, "goals.txt");
        if (!file.exists()) {
            return;
        }

        BufferedReader reader = new BufferedReader(new FileReader(file));
        try {
            String line = reader.readLine();   // read ONE line at a time
            int lineNo = 0;
            while (line != null) {
                lineNo++;
                if (!line.trim().isEmpty()) {
                    addGoal(parseGoalLine(line, lineNo));
                }
                line = reader.readLine();
            }
        } finally {
            reader.close();
        }
    }

    private String[] parseGoalLine(String line, int lineNo) throws DataFormatException {
        String[] parts = line.split(",", -1);
        if (parts.length != 3) {
            throw new DataFormatException(
                    "goals.txt line " + lineNo + ": expected 3 parts but found "
                    + parts.length + " -> " + line);
        }
        return new String[] { parts[0].trim(), parts[1].trim(), parts[2].trim() };
    }

    private void addGoal(String[] parsed) {
        if (goalCount == goalUsernames.length) {
            goalUsernames = growString(goalUsernames, goalCount);
            goalTargets = growString(goalTargets, goalCount);
            goalMonths = growString(goalMonths, goalCount);
        }
        goalUsernames[goalCount] = parsed[0];
        goalTargets[goalCount] = parsed[1];
        goalMonths[goalCount] = parsed[2];
        goalCount++;
    }

    // ================================================================
    //  Small helpers shared by the methods above
    // ================================================================

    private String[] growString(String[] old, int count) {
        String[] bigger = new String[old.length * 2];
        for (int i = 0; i < count; i++) {
            bigger[i] = old[i];
        }
        return bigger;
    }

    private double[] growDouble(double[] old, int count) {
        double[] bigger = new double[old.length * 2];
        for (int i = 0; i < count; i++) {
            bigger[i] = old[i];
        }
        return bigger;
    }

    // parses a limit that was already validated once
    private double parseQuietly(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ================================================================
    //  Accessors so the panels (TransactionPanel, BudgetPanel, GoalPanel)
    //  can read what was loaded. Plain arrays + counters only.
    // ================================================================

    public Transaction[] getTransactions()   { return transactions; }
    public int getTransactionCount()         { return transactionCount; }

    public String[] getBudgetUsernames()     { return budgetUsernames; }
    public String[] getBudgetCategories()    { return budgetCategories; }
    public double[] getBudgetLimits()        { return budgetLimits; }
    public int getBudgetCount()              { return budgetCount; }

    public String[] getGoalUsernames()       { return goalUsernames; }
    public String[] getGoalTargets()         { return goalTargets; }
    public String[] getGoalMonths()          { return goalMonths; }
    public int getGoalCount()                { return goalCount; }
}
