// DataFormatException.java
// Thrown by FileManager when a line inside a data file (users.txt,
// transactions.txt, budgets.txt, goals.txt) is broken or malformed,
// e.g. the wrong number of comma-separated parts or a bad number/date.

public class DataFormatException extends Exception {

    public DataFormatException(String message) {
        super(message);
    }
}
