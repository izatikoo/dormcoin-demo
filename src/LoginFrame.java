// LoginFrame.java
// Simple placeholder login window. Opens first, and MainFrame.logout()
// returns here. The login/register logic is fully wired to FinanceSystem,
// so the member who owns this screen only needs to improve the design.

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.io.IOException;

public class LoginFrame extends JFrame {

    private FinanceSystem financeSystem;
    private FileManager fileManager;

    private JTextField usernameField = new JTextField(15);
    private JPasswordField passwordField = new JPasswordField(15);

    public LoginFrame(FinanceSystem financeSystem, FileManager fileManager) {
        this.financeSystem = financeSystem;
        this.fileManager = fileManager;

        setTitle("Personal Finance System - Login");
        setSize(360, 200);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));
        panel.setBorder(javax.swing.BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.add(new JLabel("Username:"));
        panel.add(usernameField);
        panel.add(new JLabel("Password:"));
        panel.add(passwordField);

        JButton loginBtn = new JButton("Login");
        JButton registerBtn = new JButton("Register (Student)");
        panel.add(loginBtn);
        panel.add(registerBtn);

        loginBtn.addActionListener(e -> doLogin());
        registerBtn.addActionListener(e -> doRegister());
        add(panel);
    }

    private void doLogin() {
        try {
            User user = financeSystem.login(
                    usernameField.getText(), new String(passwordField.getPassword()));
            this.dispose();  // close the login window
            MainFrame mainFrame = new MainFrame(financeSystem, fileManager);
            mainFrame.setVisible(true);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Login failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doRegister() {
        JTextField fullName = new JTextField();
        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();
        JTextField matricNo = new JTextField();
        Object[] fields = {
            "Full name:", fullName,
            "Username:", username,
            "Password:", password,
            "Matric number:", matricNo
        };
        int ok = JOptionPane.showConfirmDialog(this, fields,
                "Register as Student", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            financeSystem.register(fullName.getText().trim(), username.getText().trim(),
                    new String(password.getPassword()), matricNo.getText().trim());
            financeSystem.saveUsersQuietly();  // persist the new user right away
            JOptionPane.showMessageDialog(this, "Registered! You can now log in.");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Registration failed", JOptionPane.ERROR_MESSAGE);
        }
    }
}
