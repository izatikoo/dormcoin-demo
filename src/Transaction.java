import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public abstract class Transaction {
    public static final String[] CATEGORIES = {
        "Food", "Transport", "Rent", "Study", "Entertainment",
        "Shopping", "Allowance", "Salary", "Other"
    };

    protected int id;
    protected String username;
    protected String date;
    protected double amount;
    protected String category;
    protected String note;

    public Transaction(int id, String username, String date, double amount,
                       String category, String note) throws InvalidAmountException {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new InvalidAmountException("Amount must be a number more than 0.");
        }
        this.id = id;
        this.username = username;
        this.date = date;
        this.amount = amount;
        this.category = (category == null || category.trim().isEmpty()) ? "Other" : category;
        this.note = (note == null) ? "" : note.trim();
    }

    // Each subclass answers these in its own way (polymorphism)
    public abstract double getSignedAmount();
    public abstract String getType();

    // Helper: turns the text from the screen into a number
    public static double parseAmount(String text) throws InvalidAmountException {
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new InvalidAmountException("Amount must be a number, like 12.50.");
        }
    }

    // Helper: checks the date looks like 2026-12-04
    public static String checkDate(String text) throws InvalidDateException {
        try {
            return LocalDate.parse(text.trim()).toString();
        } catch (DateTimeParseException | NullPointerException e) {
            throw new InvalidDateException("Date must look like 2026-12-04.");
        }
    }

    public String toFileString() {
        // commas in the note would break the file line, so swap them
        return getType() + "," + id + "," + username + "," + date + ","
             + amount + "," + category + "," + note.replace(",", ";");
    }

    public String describe() {
        return date + " | " + getType() + " | " + category
             + " | RM " + String.format("%.2f", getSignedAmount()) + " | " + note;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getDate() { return date; }
    public double getAmount() { return amount; }
    public String getCategory() { return category; }
    public String getNote() { return note; }
}
