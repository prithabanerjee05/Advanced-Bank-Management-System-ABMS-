package com.bms.ui;

import com.bms.model.User;
import com.bms.service.AuthService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * LoginFrame — Entry point UI for the Bank Management System.
 * 
 * Provides:
 *   - Username/password login with SHA-256 verification
 *   - Role-based routing (Customer → CustomerDashboard, Admin → AdminDashboard)
 *   - Registration form for new customer onboarding with KYC fields
 */
public class LoginFrame extends JFrame {

    // === Color Palette ===
    private static final Color BG_DARK = new Color(15, 23, 42);
    private static final Color BG_PANEL = new Color(30, 41, 59);
    private static final Color BG_INPUT = new Color(51, 65, 85);
    private static final Color ACCENT = new Color(59, 130, 246);
    private static final Color ACCENT_HOVER = new Color(96, 165, 250);
    private static final Color TEXT_PRIMARY = new Color(241, 245, 249);
    private static final Color TEXT_SECONDARY = new Color(148, 163, 184);
    private static final Color DANGER = new Color(239, 68, 68);
    private static final Color SUCCESS = new Color(34, 197, 94);

    private final AuthService authService = new AuthService();

    // Login components
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JLabel statusLabel;

    public LoginFrame() {
        setTitle("BMS — Bank Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 600);
        setLocationRelativeTo(null);
        setResizable(false);

        // Main container with dark background
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(BG_DARK);

        // Center panel with login form
        JPanel centerPanel = createLoginPanel();
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        setContentPane(mainPanel);
    }

    private JPanel createLoginPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(BG_DARK);
        panel.setBorder(BorderFactory.createEmptyBorder(40, 60, 40, 60));

        // === Logo / Title ===
        JLabel titleIcon = new JLabel("🏦", SwingConstants.CENTER);
        titleIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
        titleIcon.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(titleIcon);
        panel.add(Box.createVerticalStrut(10));

        JLabel titleLabel = new JLabel("Bank Management System");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(titleLabel);

        JLabel subtitleLabel = new JLabel("ML-Powered Fraud Detection");
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitleLabel.setForeground(TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(subtitleLabel);
        panel.add(Box.createVerticalStrut(35));

        // === Login Card ===
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(BG_PANEL);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(51, 65, 85), 1, true),
                BorderFactory.createEmptyBorder(30, 30, 30, 30)
        ));
        card.setMaximumSize(new Dimension(380, 350));

        // Login title
        JLabel loginTitle = new JLabel("Sign In");
        loginTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        loginTitle.setForeground(TEXT_PRIMARY);
        loginTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(loginTitle);
        card.add(Box.createVerticalStrut(20));

        // Username
        JLabel userLabel = createFieldLabel("Username");
        card.add(userLabel);
        card.add(Box.createVerticalStrut(6));

        usernameField = createTextField("Enter your username");
        card.add(usernameField);
        card.add(Box.createVerticalStrut(15));

        // Password
        JLabel passLabel = createFieldLabel("Password");
        card.add(passLabel);
        card.add(Box.createVerticalStrut(6));

        passwordField = createPasswordField("Enter your password");
        card.add(passwordField);
        card.add(Box.createVerticalStrut(25));

        // Login button
        JButton loginBtn = createPrimaryButton("Sign In");
        loginBtn.addActionListener(e -> handleLogin());
        card.add(loginBtn);
        card.add(Box.createVerticalStrut(12));

        // Status label
        statusLabel = new JLabel(" ");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(DANGER);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(statusLabel);

        panel.add(card);
        panel.add(Box.createVerticalStrut(20));

        // === Register link ===
        JPanel registerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        registerPanel.setBackground(BG_DARK);

        JLabel registerText = new JLabel("Don't have an account?");
        registerText.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        registerText.setForeground(TEXT_SECONDARY);

        JLabel registerLink = new JLabel(" Register here");
        registerLink.setFont(new Font("Segoe UI", Font.BOLD, 13));
        registerLink.setForeground(ACCENT);
        registerLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        registerLink.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showRegistrationDialog();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                registerLink.setForeground(ACCENT_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                registerLink.setForeground(ACCENT);
            }
        });

        registerPanel.add(registerText);
        registerPanel.add(registerLink);
        panel.add(registerPanel);

        // Enter key triggers login
        passwordField.addActionListener(e -> handleLogin());

        return panel;
    }

    /**
     * Handle login button click.
     */
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            showStatus("Please enter both username and password.", DANGER);
            return;
        }

        showStatus("Authenticating...", TEXT_SECONDARY);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        // Run authentication in background thread
        SwingWorker<User, Void> worker = new SwingWorker<>() {
            @Override
            protected User doInBackground() {
                return authService.login(username, password);
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    User user = get();
                    if (user != null) {
                        showStatus("Login successful!", SUCCESS);
                        // Route based on role
                        dispose();
                        if ("ADMIN".equals(user.getRole())) {
                            SwingUtilities.invokeLater(() ->
                                    new AdminDashboard(user).setVisible(true));
                        } else {
                            SwingUtilities.invokeLater(() ->
                                    new CustomerDashboard(user).setVisible(true));
                        }
                    } else {
                        showStatus("Invalid credentials or account suspended.", DANGER);
                        passwordField.setText("");
                    }
                } catch (Exception ex) {
                    showStatus("Login error: " + ex.getMessage(), DANGER);
                }
            }
        };
        worker.execute();
    }

    /**
     * Show the registration dialog for new customer onboarding.
     */
    private void showRegistrationDialog() {
        JDialog dialog = new JDialog(this, "Customer Registration", true);
        dialog.setSize(450, 580);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(BG_PANEL);
        panel.setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));

        JLabel title = new JLabel("New Customer Registration");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(title);
        panel.add(Box.createVerticalStrut(20));

        // Form fields
        JTextField regUsername = addFormField(panel, "Username");
        JPasswordField regPassword = addPasswordFormField(panel, "Password");
        JTextField regFullName = addFormField(panel, "Full Name");
        JTextField regEmail = addFormField(panel, "Email");
        JTextField regPhone = addFormField(panel, "Phone Number");
        JTextField regGovId = addFormField(panel, "Government ID");
        JTextField regAddress = addFormField(panel, "Address");

        panel.add(Box.createVerticalStrut(20));

        JLabel regStatus = new JLabel(" ");
        regStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        regStatus.setForeground(DANGER);
        regStatus.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton registerBtn = createPrimaryButton("Create Account");
        registerBtn.addActionListener(e -> {
            String uname = regUsername.getText().trim();
            String pass = new String(regPassword.getPassword());
            String name = regFullName.getText().trim();
            String email = regEmail.getText().trim();

            if (uname.isEmpty() || pass.isEmpty() || name.isEmpty() || email.isEmpty()) {
                regStatus.setForeground(DANGER);
                regStatus.setText("Please fill in all required fields.");
                return;
            }

            User newUser = authService.register(uname, pass, name, email,
                    regPhone.getText().trim(), regGovId.getText().trim(),
                    regAddress.getText().trim());

            if (newUser != null) {
                regStatus.setForeground(SUCCESS);
                regStatus.setText("Registration successful! You can now log in.");
                Timer timer = new Timer(1500, evt -> dialog.dispose());
                timer.setRepeats(false);
                timer.start();
            } else {
                regStatus.setForeground(DANGER);
                regStatus.setText("Registration failed. Username may already exist.");
            }
        });
        panel.add(registerBtn);
        panel.add(Box.createVerticalStrut(8));
        panel.add(regStatus);

        JScrollPane scrollPane = new JScrollPane(panel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        dialog.setContentPane(scrollPane);
        dialog.setVisible(true);
    }

    // =========================================================================
    // UI Helper Methods
    // =========================================================================

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        label.setForeground(TEXT_SECONDARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JTextField createTextField(String placeholder) {
        JTextField field = new JTextField(20);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBackground(BG_INPUT);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(TEXT_PRIMARY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(71, 85, 105), 1, true),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        return field;
    }

    private JPasswordField createPasswordField(String placeholder) {
        JPasswordField field = new JPasswordField(20);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBackground(BG_INPUT);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(TEXT_PRIMARY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(71, 85, 105), 1, true),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        return field;
    }

    private JButton createPrimaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBackground(ACCENT);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { btn.setBackground(ACCENT_HOVER); }
            @Override
            public void mouseExited(MouseEvent e) { btn.setBackground(ACCENT); }
        });

        return btn;
    }

    private JTextField addFormField(JPanel panel, String label) {
        panel.add(createFieldLabel(label));
        panel.add(Box.createVerticalStrut(4));
        JTextField field = createTextField("");
        panel.add(field);
        panel.add(Box.createVerticalStrut(10));
        return field;
    }

    private JPasswordField addPasswordFormField(JPanel panel, String label) {
        panel.add(createFieldLabel(label));
        panel.add(Box.createVerticalStrut(4));
        JPasswordField field = createPasswordField("");
        panel.add(field);
        panel.add(Box.createVerticalStrut(10));
        return field;
    }

    private void showStatus(String message, Color color) {
        statusLabel.setText(message);
        statusLabel.setForeground(color);
    }
}
