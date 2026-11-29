-- =============================================================================
-- Advanced Bank Management System (ABMS)
-- Safe Production Migration / Schema Verification Script
-- Run safely against existing or fresh MySQL 8.0+ databases
-- =============================================================================

USE bms_db;

-- 1. Verify Users Table exists with required indexes
CREATE TABLE IF NOT EXISTS users (
    user_id         INT AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    password_hash   VARCHAR(128) NOT NULL,
    password_salt   VARCHAR(64)  NOT NULL,
    role            ENUM('CUSTOMER', 'ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(100) NOT NULL UNIQUE,
    phone           VARCHAR(20),
    government_id   VARCHAR(50),
    address         TEXT,
    status          ENUM('ACTIVE', 'SUSPENDED') NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_role (role),
    INDEX idx_users_status (status)
) ENGINE=InnoDB;

-- 2. Verify Accounts Table
CREATE TABLE IF NOT EXISTS accounts (
    account_id      INT AUTO_INCREMENT PRIMARY KEY,
    user_id         INT NOT NULL,
    account_number  VARCHAR(20) NOT NULL UNIQUE,
    balance         DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    currency        VARCHAR(3) NOT NULL DEFAULT 'INR',
    status          ENUM('ACTIVE', 'FROZEN', 'CLOSED') NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_accounts_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_balance_non_negative CHECK (balance >= 0),
    INDEX idx_accounts_user (user_id),
    INDEX idx_accounts_status (status)
) ENGINE=InnoDB;

-- 3. Verify Transactions Table
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id  INT AUTO_INCREMENT PRIMARY KEY,
    type            ENUM('DEPOSIT', 'WITHDRAWAL', 'TRANSFER') NOT NULL,
    amount          DECIMAL(15, 2) NOT NULL,
    from_account_id INT,
    to_account_id   INT,
    status          ENUM('SUCCESS', 'FAILED', 'QUARANTINED') NOT NULL,
    anomaly_score   DOUBLE DEFAULT NULL,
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

-- 4. Verify Audit Log Table
CREATE TABLE IF NOT EXISTS audit_log (
    log_id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id         INT,
    action          VARCHAR(50) NOT NULL,
    entity_type     VARCHAR(30),
    entity_id       INT,
    details         JSON,
    ip_address      VARCHAR(45),
    severity        ENUM('INFO', 'WARNING', 'CRITICAL') NOT NULL DEFAULT 'INFO',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_audit_user (user_id),
    INDEX idx_audit_action (action),
    INDEX idx_audit_severity (severity),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB;

-- 5. Verify Quarantine Queue Table
CREATE TABLE IF NOT EXISTS quarantine_queue (
    quarantine_id   INT AUTO_INCREMENT PRIMARY KEY,
    transaction_id  INT NOT NULL,
    from_account_id INT NOT NULL,
    to_account_id   INT NOT NULL,
    amount          DECIMAL(15, 2) NOT NULL,
    anomaly_score   DOUBLE NOT NULL,
    feature_vector  JSON NOT NULL,
    resolution      ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    resolved_by     INT,
    resolved_at     TIMESTAMP NULL,
    notes           TEXT,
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

-- 6. Safe Seed for Admin (Inserts admin user only if absent)
INSERT INTO users (username, password_hash, password_salt, role, full_name, email, phone, government_id, address, status)
SELECT 'admin', 'ca2b2a63200ff928236d2e6fcdd8dd3f421f11c3496c561494aebe64f2759e66', 'adminsalt01', 'ADMIN', 'System Administrator', 'admin@bms-bank.com', '+1-555-0100', 'GOV-ADMIN-001', 'ABMS Corporate HQ, Suite 100', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'admin');
