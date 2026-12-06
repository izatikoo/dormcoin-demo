public class Student extends User {

    private String matricNo;

    public Student(String userId, String fullName, String username,
                   String password, String matricNo) {
        super(userId, fullName, username, password);
        this.matricNo = matricNo;
    }

    public String getMatricNo() { return matricNo; }

    @Override
    public String getRole() {
        return "STUDENT";
    }

    @Override
    public String getWelcomeMessage() {
        return "Welcome, " + getFullName() + "! Let's track your money today.";
    }

    @Override
    public boolean canManageUsers() {
        return false;
    }

    @Override
    public String toFileLine() {
        // STUDENT,userId,fullName,username,password,matricNo
        return "STUDENT," + getUserId() + "," + getFullName() + ","
                + getUsername() + "," + getPassword() + "," + matricNo;
    }
}
