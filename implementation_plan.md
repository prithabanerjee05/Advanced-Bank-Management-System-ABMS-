# Bank Management System with ML-Based Fraud Detection

A full-stack academic MVP featuring a Java Swing desktop app, JDBC/MySQL backend with ACID transactions, a Python FastAPI ML microservice (Isolation Forest), and a real-time anomaly interception pipeline.

## Proposed Architecture

```mermaid
graph TB
    subgraph "Java Desktop Application"
        UI["Java Swing UI<br/>(Customer + Admin)"]
        TE["Transaction Engine<br/>(Thread-Safe, ACID)"]
        INT["ML Anomaly Interceptor<br/>(Async HTTP Proxy)"]
        DAO["DAO Layer<br/>(JDBC + Row Locking)"]
    end

    subgraph "Python Microservice"
        API["FastAPI REST Endpoint<br/>POST /predict"]
        ML["Isolation Forest Model<br/>(Scikit-Learn)"]
        SYN["Synthetic Data Generator<br/>(Pandas/NumPy)"]
    end

    subgraph "MySQL Database"
        DB["Tables: users, accounts,<br/>transactions, audit_log,<br/>quarantine_queue"]
    end

    UI -->|"Submit Transfer"| TE
    TE -->|"Pause & Gather Telemetry"| INT
    INT -->|"JSON Feature Vector<br/>(HTTP POST)"| API
    API --> ML
    ML -->|"Anomaly Score"| INT
    INT -->|"Score < threshold → COMMIT"| DAO
    INT -->|"Score ≥ threshold → ROLLBACK<br/>+ Quarantine"| DAO
    DAO --> DB
    SYN -->|"Training Data"| ML
```

## Project Structure

```
g:\BMS\
├── database/
│   └── schema.sql                    # Full DDL + seed data
│
├── ml-service/                       # Python FastAPI microservice
│   ├── main.py                       # FastAPI app + /predict endpoint
│   ├── train_model.py                # Synthetic data gen + Isolation Forest training
│   ├── model/                        # Persisted model artifacts (.joblib)
│   └── requirements.txt
│
├── java-app/                         # Java SE 17 desktop application
│   ├── lib/                          # JARs (mysql-connector, gson, etc.)
│   ├── src/
│   │   └── com/bms/
│   │       ├── Main.java             # Entry point
│   │       ├── db/
│   │       │   └── DatabaseManager.java      # JDBC connection pool & txn helpers
│   │       ├── model/
│   │       │   ├── User.java
│   │       │   ├── Account.java
│   │       │   ├── Transaction.java
│   │       │   ├── AuditLog.java
│   │       │   └── QuarantineEntry.java
│   │       ├── dao/
│   │       │   ├── UserDAO.java
│   │       │   ├── AccountDAO.java
│   │       │   ├── TransactionDAO.java
│   │       │   ├── AuditLogDAO.java
│   │       │   └── QuarantineDAO.java
│   │       ├── service/
│   │       │   ├── AuthService.java          # Login + SHA-256 hashing
│   │       │   ├── TransactionService.java   # Core deposit/withdraw/transfer
│   │       │   └── FraudInterceptor.java     # Async ML bridge + quarantine logic
│   │       ├── client/
│   │       │   └── MLClient.java             # HTTP POST to FastAPI /predict
│   │       └── ui/
│   │           ├── LoginFrame.java
│   │           ├── CustomerDashboard.java     # Transaction screen
│   │           └── AdminDashboard.java        # Fraud audit + quarantine mgmt
│   └── compile.bat                   # Build script
│
└── README.md                         # Execution steps
```

---

## Proposed Changes

### 1. Database Layer

#### [NEW] [schema.sql](file:///g:/BMS/database/schema.sql)

Full MySQL DDL script creating:

| Table | Purpose |
|---|---|
| `users` | Customer/Admin profiles with SHA-256 hashed passwords, role enum (`CUSTOMER`/`ADMIN`), KYC fields (full name, email, phone, government ID, address) |
| `accounts` | Bank accounts linked to users, balance with `DECIMAL(15,2)`, status enum (`ACTIVE`/`FROZEN`/`CLOSED`), timestamps |
| `transactions` | Immutable ledger: type (`DEPOSIT`/`WITHDRAWAL`/`TRANSFER`), amount, from/to accounts, status (`SUCCESS`/`FAILED`/`QUARANTINED`), anomaly score, timestamps |
| `audit_log` | Append-only log capturing every mutation attempt — includes actor, action type, details JSON, IP address |
| `quarantine_queue` | Flagged transfers awaiting admin review — links to transaction, anomaly score, feature vector JSON, resolution status (`PENDING`/`APPROVED`/`REJECTED`) |

Includes seed data: 1 admin user and 2 sample customers with accounts.

---

### 2. Python ML Microservice

#### [NEW] [train_model.py](file:///g:/BMS/ml-service/train_model.py)

- Generates ~10,000 synthetic transactions using NumPy/Pandas with realistic distributions
- Engineers features: `amount_zscore`, `velocity_1h` (transfers in last hour), `std_dev_transfers` (historical σ), `ip_locality_score`
- Injects ~5% anomalous records (extreme amounts, high velocity bursts)
- Trains `IsolationForest(contamination=0.05)` and persists via `joblib`

#### [NEW] [main.py](file:///g:/BMS/ml-service/main.py)

- FastAPI app loading the persisted model on startup
- `POST /predict` — accepts JSON with feature vector fields, returns `{ "anomaly_score": float, "is_anomaly": bool }`
- `GET /health` — readiness probe
- CORS middleware enabled for local dev

#### [NEW] [requirements.txt](file:///g:/BMS/ml-service/requirements.txt)

```
fastapi==0.104.1
uvicorn==0.24.0
scikit-learn==1.3.2
pandas==2.1.4
numpy==1.26.2
joblib==1.3.2
```

---

### 3. Java Backend — Core Engine

#### [NEW] [DatabaseManager.java](file:///g:/BMS/java-app/src/com/bms/db/DatabaseManager.java)

- Singleton JDBC connection manager with configurable URL/credentials
- `getConnection()` returns connections with `autoCommit=false` for manual transaction control
- Helper methods: `beginTransaction()`, `commitTransaction()`, `rollbackTransaction()`

#### [NEW] Model classes: [User.java](file:///g:/BMS/java-app/src/com/bms/model/User.java), [Account.java](file:///g:/BMS/java-app/src/com/bms/model/Account.java), [Transaction.java](file:///g:/BMS/java-app/src/com/bms/model/Transaction.java), [AuditLog.java](file:///g:/BMS/java-app/src/com/bms/model/AuditLog.java), [QuarantineEntry.java](file:///g:/BMS/java-app/src/com/bms/model/QuarantineEntry.java)

Plain Java POJOs mapping to database tables.

#### [NEW] DAO classes: [UserDAO.java](file:///g:/BMS/java-app/src/com/bms/dao/UserDAO.java), [AccountDAO.java](file:///g:/BMS/java-app/src/com/bms/dao/AccountDAO.java), [TransactionDAO.java](file:///g:/BMS/java-app/src/com/bms/dao/TransactionDAO.java), [AuditLogDAO.java](file:///g:/BMS/java-app/src/com/bms/dao/AuditLogDAO.java), [QuarantineDAO.java](file:///g:/BMS/java-app/src/com/bms/dao/QuarantineDAO.java)

- Structural DAO pattern with parameterized SQL
- `AccountDAO.getForUpdate(accountId)` uses `SELECT ... FOR UPDATE` (row-level locking)
- `TransactionDAO.insertTransaction()` creates immutable ledger entries
- `AuditLogDAO.log()` appends to the audit trail on every operation
- `QuarantineDAO` manages the flagged-transfer queue

#### [NEW] [AuthService.java](file:///g:/BMS/java-app/src/com/bms/service/AuthService.java)

- SHA-256 password hashing with salt
- Login validation returning user role for routing

#### [NEW] [TransactionService.java](file:///g:/BMS/java-app/src/com/bms/service/TransactionService.java)

- Thread-safe `deposit()`, `withdraw()`, `transfer()` methods
- `synchronized` blocks + row-level DB locks to prevent double-spending
- Full ACID: `BEGIN → LOCK ROWS → VALIDATE → MUTATE → COMMIT/ROLLBACK`
- Transfers route through `FraudInterceptor` before commit

---

### 4. Java Backend — ML Interceptor Pipeline

#### [NEW] [MLClient.java](file:///g:/BMS/java-app/src/com/bms/client/MLClient.java)

- Uses `java.net.http.HttpClient` (JDK 11+) — no external HTTP lib needed
- `predictAnomaly(Map<String, Double> features)` → sends POST to `http://localhost:8000/predict`
- Parses JSON response for `anomaly_score` and `is_anomaly`
- Timeout handling (3s) — defaults to "allow" on ML service unavailability with audit log warning

#### [NEW] [FraudInterceptor.java](file:///g:/BMS/java-app/src/com/bms/service/FraudInterceptor.java)

The bridge between the transaction engine and ML service:

1. **Pause** — Intercepts transfer before DB commit
2. **Gather telemetry** — Queries historical data to build feature vector:
   - `std_dev_transfers`: σ of sender's past transfer amounts
   - `velocity_1h`: count of transfers by this account in the last 60 minutes
   - `amount_zscore`: how many σ this transfer amount deviates from mean
   - `ip_locality_score`: simulated IP locality differential (random for MVP)
3. **Transmit** — Sends feature vector JSON to FastAPI
4. **Decide**:
   - Score < 0.7 → **COMMIT** transaction, log to audit
   - Score ≥ 0.7 → **ROLLBACK** transaction, insert into `quarantine_queue`, log to audit

---

### 5. Java Swing UI

#### [NEW] [LoginFrame.java](file:///g:/BMS/java-app/src/com/bms/ui/LoginFrame.java)

- Username/password fields with SHA-256 verification
- Routes to `CustomerDashboard` or `AdminDashboard` based on user role
- Registration option for new customers (onboarding + KYC)

#### [NEW] [CustomerDashboard.java](file:///g:/BMS/java-app/src/com/bms/ui/CustomerDashboard.java)

- **Account Overview**: Balance display, account number, status
- **Transaction Panel**: Tabs for Deposit, Withdraw, Transfer (with target account input)
- **Transaction History**: Scrollable `JTable` showing all past transactions with status indicators
- Real-time feedback on fraud interception (dialog showing "Transaction under review" / "Transaction flagged")

#### [NEW] [AdminDashboard.java](file:///g:/BMS/java-app/src/com/bms/ui/AdminDashboard.java)

- **Quarantine Queue**: `JTable` listing all pending flagged transfers with anomaly scores, feature vectors, timestamps
- **Actions**: "Approve" (releases hold → commits transfer) and "Reject" (confirms block → refunds)
- **Audit Log Viewer**: Searchable/filterable `JTable` of all system audit events
- **User Management**: View all customers, freeze/unfreeze accounts

#### [NEW] [Main.java](file:///g:/BMS/java-app/src/com/bms/Main.java)

Entry point — sets Swing look-and-feel (Nimbus), launches `LoginFrame`.

---

## Verification Plan

### Automated Tests
- Run `python train_model.py` → verify `model/isolation_forest.joblib` is created
- Run `uvicorn main:app` → hit `GET /health` and `POST /predict` with sample payload
- Compile Java app → verify successful compilation with no errors

### Manual Verification
1. Start MySQL → run `schema.sql` → verify all 5 tables created with seed data
2. Start Python API → confirm `/health` returns 200
3. Launch Java app → login as customer → perform deposit, withdrawal, transfer
4. Trigger fraud: make a very large transfer → verify it gets quarantined
5. Login as admin → view quarantine queue → approve/reject flagged transfer
6. Check audit log for complete trail of all operations

---

## Open Questions

> [!IMPORTANT]
> **Database Choice**: The plan uses MySQL. You mentioned PostgreSQL as an alternative — should I proceed with **MySQL** or switch to **PostgreSQL**? (MySQL is more common for academic projects and simpler to set up on Windows.)

> [!NOTE]
> **Anomaly Threshold**: I've set 0.7 as the anomaly score threshold for quarantining. This is tunable. The Isolation Forest `decision_function` returns scores where more negative = more anomalous; I'll normalize to 0–1 range where higher = more anomalous.

> [!NOTE]
> **IP Locality**: Since this is a desktop app (no real IP tracking), the `ip_locality_score` feature will be simulated with a random value for the MVP. This is noted in comments as a production extension point.
