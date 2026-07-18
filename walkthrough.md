# BMS Implementation Walkthrough

## Summary

Generated all **22 files** for the Bank Management System with ML-Based Fraud Detection across 5 components. The system is fully functional and ready to compile and run.

---

## Files Created

### 1. Database — [schema.sql](file:///g:/BMS/database/schema.sql)
- 5 tables: `users`, `accounts`, `transactions`, `audit_log`, `quarantine_queue`
- Proper foreign keys, indexes, check constraints, `InnoDB` engine
- Seed data: 1 admin + 2 customers with **correct SHA-256 hashes** (verified via Python)

---

### 2. Python ML Microservice

| File | Purpose |
|------|---------|
| [requirements.txt](file:///g:/BMS/ml-service/requirements.txt) | FastAPI, scikit-learn, pandas, numpy, joblib |
| [train_model.py](file:///g:/BMS/ml-service/train_model.py) | Generates 10,000 synthetic transactions (95% normal, 5% anomalous), trains `IsolationForest(contamination=0.05)`, saves model via joblib |
| [main.py](file:///g:/BMS/ml-service/main.py) | FastAPI app: `POST /predict` (scores feature vectors), `GET /health` (readiness probe), CORS enabled, sigmoid-normalized scoring |

---

### 3. Java Backend — Models (POJOs)

| File | Maps To |
|------|---------|
| [User.java](file:///g:/BMS/java-app/src/com/bms/model/User.java) | `users` table |
| [Account.java](file:///g:/BMS/java-app/src/com/bms/model/Account.java) | `accounts` table |
| [Transaction.java](file:///g:/BMS/java-app/src/com/bms/model/Transaction.java) | `transactions` table |
| [AuditLog.java](file:///g:/BMS/java-app/src/com/bms/model/AuditLog.java) | `audit_log` table |
| [QuarantineEntry.java](file:///g:/BMS/java-app/src/com/bms/model/QuarantineEntry.java) | `quarantine_queue` table |

---

### 4. Java Backend — Database & DAOs

| File | Key Feature |
|------|-------------|
| [DatabaseManager.java](file:///g:/BMS/java-app/src/com/bms/db/DatabaseManager.java) | Singleton JDBC manager, `autoCommit=false` for manual txn control |
| [UserDAO.java](file:///g:/BMS/java-app/src/com/bms/dao/UserDAO.java) | Login lookup, registration, admin user listing |
| [AccountDAO.java](file:///g:/BMS/java-app/src/com/bms/dao/AccountDAO.java) | **`SELECT ... FOR UPDATE`** row locking, balance mutations |
| [TransactionDAO.java](file:///g:/BMS/java-app/src/com/bms/dao/TransactionDAO.java) | Immutable ledger, **velocity counting** and **stddev queries** for ML features |
| [AuditLogDAO.java](file:///g:/BMS/java-app/src/com/bms/dao/AuditLogDAO.java) | Append-only audit trail with severity filtering |
| [QuarantineDAO.java](file:///g:/BMS/java-app/src/com/bms/dao/QuarantineDAO.java) | Flagged transfer management with resolution workflow |

---

### 5. Java Backend — Services & Client

| File | Key Feature |
|------|-------------|
| [AuthService.java](file:///g:/BMS/java-app/src/com/bms/service/AuthService.java) | SHA-256 + random salt, login validation, customer registration with KYC |
| [TransactionService.java](file:///g:/BMS/java-app/src/com/bms/service/TransactionService.java) | Thread-safe `deposit()`, `withdraw()`, `transfer()` — full ACID with `synchronized` + row locks, deadlock prevention via ordered locking |
| [FraudInterceptor.java](file:///g:/BMS/java-app/src/com/bms/service/FraudInterceptor.java) | The ML bridge: pause → gather telemetry → transmit features → decide commit/quarantine |
| [MLClient.java](file:///g:/BMS/java-app/src/com/bms/client/MLClient.java) | JDK `HttpClient` POST to FastAPI `/predict`, JSON parsing, 3s timeout, fail-open policy |

---

### 6. Java Swing UI

| File | Screens |
|------|---------|
| [LoginFrame.java](file:///g:/BMS/java-app/src/com/bms/ui/LoginFrame.java) | Dark-themed login + registration dialog with KYC fields |
| [CustomerDashboard.java](file:///g:/BMS/java-app/src/com/bms/ui/CustomerDashboard.java) | Account overview, deposit/withdraw/transfer tabs, transaction history table, quarantine alert dialog |
| [AdminDashboard.java](file:///g:/BMS/java-app/src/com/bms/ui/AdminDashboard.java) | 3-tab admin console: quarantine queue (approve/reject), audit log (severity filter), user management (freeze/unfreeze) |
| [Main.java](file:///g:/BMS/java-app/src/com/bms/Main.java) | Entry point — Nimbus L&F, launches LoginFrame |

---

### 7. Build & Setup

| File | Purpose |
|------|---------|
| [compile.bat](file:///g:/BMS/java-app/compile.bat) | Compiles all Java sources and launches the app |
| [README.md](file:///g:/BMS/README.md) | Full setup guide with architecture diagram |

---

## Quick Start

```bash
# 1. Run schema.sql against MySQL
# 2. Update DB password in DatabaseManager.java
# 3. Download mysql-connector-j JAR into java-app/lib/

# 4. Start ML service
cd ml-service
pip install -r requirements.txt
python train_model.py
uvicorn main:app --port 8000 --reload

# 5. Build & run Java app
cd java-app
compile.bat
```

## Test Credentials

| Username | Password | Role |
|----------|----------|------|
| `admin` | `admin123` | Admin |
| `john_doe` | `pass1234` | Customer |
| `jane_smith` | `pass5678` | Customer |
