# Bank Management System (BMS)
## ML-Based Fraud Detection with Real-Time Anomaly Interception

A full-stack academic project featuring a Java Swing desktop application, JDBC/MySQL backend with ACID-compliant transactions, a Python FastAPI ML microservice (Isolation Forest), and a real-time anomaly interception pipeline that bridges both systems.

---

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│                 Java Swing Desktop App                   │
│  ┌──────────┐  ┌──────────────┐  ┌───────────────────┐ │
│  │  Login    │→ │  Customer    │  │  Admin Dashboard  │ │
│  │  Frame    │  │  Dashboard   │  │  (Quarantine Mgmt)│ │
│  └──────────┘  └──────┬───────┘  └───────────────────┘ │
│                        │                                  │
│  ┌─────────────────────▼──────────────────────────────┐ │
│  │           Transaction Service (ACID)                │ │
│  │  deposit() │ withdraw() │ transfer()                │ │
│  └──────────────────┬─────────────────────────────────┘ │
│                      │ (transfers only)                   │
│  ┌──────────────────▼──────────────────────────────── ┐ │
│  │         Fraud Interceptor Pipeline                  │ │
│  │  1. Pause  2. Gather Features  3. Query ML          │ │
│  │  4. COMMIT or ROLLBACK + Quarantine                 │ │
│  └──────────────────┬──────────────────────────────── ┘ │
│                      │ HTTP POST (JSON)                   │
│  ┌──────────────────▼───┐  ┌──────────────────────┐    │
│  │   ML Client (JDK     │  │  DAO Layer (JDBC)    │    │
│  │   HttpClient)        │  │  Row-level locking   │    │
│  └──────────┬───────────┘  └──────────┬───────────┘    │
└─────────────┼──────────────────────────┼────────────────┘
              │                          │
              ▼                          ▼
  ┌───────────────────┐      ┌───────────────────┐
  │  Python FastAPI   │      │  MySQL Database    │
  │  /predict         │      │  5 tables          │
  │  Isolation Forest │      │  ACID transactions │
  └───────────────────┘      └───────────────────┘
```

---

## Prerequisites

| Tool | Version | Purpose |
|------|---------|---------|
| JDK | 17+ | Java compilation and runtime |
| MySQL | 8.0+ | Relational database |
| Python | 3.10+ | ML microservice runtime |
| pip | Latest | Python package manager |

---

## Step-by-Step Setup Guide

### Step 1: Database Setup

1. Start your MySQL server.
2. Open a MySQL client (MySQL Workbench, command line, etc.).
3. Run the schema script:

```bash
mysql -u root -p < database/schema.sql
```

4. **Important**: Update the database password in `java-app/src/com/bms/db/DatabaseManager.java`:

```java
private static final String PASS = "your_mysql_password_here";
```

### Step 2: Download MySQL JDBC Driver

1. Download the MySQL Connector/J JAR from:
   https://dev.mysql.com/downloads/connector/j/

2. Place the `mysql-connector-j-8.x.x.jar` file in `java-app/lib/`:

```
java-app/
  lib/
    mysql-connector-j-8.3.0.jar   ← Place here
```

### Step 3: Python ML Microservice Setup

```bash
# Navigate to the ml-service directory
cd ml-service

# Create a virtual environment (recommended)
python -m venv venv
venv\Scripts\activate        # Windows
# source venv/bin/activate   # Mac/Linux

# Install dependencies
pip install -r requirements.txt

# Train the Isolation Forest model
python train_model.py

# Start the FastAPI server
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```

The API will be available at `http://localhost:8000`. Verify it:
- Health check: `http://localhost:8000/health`
- API docs: `http://localhost:8000/docs`

### Step 4: Java Application Build & Run

```bash
# Navigate to the java-app directory
cd java-app

# Option A: Use the build script
compile.bat

# Option B: Manual compilation
mkdir out
javac -d out -cp "lib/*" -sourcepath src src/com/bms/Main.java src/com/bms/db/*.java src/com/bms/model/*.java src/com/bms/dao/*.java src/com/bms/service/*.java src/com/bms/client/*.java src/com/bms/ui/*.java

# Run
java -cp "out;lib/*" com.bms.Main
```

### Step 5: Test the Application

**Login as Admin:**
- Username: `admin`
- Password: `admin123`

**Login as Customer:**
- Username: `john_doe`
- Password: `pass1234`

OR

- Username: `jane_smith`
- Password: `pass5678`

> **Note**: The seed passwords use pre-computed hashes with specific salts. If they don't work, register a new user through the UI.

**Test Fraud Detection:**
1. Log in as `john_doe`
2. Try transferring a very large amount (e.g., $40,000) to `ACC-100002`
3. The ML model should flag this as anomalous
4. Log in as `admin` to view the quarantine queue
5. Approve or reject the flagged transfer

---

## Seed Data

| Username | Password | Role | Account # | Balance |
|----------|----------|------|-----------|---------|
| admin | admin123 | ADMIN | — | — |
| john_doe | pass1234 | CUSTOMER | ACC-100001 | $5,000.00 |
| jane_smith | pass5678 | CUSTOMER | ACC-100002 | $7,500.00 |

---

## Project Structure

```
BMS/
├── database/
│   └── schema.sql              # MySQL DDL + seed data
│
├── ml-service/
│   ├── main.py                 # FastAPI app
│   ├── train_model.py          # ML model trainer
│   ├── model/                  # Trained model artifacts
│   └── requirements.txt        # Python dependencies
│
├── java-app/
│   ├── lib/                    # JAR dependencies
│   ├── src/com/bms/
│   │   ├── Main.java           # Entry point
│   │   ├── db/                 # Database connectivity
│   │   ├── model/              # POJOs
│   │   ├── dao/                # Data access objects
│   │   ├── service/            # Business logic + fraud interceptor
│   │   ├── client/             # ML HTTP client
│   │   └── ui/                 # Java Swing screens
│   └── compile.bat             # Build script
│
└── README.md                   # This file
```

---

## Key Features

- **ACID Transactions**: All banking operations use database transactions with row-level locking
- **SHA-256 Authentication**: Passwords hashed with random salts
- **ML Fraud Detection**: Isolation Forest trained on synthetic data
- **Real-time Interception**: Transfers are scored before commit
- **Quarantine Pipeline**: Flagged transactions await admin review
- **Immutable Audit Trail**: Every operation is logged
# Advanced-Bank-Management-System-ABMS-
