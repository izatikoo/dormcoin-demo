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
}
