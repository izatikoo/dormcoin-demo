public class TransactionTest {
    public static void main(String[] args) {
        Transaction[] list = new Transaction[10];
        int count = 0;
        try {
            list[count++] = new Income(1, "testuser", "2026-12-01", 500, "Allowance", "Monthly");
            list[count++] = new Expense(2, "testuser", "2026-12-02", 12.5, "Food", "Lunch, nasi lemak");
            double balance = 0;
            for (int i = 0; i < count; i++) {
                System.out.println(list[i].describe());
                System.out.println(list[i].toFileString());
                balance += list[i].getSignedAmount();
            }
            System.out.println("Balance: " + balance);

            new Expense(3, "testuser", "2026-12-03", -5, "Food", "Bad");   // should fail
        } catch (InvalidAmountException e) {
            System.out.println("Caught: " + e.getMessage());
        }
        try {
            Transaction.parseAmount("abc");                                // should fail
        } catch (InvalidAmountException e) {
            System.out.println("Caught: " + e.getMessage());
        }
        try {
            Transaction.checkDate("04/12/2026");                           // should fail
        } catch (InvalidDateException e) {
            System.out.println("Caught: " + e.getMessage());
        }
    }
}
