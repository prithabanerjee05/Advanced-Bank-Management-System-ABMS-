package com.bms.ui;

import com.bms.dao.AccountDAO;
import com.bms.db.DatabaseManager;
import com.bms.model.Account;
import com.bms.model.Transaction;
import com.bms.model.User;
import com.bms.service.TransactionService;
import com.bms.service.TransactionService.TransactionResult;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

/**
 * CustomerDashboard — Main screen for authenticated customers.
 * 
 * Features:
 *   - Account overview (balance, account number, status)
 *   - Transaction operations: Deposit, Withdraw, Transfer
 *   - Transaction history table
 *   - Real-time feedback on fraud interception
 */
public class CustomerDashboard extends JFrame {

    // === Color Palette ===
    private static final Color BG_DARK = new Color(15, 23, 42);
    private static final Color BG_PANEL = new Color(30, 41, 59);
    private static final Color BG_INPUT = new Color(51, 65, 85);
    private static final Color BG_CARD = new Color(30, 41, 59);
    private static final Color ACCENT = new Color(59, 130, 246);
    private static final Color ACCENT_HOVER = new Color(96, 165, 250);
    private static final Color TEXT_PRIMARY = new Color(241, 245, 249);
    private static final Color TEXT_SECONDARY = new Color(148, 163, 184);
    private static final Color DANGER = new Color(239, 68, 68);
    private static final Color SUCCESS = new Color(34, 197, 94);
    private static final Color WARNING = new Color(234, 179, 8);
    private static final Color SURFACE_BORDER = new Color(51, 65, 85);

    private final User currentUser;
    private Account currentAccount;
    private final TransactionService transactionService = new TransactionService();
    private final AccountDAO accountDAO = new AccountDAO();

    // UI Components
    private JLabel balanceLabel;
    private JLabel accountNumLabel;
    private JLabel statusLabel;
    private DefaultTableModel historyTableModel;
    private JLabel feedbackLabel;

    public CustomerDashboard(User user) {
        this.currentUser = user;
        loadAccount();

        setTitle("BMS — Customer Dashboard — " + user.getFullName());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(900, 600));

        setContentPane(createMainPanel());
        refreshData();
    }

    private void loadAccount() {
        Connection conn = null;
        try {
            conn = DatabaseManager.getInstance().getConnection();
            List<Account> accounts = accountDAO.findByUserId(conn, currentUser.getUserId());
            conn.commit();
            if (!accounts.isEmpty()) {
                currentAccount = accounts.get(0); // Use first account
            }
        } catch (Exception e) {
            System.err.println("[UI] Failed to load account: " + e.getMessage());
        } finally {
            DatabaseManager.closeConnection(conn);
        }
    }

    private JPanel createMainPanel() {
        JPanel main = new JPanel(new BorderLayout(0, 0));
        main.setBackground(BG_DARK);

        // Top bar
        main.add(createTopBar(), BorderLayout.NORTH);

        // Content area
        JPanel content = new JPanel(new BorderLayout(15, 15));
        content.setBackground(BG_DARK);
        content.setBorder(BorderFactory.createEmptyBorder(15, 20, 20, 20));

        // Left side: Account card + Transaction panel
        JPanel leftPanel = new JPanel();
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
        leftPanel.setBackground(BG_DARK);
        leftPanel.setPreferredSize(new Dimension(350, 0));

        leftPanel.add(createAccountCard());
        leftPanel.add(Box.createVerticalStrut(15));
        leftPanel.add(createTransactionPanel());

        content.add(leftPanel, BorderLayout.WEST);

        // Right side: Transaction history
        content.add(createHistoryPanel(), BorderLayout.CENTER);

        main.add(content, BorderLayout.CENTER);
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

        JLabel logo = new JLabel("🏦 BMS Dashboard");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        logo.setForeground(TEXT_PRIMARY);

        JPanel rightBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        rightBar.setBackground(BG_PANEL);

        JLabel userLabel = new JLabel("👤 " + currentUser.getFullName());
        userLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        userLabel.setForeground(TEXT_SECONDARY);

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        logoutBtn.setBackground(DANGER);
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorderPainted(false);
        logoutBtn.setOpaque(true);
        logoutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoutBtn.addActionListener(e -> {
            dispose();
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        });

        rightBar.add(userLabel);
        rightBar.add(logoutBtn);

        bar.add(logo, BorderLayout.WEST);
        bar.add(rightBar, BorderLayout.EAST);
        return bar;
    }

    // =========================================================================
    // ACCOUNT CARD
    // =========================================================================

    private JPanel createAccountCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SURFACE_BORDER, 1, true),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));

        JLabel title = new JLabel("Account Overview");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(TEXT_SECONDARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        balanceLabel = new JLabel("$0.00");
        balanceLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        balanceLabel.setForeground(SUCCESS);
        balanceLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        accountNumLabel = new JLabel("Account: ---");
        accountNumLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        accountNumLabel.setForeground(TEXT_SECONDARY);
        accountNumLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        statusLabel = new JLabel("Status: ---");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        statusLabel.setForeground(TEXT_SECONDARY);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(title);
        card.add(Box.createVerticalStrut(10));
        card.add(balanceLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(accountNumLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(statusLabel);

        return card;
    }

    // =========================================================================
    // TRANSACTION PANEL
    // =========================================================================

    private JPanel createTransactionPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(BG_CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SURFACE_BORDER, 1, true),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));

        JLabel title = new JLabel("Transactions");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(TEXT_SECONDARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(title);
        panel.add(Box.createVerticalStrut(15));

        // Tabbed operations
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabs.setBackground(BG_PANEL);
        tabs.setForeground(TEXT_PRIMARY);

        tabs.addTab("Deposit", createDepositTab());
        tabs.addTab("Withdraw", createWithdrawTab());
        tabs.addTab("Transfer", createTransferTab());

        tabs.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(tabs);

        panel.add(Box.createVerticalStrut(10));

        // Feedback label
        feedbackLabel = new JLabel(" ");
        feedbackLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        feedbackLabel.setForeground(TEXT_SECONDARY);
        feedbackLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(feedbackLabel);

        return panel;
    }

    private JPanel createDepositTab() {
        JPanel tab = new JPanel();
        tab.setLayout(new BoxLayout(tab, BoxLayout.Y_AXIS));
        tab.setBackground(BG_PANEL);
        tab.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel amountLabel = createLabel("Amount ($)");
        JTextField amountField = createInput();

        JButton depositBtn = createActionButton("Deposit Funds", SUCCESS);
        depositBtn.addActionListener(e -> {
            executeTransaction("DEPOSIT", amountField, null);
        });

        tab.add(amountLabel);
        tab.add(Box.createVerticalStrut(5));
        tab.add(amountField);
        tab.add(Box.createVerticalStrut(15));
        tab.add(depositBtn);

        return tab;
    }

    private JPanel createWithdrawTab() {
        JPanel tab = new JPanel();
        tab.setLayout(new BoxLayout(tab, BoxLayout.Y_AXIS));
        tab.setBackground(BG_PANEL);
        tab.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel amountLabel = createLabel("Amount ($)");
        JTextField amountField = createInput();

        JButton withdrawBtn = createActionButton("Withdraw Funds", WARNING);
        withdrawBtn.addActionListener(e -> {
            executeTransaction("WITHDRAWAL", amountField, null);
        });

        tab.add(amountLabel);
        tab.add(Box.createVerticalStrut(5));
        tab.add(amountField);
        tab.add(Box.createVerticalStrut(15));
        tab.add(withdrawBtn);

        return tab;
    }

    private JPanel createTransferTab() {
        JPanel tab = new JPanel();
        tab.setLayout(new BoxLayout(tab, BoxLayout.Y_AXIS));
        tab.setBackground(BG_PANEL);
        tab.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel targetLabel = createLabel("To Account Number");
        JTextField targetField = createInput();

        JLabel amountLabel = createLabel("Amount ($)");
        JTextField amountField = createInput();

        JButton transferBtn = createActionButton("Transfer", ACCENT);
        transferBtn.addActionListener(e -> {
            executeTransaction("TRANSFER", amountField, targetField);
        });

        tab.add(targetLabel);
        tab.add(Box.createVerticalStrut(5));
        tab.add(targetField);
        tab.add(Box.createVerticalStrut(12));
        tab.add(amountLabel);
        tab.add(Box.createVerticalStrut(5));
        tab.add(amountField);
        tab.add(Box.createVerticalStrut(15));
        tab.add(transferBtn);

        return tab;
    }

    // =========================================================================
    // TRANSACTION HISTORY
    // =========================================================================

    private JPanel createHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SURFACE_BORDER, 1, true),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(BG_CARD);

        JLabel title = new JLabel("Transaction History");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(TEXT_SECONDARY);

        JButton refreshBtn = new JButton("↻ Refresh");
        refreshBtn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        refreshBtn.setBackground(BG_INPUT);
        refreshBtn.setForeground(TEXT_PRIMARY);
        refreshBtn.setFocusPainted(false);
        refreshBtn.setBorderPainted(false);
        refreshBtn.setOpaque(true);
        refreshBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        refreshBtn.addActionListener(e -> refreshData());

        headerPanel.add(title, BorderLayout.WEST);
        headerPanel.add(refreshBtn, BorderLayout.EAST);

        // Table
        String[] columns = {"ID", "Type", "Amount", "From", "To", "Status", "Score", "Date"};
        historyTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable table = new JTable(historyTableModel);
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

        // Custom renderer for status column
        table.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value,
                        isSelected, hasFocus, row, column);
                if (!isSelected) {
                    String status = value != null ? value.toString() : "";
                    switch (status) {
                        case "SUCCESS" -> c.setForeground(SUCCESS);
                        case "QUARANTINED" -> c.setForeground(WARNING);
                        case "FAILED" -> c.setForeground(DANGER);
                        default -> c.setForeground(TEXT_PRIMARY);
                    }
                    c.setBackground(BG_PANEL);
                }
                return c;
            }
        });

        // Set column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(70);
        table.getColumnModel().getColumn(2).setPreferredWidth(80);
        table.getColumnModel().getColumn(3).setPreferredWidth(90);
        table.getColumnModel().getColumn(4).setPreferredWidth(90);
        table.getColumnModel().getColumn(5).setPreferredWidth(90);
        table.getColumnModel().getColumn(6).setPreferredWidth(50);
        table.getColumnModel().getColumn(7).setPreferredWidth(130);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBackground(BG_PANEL);
        scrollPane.getViewport().setBackground(BG_PANEL);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(Box.createVerticalStrut(10), BorderLayout.CENTER);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // =========================================================================
    // TRANSACTION EXECUTION
    // =========================================================================

    private void executeTransaction(String type, JTextField amountField,
                                     JTextField targetField) {
        if (currentAccount == null) {
            showFeedback("No account found.", DANGER);
            return;
        }

        String amountStr = amountField.getText().trim();
        if (amountStr.isEmpty()) {
            showFeedback("Please enter an amount.", DANGER);
            return;
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountStr);
        } catch (NumberFormatException ex) {
            showFeedback("Invalid amount format.", DANGER);
            return;
        }

        showFeedback("Processing...", TEXT_SECONDARY);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        SwingWorker<TransactionResult, Void> worker = new SwingWorker<>() {
            @Override
            protected TransactionResult doInBackground() throws Exception {
                switch (type) {
                    case "DEPOSIT":
                        return transactionService.deposit(currentAccount.getAccountId(),
                                amount, currentUser.getUserId());
                    case "WITHDRAWAL":
                        return transactionService.withdraw(currentAccount.getAccountId(),
                                amount, currentUser.getUserId());
                    case "TRANSFER":
                        if (targetField == null || targetField.getText().trim().isEmpty()) {
                            return new TransactionResult(false,
                                    "Please enter a target account number.", null);
                        }
                        // Resolve target account
                        Connection conn = null;
                        try {
                            conn = DatabaseManager.getInstance().getConnection();
                            Account target = accountDAO.findByAccountNumber(conn,
                                    targetField.getText().trim());
                            conn.commit();
                            if (target == null) {
                                return new TransactionResult(false,
                                        "Target account not found.", null);
                            }
                            return transactionService.transfer(
                                    currentAccount.getAccountId(),
                                    target.getAccountId(),
                                    amount, currentUser.getUserId());
                        } finally {
                            DatabaseManager.closeConnection(conn);
                        }
                    default:
                        return new TransactionResult(false, "Unknown operation.", null);
                }
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    TransactionResult result = get();
                    if (result.isSuccess()) {
                        showFeedback(result.getMessage(), SUCCESS);
                        amountField.setText("");
                        if (targetField != null) targetField.setText("");
                    } else if (result.isQuarantined()) {
                        showFeedback(result.getMessage(), WARNING);
                        // Show quarantine dialog
                        JOptionPane.showMessageDialog(CustomerDashboard.this,
                                "⚠ Your transfer has been flagged for review.\n\n" +
                                "Anomaly Score: " + String.format("%.4f", result.getAnomalyScore()) +
                                "\n\nAn administrator will review this transaction.\n" +
                                "No funds have been deducted from your account.",
                                "Transaction Under Review",
                                JOptionPane.WARNING_MESSAGE);
                    } else {
                        showFeedback(result.getMessage(), DANGER);
                    }
                    refreshData();
                } catch (Exception ex) {
                    showFeedback("Error: " + ex.getMessage(), DANGER);
                }
            }
        };
        worker.execute();
    }

    // =========================================================================
    // DATA REFRESH
    // =========================================================================

    private void refreshData() {
        // Reload account balance
        loadAccount();
        if (currentAccount != null) {
            balanceLabel.setText("$" + currentAccount.getBalance().toPlainString());
            accountNumLabel.setText("Account: " + currentAccount.getAccountNumber());
            statusLabel.setText("Status: " + currentAccount.getStatus() +
                    "  |  Currency: " + currentAccount.getCurrency());
        }

        // Reload transaction history
        if (currentAccount != null) {
            List<Transaction> history = transactionService.getTransactionHistory(
                    currentAccount.getAccountId(), 50);

            historyTableModel.setRowCount(0);
            for (Transaction txn : history) {
                historyTableModel.addRow(new Object[]{
                        txn.getTransactionId(),
                        txn.getType(),
                        "$" + txn.getAmount().toPlainString(),
                        txn.getFromAccountNumber() != null ? txn.getFromAccountNumber() : "—",
                        txn.getToAccountNumber() != null ? txn.getToAccountNumber() : "—",
                        txn.getStatus(),
                        txn.getAnomalyScore() != null ?
                                String.format("%.3f", txn.getAnomalyScore()) : "—",
                        txn.getCreatedAt() != null ? txn.getCreatedAt().toString() : "—"
                });
            }
        }
    }

    // =========================================================================
    // UI HELPERS
    // =========================================================================

    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setForeground(TEXT_SECONDARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JTextField createInput() {
        JTextField field = new JTextField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBackground(BG_INPUT);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(TEXT_PRIMARY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(71, 85, 105), 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        return field;
    }

    private JButton createActionButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);

        Color hoverColor = (color == ACCENT) ? ACCENT_HOVER : color.brighter();
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { btn.setBackground(hoverColor); }
            @Override
            public void mouseExited(MouseEvent e) { btn.setBackground(color); }
        });

        return btn;
    }

    private void showFeedback(String message, Color color) {
        feedbackLabel.setText(message);
        feedbackLabel.setForeground(color);
    }
}
