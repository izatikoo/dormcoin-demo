public abstract class User {

    private String userId;     // e.g. S001 / A001
    private String fullName;
    private String username;
    private String password;

    public User(String userId, String fullName, String username, String password) {
        this.userId = userId;
        this.fullName = fullName;
        this.username = username;
        this.password = password;
    }

    // ---------- Abstract methods (overridden by subclasses) ----------

    public abstract String getRole(); //student or admin
  
    public abstract String getWelcomeMessage();

    public abstract boolean canManageUsers();

  
    public abstract String toFileLine();

    public boolean checkPassword(String attempt) {
        return password.equals(attempt);
    }

  
    public String getUserId()   { return userId; }
    public String getFullName() { return fullName; }
    public String getUsername() { return username; }
    protected String getPassword() { return password; } // used by toFileLine() in subclasses

    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setPassword(String password) { this.password = password; }

    @Override
    public String toString() {
        return getRole() + " " + userId + " - " + fullName + " (" + username + ")";
    }
}
