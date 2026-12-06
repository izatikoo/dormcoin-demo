public class Admin extends User {

    private String staffId;

    public Admin(String userId, String fullName, String username,
                 String password, String staffId) {
        super(userId, fullName, username, password);
        this.staffId = staffId;
    }

    public String getStaffId() { return staffId; }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    @Override
    public String getWelcomeMessage() {
        return "Admin panel - welcome, " + getFullName() + ".";
    }

    @Override
    public boolean canManageUsers() {
        return true;
    }

    @Override
    public String toFileLine() {
        // ADMIN,userId,fullName,username,password,staffId
        return "ADMIN," + getUserId() + "," + getFullName() + ","
                + getUsername() + "," + getPassword() + "," + staffId;
    }
}
