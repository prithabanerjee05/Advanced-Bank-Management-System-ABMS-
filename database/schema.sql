-- =============================================================================
-- Bank Management System — Database Schema
-- Engine: MySQL 8.0+
-- Description: Full DDL for Users, Accounts, Transactions, Audit_Log,
--              and Quarantine_Queue tables with seed data.
-- =============================================================================

-- Create the database
CREATE DATABASE IF NOT EXISTS bms_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE bms_db;

-- =============================================================================
-- 1. USERS TABLE
--    Stores customer and admin profiles with hashed credentials and KYC data.
-- =============================================================================
CREATE TABLE IF NOT EXISTS users (
    user_id         INT AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    password_hash   VARCHAR(128) NOT NULL,          -- SHA-256 hex digest
    password_salt   VARCHAR(64)  NOT NULL,           -- Random salt for hashing
    role            ENUM('CUSTOMER', 'ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(100) NOT NULL UNIQUE,
    phone           VARCHAR(20),
    government_id   VARCHAR(50),                     -- KYC: national ID / passport
    address         TEXT,                            -- KYC: residential address
    status          ENUM('ACTIVE', 'SUSPENDED') NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_users_role (role),
    INDEX idx_users_status (status)
) ENGINE=InnoDB;

-- =============================================================================
-- 2. ACCOUNTS TABLE
--    Bank accounts linked to users. Supports balance tracking and status mgmt.
-- =============================================================================
CREATE TABLE IF NOT EXISTS accounts (
    account_id      INT AUTO_INCREMENT PRIMARY KEY,
    user_id         INT NOT NULL,
    account_number  VARCHAR(20) NOT NULL UNIQUE,     -- e.g., "ACC-100001"
    balance         DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    currency        VARCHAR(3) NOT NULL DEFAULT 'USD',
    status          ENUM('ACTIVE', 'FROZEN', 'CLOSED') NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_accounts_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE CASCADE,

    CONSTRAINT chk_balance_non_negative CHECK (balance >= 0),

    INDEX idx_accounts_user (user_id),
    INDEX idx_accounts_status (status)
) ENGINE=InnoDB;

-- =============================================================================
-- 3. TRANSACTIONS TABLE
--    Immutable ledger of every financial operation.
--    Acts as the single source of truth for all balance mutations.
-- =============================================================================
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id  INT AUTO_INCREMENT PRIMARY KEY,
    type            ENUM('DEPOSIT', 'WITHDRAWAL', 'TRANSFER') NOT NULL,
    amount          DECIMAL(15, 2) NOT NULL,
    from_account_id INT,                              -- NULL for deposits
    to_account_id   INT,                              -- NULL for withdrawals
    status          ENUM('SUCCESS', 'FAILED', 'QUARANTINED') NOT NULL,
    anomaly_score   DOUBLE DEFAULT NULL,              -- Score from ML model (0.0–1.0)
    description     VARCHAR(255),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_txn_from_account FOREIGN KEY (from_account_id)
        REFERENCES accounts(account_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_txn_to_account FOREIGN KEY (to_account_id)
        REFERENCES accounts(account_id) ON DELETE RESTRICT ON UPDATE CASCADE,

    CONSTRAINT chk_amount_positive CHECK (amount > 0),

    INDEX idx_txn_from (from_account_id),
    INDEX idx_txn_to (to_account_id),
    INDEX idx_txn_status (status),
    INDEX idx_txn_created (created_at)
) ENGINE=InnoDB;

-- =============================================================================
-- 4. AUDIT_LOG TABLE
--    Append-only log capturing every system event and mutation attempt.
--    Provides a complete forensic trail for compliance and debugging.
-- =============================================================================
CREATE TABLE IF NOT EXISTS audit_log (
    log_id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id         INT,                              -- Actor (NULL for system events)
    action          VARCHAR(50) NOT NULL,              -- e.g., LOGIN, DEPOSIT, TRANSFER_BLOCKED
    entity_type     VARCHAR(30),                       -- e.g., ACCOUNT, TRANSACTION
    entity_id       INT,                               -- ID of the affected entity
    details         JSON,                              -- Structured event payload
    ip_address      VARCHAR(45),                       -- IPv4 or IPv6
    severity        ENUM('INFO', 'WARNING', 'CRITICAL') NOT NULL DEFAULT 'INFO',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_audit_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,

    INDEX idx_audit_user (user_id),
    INDEX idx_audit_action (action),
    INDEX idx_audit_severity (severity),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB;

-- =============================================================================
-- 5. QUARANTINE_QUEUE TABLE
--    Holds transfers flagged by the ML anomaly interceptor.
--    Admins can approve (release) or reject (block) each entry.
-- =============================================================================
CREATE TABLE IF NOT EXISTS quarantine_queue (
    quarantine_id   INT AUTO_INCREMENT PRIMARY KEY,
    transaction_id  INT NOT NULL,
    from_account_id INT NOT NULL,
    to_account_id   INT NOT NULL,
    amount          DECIMAL(15, 2) NOT NULL,
    anomaly_score   DOUBLE NOT NULL,
    feature_vector  JSON NOT NULL,                     -- The exact features sent to ML
    resolution      ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    resolved_by     INT,                               -- Admin user_id who resolved it
    resolved_at     TIMESTAMP NULL,
    notes           TEXT,                               -- Admin notes on resolution
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_quarantine_txn FOREIGN KEY (transaction_id)
        REFERENCES transactions(transaction_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_quarantine_from FOREIGN KEY (from_account_id)
        REFERENCES accounts(account_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_quarantine_to FOREIGN KEY (to_account_id)
        REFERENCES accounts(account_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_quarantine_resolver FOREIGN KEY (resolved_by)
        REFERENCES users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,

    INDEX idx_quarantine_resolution (resolution),
    INDEX idx_quarantine_created (created_at)
) ENGINE=InnoDB;

-- =============================================================================
-- SEED DATA
-- =============================================================================

-- Admin user (password: "admin123")
-- SHA-256 of "admin123" with salt "adminsalt01" = pre-computed below
INSERT INTO users (username, password_hash, password_salt, role, full_name, email, phone, government_id, address)
VALUES (
    'admin',
    'bc931c0be5457680328c1b801077e8afd22c1be36e58578565f82982ba1efc90',
    'adminsalt01',
    'ADMIN',
    'System Administrator',
    'admin@bms-bank.com',
    '+1-555-0100',
    'GOV-ADMIN-001',
    '100 Bank HQ, Financial District, NY 10001'
);

-- Customer 1 (password: "pass1234")
INSERT INTO users (username, password_hash, password_salt, role, full_name, email, phone, government_id, address)
VALUES (
    'john_doe',
    'f04d0f2a86f3c2123cbf170670354c07c7d14f3099d15502713280e6d12c8725',
    'salt_john_01',
    'CUSTOMER',
    'John Doe',
    'john.doe@email.com',
    '+1-555-0201',
    'GOV-CUST-1001',
    '42 Oak Street, Brooklyn, NY 11201'
);

-- Customer 2 (password: "pass5678")
INSERT INTO users (username, password_hash, password_salt, role, full_name, email, phone, government_id, address)
VALUES (
    'jane_smith',
    'ee984afa0d10f55cf149223b8cf5db878115907af3bca34ffca043b7265d55f3',
    'salt_jane_01',
    'CUSTOMER',
    'Jane Smith',
    'jane.smith@email.com',
    '+1-555-0302',
    'GOV-CUST-1002',
    '88 Maple Avenue, Manhattan, NY 10010'
);

-- Accounts for seed users
INSERT INTO accounts (user_id, account_number, balance) VALUES
    (2, 'ACC-100001', 5000.00),    -- John Doe's account
    (3, 'ACC-100002', 7500.00);    -- Jane Smith's account

-- Initial audit log entries
INSERT INTO audit_log (user_id, action, entity_type, details, severity)
VALUES
    (1, 'SYSTEM_INIT', 'SYSTEM', '{"message": "Database initialized with seed data"}', 'INFO'),
    (1, 'ACCOUNT_CREATED', 'ACCOUNT', '{"account_number": "ACC-100001", "owner": "john_doe"}', 'INFO'),
    (1, 'ACCOUNT_CREATED', 'ACCOUNT', '{"account_number": "ACC-100002", "owner": "jane_smith"}', 'INFO');

-- Verify setup
SELECT 'Schema created successfully!' AS status;
SELECT COUNT(*) AS user_count FROM users;
SELECT COUNT(*) AS account_count FROM accounts;
