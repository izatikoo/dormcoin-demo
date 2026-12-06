// Income.java
public class Income extends Transaction {
    public Income(int id, String username, String date, double amount,
                  String category, String note) throws InvalidAmountException {
        super(id, username, date, amount, category, note);
    }
    @Override public double getSignedAmount() { return amount; }
    @Override public String getType() { return "INCOME"; }
}
