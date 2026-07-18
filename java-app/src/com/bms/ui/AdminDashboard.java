package com.bms.ui;

import com.bms.dao.*;
import com.bms.db.DatabaseManager;
import com.bms.model.*;
import com.bms.service.TransactionService;
import com.bms.service.TransactionService.TransactionResult;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.Connection;
import java.util.List;

/**
 * AdminDashboard — Secure administrative panel for fraud audit and user management.
 * 
 * Features:
 *   - Quarantine Queue: Review and resolve flagged transfers
 *   - Audit Log Viewer: Browse all system events with severity filtering
 *   - User Management: View customers, freeze/unfreeze accounts
 */
public class AdminDashboard extends JFrame {

    // === Color Palette ===
    private static final Color BG_DARK = new Color(15, 23, 42);
    private static final Color BG_PANEL = new Color(30, 41, 59);
    private static final Color BG_INPUT = new Color(51, 65, 85);
    private static final Color ACCENT = new Color(59, 130, 246);
    private static final Color TEXT_PRIMARY = new Color(241, 245, 249);
    private static final Color TEXT_SECONDARY = new Color(148, 163, 184);
    private static final Color DANGER = new Color(239, 68, 68);
    private static final Color SUCCESS = new Color(34, 197, 94);
    private static final Color WARNING = new Color(234, 179, 8);
    private static final Color SURFACE_BORDER = new Color(51, 65, 85);
    private static final Color CRITICAL_BG = new Color(127, 29, 29);

    private final User adminUser;
    private final TransactionService transactionService = new TransactionService();
    private final QuarantineDAO quarantineDAO = new QuarantineDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();
    private final AccountDAO accountDAO = new AccountDAO();
    private final UserDAO userDAO = new UserDAO();

    // Table models
    private DefaultTableModel quarantineTableModel;
    private DefaultTableModel auditTableModel;
    private DefaultTableModel usersTableModel;

    public AdminDashboard(User admin) {
        this.adminUser = admin;

        setTitle("BMS — Admin Dashboard — " + admin.getFullName());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(1000, 700));

        setContentPane(createMainPanel());
        refreshAllData();
    }

    private JPanel createMainPanel() {
        JPanel main = new JPanel(new BorderLayout(0, 0));
        main.setBackground(BG_DARK);

        // Top bar
        main.add(createTopBar(), BorderLayout.NORTH);

        // Tabbed content
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabs.setBackground(BG_DARK);
        tabs.setForeground(TEXT_PRIMARY);
        tabs.setBorder(BorderFactory.createEmptyBorder(10, 15, 15, 15));

        tabs.addTab("🚨 Quarantine Queue", createQuarantinePanel());
        tabs.addTab("📋 Audit Log", createAuditLogPanel());
        tabs.addTab("👥 User Management", createUserManagementPanel());

        main.add(tabs, BorderLayout.CENTER);
        return main;
    }

    // =========================================================================
    // TOP BAR
    // =========================================================================

    private JPanel createTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(BG_PANEL);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, SURFACE_BORDER),
                BorderFactory.createEmptyBorder(12, 20, 12, 20)
        ));

        JLabel logo = new JLabel("🛡 BMS Admin Console");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        logo.setForeground(TEXT_PRIMARY);

        JPanel rightBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        rightBar.setBackground(BG_PANEL);

        JLabel userLabel = new JLabel("🔑 " + adminUser.getFullName() + " (ADMIN)");
        userLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        userLabel.setForeground(WARNING);

        JButton refreshBtn = createSmallButton("↻ Refresh All", ACCENT);
        refreshBtn.addActionListener(e -> refreshAllData());

        JButton logoutBtn = createSmallButton("Logout", DANGER);
        logoutBtn.addActionListener(e -> {
            dispose();
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        });

        rightBar.add(userLabel);
        rightBar.add(refreshBtn);
        rightBar.add(logoutBtn);

        bar.add(logo, BorderLayout.WEST);
        bar.add(rightBar, BorderLayout.EAST);
        return bar;
    }

    // =========================================================================
    // QUARANTINE QUEUE TAB
    // =========================================================================

    private JPanel createQuarantinePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(BG_DARK);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 5, 5, 5));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_DARK);

        JLabel title = new JLabel("Flagged Transfers Awaiting Review");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(TEXT_PRIMARY);
        header.add(title, BorderLayout.WEST);

        // Table
        String[] columns = {"ID", "Txn ID", "From Account", "To Account",
                            "Amount", "Anomaly Score", "Features", "Status", "Created"};
        quarantineTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable table = createStyledTable(quarantineTableModel);

        // Anomaly score color renderer
        table.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value,
                        isSelected, hasFocus, row, column);
                if (!isSelected) {
                    try {
                        double score = Double.parseDouble(value.toString());
                        if (score >= 0.9) {
                            c.setForeground(DANGER);
                            c.setBackground(CRITICAL_BG);
                        } else if (score >= 0.7) {
                            c.setForeground(WARNING);
                            c.setBackground(BG_PANEL);
                        } else {
                            c.setForeground(SUCCESS);
                            c.setBackground(BG_PANEL);
                        }
                    } catch (Exception e) {
                        c.setForeground(TEXT_PRIMARY);
                        c.setBackground(BG_PANEL);
                    }
                }
                return c;
            }
        });

        // Status column renderer
        table.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value,
                        isSelected, hasFocus, row, column);
                if (!isSelected) {
                    String status = value != null ? value.toString() : "";
                    switch (status) {
                        case "PENDING" -> c.setForeground(WARNING);
                        case "APPROVED" -> c.setForeground(SUCCESS);
                        case "REJECTED" -> c.setForeground(DANGER);
                        default -> c.setForeground(TEXT_PRIMARY);
                    }
                    c.setBackground(BG_PANEL);
                }
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBackground(BG_PANEL);
        scrollPane.getViewport().setBackground(BG_PANEL);
        scrollPane.setBorder(BorderFactory.createLineBorder(SURFACE_BORDER));

        // Action buttons
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        actionPanel.setBackground(BG_DARK);

        JButton approveBtn = createSmallButton("✓ Approve Selected", SUCCESS);
        approveBtn.addActionListener(e -> resolveSelected(table, "APPROVED"));

        JButton rejectBtn = createSmallButton("✗ Reject Selected", DANGER);
        rejectBtn.addActionListener(e -> resolveSelected(table, "REJECTED"));

        JButton refreshBtn = createSmallButton("↻ Refresh", BG_INPUT);
        refreshBtn.addActionListener(e -> refreshQuarantineData());

        actionPanel.add(approveBtn);
        actionPanel.add(rejectBtn);
        actionPanel.add(refreshBtn);

        panel.add(header, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(actionPanel, BorderLayout.SOUTH);

        return panel;
    }

    private void resolveSelected(JTable table, String resolution) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this,
                    "Please select a quarantine entry first.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int quarantineId = (int) quarantineTableModel.getValueAt(selectedRow, 0);
        String status = (String) quarantineTableModel.getValueAt(selectedRow, 7);

        if (!"PENDING".equals(status)) {
            JOptionPane.showMessageDialog(this,
                    "This entry has already been resolved.",
                    "Already Resolved", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String notes = JOptionPane.showInputDialog(this,
                "Enter notes for this " + resolution.toLowerCase() + ":",
                "Resolution Notes", JOptionPane.PLAIN_MESSAGE);

        if (notes == null) return; // User cancelled

        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        SwingWorker<TransactionResult, Void> worker = new SwingWorker<>() {
            @Override
            protected TransactionResult doInBackground() {
                if ("APPROVED".equals(resolution)) {
                    return transactionService.approveQuarantined(
                            quarantineId, adminUser.getUserId(), notes);
                } else {
                    return transactionService.rejectQuarantined(
                            quarantineId, adminUser.getUserId(), notes);
                }
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    TransactionResult result = get();
                    if (result.isSuccess()) {
                        JOptionPane.showMessageDialog(AdminDashboard.this,
                                result.getMessage(),
                                "Success", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(AdminDashboard.this,
                                result.getMessage(),
                                "Error", JOptionPane.ERROR_MESSAGE);
                    }
                    refreshAllData();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(AdminDashboard.this,
                            "Error: " + ex.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    // =========================================================================
    // AUDIT LOG TAB
    // =========================================================================

    private JPanel createAuditLogPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(BG_DARK);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 5, 5, 5));

        // Header with filter
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_DARK);

        JLabel title = new JLabel("System Audit Log");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(TEXT_PRIMARY);

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        filterPanel.setBackground(BG_DARK);

        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setForeground(TEXT_SECONDARY);
        filterLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        JComboBox<String> severityFilter = new JComboBox<>(
                new String[]{"ALL", "INFO", "WARNING", "CRITICAL"});
        severityFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        severityFilter.setBackground(BG_INPUT);
        severityFilter.setForeground(TEXT_PRIMARY);
        severityFilter.addActionListener(e -> refreshAuditData(
                (String) severityFilter.getSelectedItem()));

        filterPanel.add(filterLabel);
        filterPanel.add(severityFilter);

        header.add(title, BorderLayout.WEST);
        header.add(filterPanel, BorderLayout.EAST);

        // Table
        String[] columns = {"ID", "User", "Action", "Entity", "Entity ID",
                            "Details", "IP", "Severity", "Timestamp"};
        auditTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable table = createStyledTable(auditTableModel);

        // Severity color renderer
        table.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value,
                        isSelected, hasFocus, row, column);
                if (!isSelected) {
                    String severity = value != null ? value.toString() : "";
                    switch (severity) {
                        case "CRITICAL" -> {
                            c.setForeground(DANGER);
                            c.setBackground(CRITICAL_BG);
                        }
                        case "WARNING" -> {
                            c.setForeground(WARNING);
                            c.setBackground(BG_PANEL);
                        }
                        default -> {
                            c.setForeground(TEXT_SECONDARY);
                            c.setBackground(BG_PANEL);
                        }
                    }
                }
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBackground(BG_PANEL);
        scrollPane.getViewport().setBackground(BG_PANEL);
        scrollPane.setBorder(BorderFactory.createLineBorder(SURFACE_BORDER));

        panel.add(header, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // =========================================================================
    // USER MANAGEMENT TAB
    // =========================================================================

    private JPanel createUserManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(BG_DARK);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 5, 5, 5));

        JLabel title = new JLabel("Customer Accounts");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(TEXT_PRIMARY);

        // Table
        String[] columns = {"User ID", "Username", "Full Name", "Email",
                            "Status", "Account #", "Balance", "Account Status"};
        usersTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable table = createStyledTable(usersTableModel);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBackground(BG_PANEL);
        scrollPane.getViewport().setBackground(BG_PANEL);
        scrollPane.setBorder(BorderFactory.createLineBorder(SURFACE_BORDER));

        // Action buttons
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        actionPanel.setBackground(BG_DARK);

        JButton freezeBtn = createSmallButton("🔒 Freeze Account", WARNING);
        freezeBtn.addActionListener(e -> toggleAccountStatus(table, "FROZEN"));

        JButton unfreezeBtn = createSmallButton("🔓 Unfreeze Account", SUCCESS);
        unfreezeBtn.addActionListener(e -> toggleAccountStatus(table, "ACTIVE"));

        actionPanel.add(freezeBtn);
        actionPanel.add(unfreezeBtn);

        panel.add(title, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(actionPanel, BorderLayout.SOUTH);

        return panel;
    }

    private void toggleAccountStatus(JTable table, String newStatus) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a user first.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String accountNum = (String) usersTableModel.getValueAt(selectedRow, 5);
        if (accountNum == null || "—".equals(accountNum)) {
            JOptionPane.showMessageDialog(this, "User has no account.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        Connection conn = null;
        try {
            conn = DatabaseManager.getInstance().getConnection();
            Account account = accountDAO.findByAccountNumber(conn, accountNum);
            if (account != null) {
                accountDAO.updateStatus(conn, account.getAccountId(), newStatus);
                auditLogDAO.log(conn, adminUser.getUserId(),
                        "ACCOUNT_" + newStatus, "ACCOUNT", account.getAccountId(),
                        "{\"account_number\": \"" + accountNum + "\", \"new_status\": \"" +
                        newStatus + "\"}", "WARNING");
                conn.commit();
                JOptionPane.showMessageDialog(this,
                        "Account " + accountNum + " set to " + newStatus,
                        "Success", JOptionPane.INFORMATION_MESSAGE);
                refreshAllData();
            }
        } catch (Exception ex) {
            DatabaseManager.rollbackTransaction(conn);
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        } finally {
            DatabaseManager.closeConnection(conn);
        }
    }

    // =========================================================================
    // DATA REFRESH
    // =========================================================================

    private void refreshAllData() {
        refreshQuarantineData();
        refreshAuditData("ALL");
        refreshUserData();
    }

    private void refreshQuarantineData() {
        Connection conn = null;
        try {
            conn = DatabaseManager.getInstance().getConnection();
            List<QuarantineEntry> entries = quarantineDAO.getAllEntries(conn);
            conn.commit();

            quarantineTableModel.setRowCount(0);
            for (QuarantineEntry e : entries) {
                quarantineTableModel.addRow(new Object[]{
                        e.getQuarantineId(),
                        e.getTransactionId(),
                        e.getFromAccountNumber(),
                        e.getToAccountNumber(),
                        "$" + e.getAmount().toPlainString(),
                        String.format("%.4f", e.getAnomalyScore()),
                        e.getFeatureVector(),
                        e.getResolution(),
                        e.getCreatedAt() != null ? e.getCreatedAt().toString() : "—"
                });
            }
        } catch (Exception ex) {
            System.err.println("[ADMIN-UI] Failed to load quarantine data: " + ex.getMessage());
        } finally {
            DatabaseManager.closeConnection(conn);
        }
    }

    private void refreshAuditData(String severityFilter) {
        Connection conn = null;
        try {
            conn = DatabaseManager.getInstance().getConnection();
            List<AuditLog> logs;
            if ("ALL".equals(severityFilter)) {
                logs = auditLogDAO.getRecentLogs(conn, 200);
            } else {
                logs = auditLogDAO.getLogsBySeverity(conn, severityFilter, 200);
            }
            conn.commit();

            auditTableModel.setRowCount(0);
            for (AuditLog log : logs) {
                auditTableModel.addRow(new Object[]{
                        log.getLogId(),
                        log.getUsername() != null ? log.getUsername() : "SYSTEM",
                        log.getAction(),
                        log.getEntityType(),
                        log.getEntityId() != null ? log.getEntityId() : "—",
                        truncate(log.getDetails(), 80),
                        log.getIpAddress(),
                        log.getSeverity(),
                        log.getCreatedAt() != null ? log.getCreatedAt().toString() : "—"
                });
            }
        } catch (Exception ex) {
            System.err.println("[ADMIN-UI] Failed to load audit data: " + ex.getMessage());
        } finally {
            DatabaseManager.closeConnection(conn);
        }
    }

    private void refreshUserData() {
        Connection conn = null;
        try {
            conn = DatabaseManager.getInstance().getConnection();
            List<User> customers = userDAO.findAllCustomers(conn);
            conn.commit();

            usersTableModel.setRowCount(0);
            for (User user : customers) {
                // Get user's account
                Connection conn2 = null;
                String accNum = "—";
                String balance = "—";
                String accStatus = "—";
                try {
                    conn2 = DatabaseManager.getInstance().getConnection();
                    List<Account> accounts = accountDAO.findByUserId(conn2, user.getUserId());
                    conn2.commit();
                    if (!accounts.isEmpty()) {
                        Account acc = accounts.get(0);
                        accNum = acc.getAccountNumber();
                        balance = "$" + acc.getBalance().toPlainString();
                        accStatus = acc.getStatus();
                    }
                } finally {
                    DatabaseManager.closeConnection(conn2);
                }

                usersTableModel.addRow(new Object[]{
                        user.getUserId(),
                        user.getUsername(),
                        user.getFullName(),
                        user.getEmail(),
                        user.getStatus(),
                        accNum,
                        balance,
                        accStatus
                });
            }
        } catch (Exception ex) {
            System.err.println("[ADMIN-UI] Failed to load user data: " + ex.getMessage());
        } finally {
            DatabaseManager.closeConnection(conn);
        }
    }

    // =========================================================================
    // UI HELPERS
    // =========================================================================

    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setBackground(BG_PANEL);
        table.setForeground(TEXT_PRIMARY);
        table.setGridColor(SURFACE_BORDER);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setRowHeight(30);
        table.setSelectionBackground(ACCENT);
        table.setSelectionForeground(Color.WHITE);
        table.getTableHeader().setBackground(BG_INPUT);
        table.getTableHeader().setForeground(TEXT_PRIMARY);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        return table;
    }

    private JButton createSmallButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        Color hoverColor = color.brighter();
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { btn.setBackground(hoverColor); }
            @Override
            public void mouseExited(MouseEvent e) { btn.setBackground(color); }
        });

        return btn;
    }
    private String truncate(String text, int maxLen) {
        if (text == null) return "—";
        return text.length() > maxLen ? text.substring(0, maxLen) + "..." : text;
    }
}
