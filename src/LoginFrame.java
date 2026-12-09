// LoginFrame.java
// Simple placeholder login window. Opens first, and MainFrame.logout()
// returns here. The login/register logic is fully wired to FinanceSystem,
// so the member who owns this screen only needs to improve the design.
//
// Styled with the MindMarket design system (see Theme.java / STYLE_GUIDE.md):
// cream canvas, white card surface, sandstone inputs, pill buttons with
// chromatic action dots.

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class LoginFrame extends JFrame {

    private FinanceSystem financeSystem;
    private FileManager fileManager;

    private JTextField usernameField = new JTextField(15);
    private JPasswordField passwordField = new JPasswordField(15);

    public LoginFrame(FinanceSystem financeSystem, FileManager fileManager) {
        this.financeSystem = financeSystem;
        this.fileManager = fileManager;

        Theme.init();

        setTitle("Personal Finance System - Login");
        setSize(900, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);  // window centered on screen

        // cream canvas is the page background
        JPanel canvas = new JPanel(new GridBagLayout());
        canvas.setBackground(Theme.CREAM);
        canvas.setBorder(javax.swing.BorderFactory.createEmptyBorder(30, 30, 30, 30));

        // white rounded card floats on the cream canvas (no shadow)
        JPanel card = Theme.card();
        card.setLayout(new GridBagLayout());
        card.setBorder(javax.swing.BorderFactory.createEmptyBorder(30, 30, 30, 30));
        card.setPreferredSize(new java.awt.Dimension(520, 380));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 20, 0);
        gbc.anchor = GridBagConstraints.WEST;

        // oversized display-style heading, tight tracking
        JLabel title = new JLabel("Welcome back");
        title.setFont(Theme.fontMedium(30));
        title.setForeground(Theme.INK);
        card.add(title, gbc);

        gbc.gridy++;
        JLabel subtitle = Theme.mutedLabel("Log in to your finance dashboard", 15);
        gbc.insets = new Insets(0, 0, 24, 0);
        card.add(subtitle, gbc);

        gbc.gridwidth = 1;
        gbc.insets = new Insets(0, 0, 8, 8);
        gbc.gridy++;
        JLabel userLabel = Theme.mutedLabel("Username", 15);
        card.add(userLabel, gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(0, 0, 8, 0);
        Theme.styleInput(usernameField);
        card.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.insets = new Insets(8, 0, 8, 8);
        JLabel passLabel = Theme.mutedLabel("Password", 15);
        card.add(passLabel, gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(8, 0, 8, 0);
        Theme.styleInput(passwordField);
        card.add(passwordField, gbc);

        // actions: coral pill is the main action, ghost pill is secondary
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 0, 8, 0);
        JPanel buttonRow = new JPanel(new GridBagLayout());
        buttonRow.setOpaque(false);
        JButton loginBtn = Theme.actionPill("Login");
        JButton registerBtn = Theme.ghostPill("Register (Student)", Theme.GREEN);
        GridBagConstraints btnGbc = new GridBagConstraints();
        btnGbc.gridx = 0;
        btnGbc.weightx = 1;
        btnGbc.fill = GridBagConstraints.HORIZONTAL;
        buttonRow.add(loginBtn, btnGbc);
        btnGbc.gridx = 1;
        btnGbc.insets = new Insets(0, 8, 0, 0);
        buttonRow.add(registerBtn, btnGbc);
        card.add(buttonRow, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(16, 0, 0, 0);
        card.add(Theme.mutedLabel("Personal Finance System", 13), gbc);

        // GridBagLayout centers the card horizontally AND vertically
        GridBagConstraints canvasGbc = new GridBagConstraints();
        canvasGbc.anchor = GridBagConstraints.CENTER;
        canvasGbc.fill = GridBagConstraints.NONE;
        canvas.add(card, canvasGbc);
        add(canvas, BorderLayout.CENTER);

        loginBtn.addActionListener(e -> doLogin());
        registerBtn.addActionListener(e -> doRegister());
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
        Theme.styleInput(fullName);
        Theme.styleInput(username);
        Theme.styleInput(password);
        Theme.styleInput(matricNo);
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
