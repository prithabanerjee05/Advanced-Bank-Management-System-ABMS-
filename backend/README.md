# Advanced Bank Management System (ABMS) — Backend REST API

Modern Java Spring Boot 3 backend for the Advanced Bank Management System (ABMS), providing REST APIs, ACID transaction management, role-based security, and real-time integration with the Python FastAPI fraud detection microservice.

---

## 1. Prerequisites

- **Java Development Kit (JDK)**: Version 17 or higher (tested with JDK 26)
- **Apache Maven**: Version 3.8+ (or install via `brew install maven`)
- **MySQL Database**: Version 8.0+
- **Python ML Service**: Running on `http://localhost:8000` (from `ml-service/`)

---

## 2. Configuration & Environment Variables

All database and service configurations are injected through environment variables. **Never store real credentials in repository files.**

### Environment Variable Reference

| Variable | Description | Default Value |
|---|---|---|
| `SERVER_PORT` | HTTP port for the Spring Boot backend | `8080` |
| `DB_HOST` | MySQL hostname or IP | `localhost` |
| `DB_PORT` | MySQL port | `3306` |
| `DB_NAME` | Database schema name | `bms_db` |
| `DB_USERNAME` | Database username | `root` |
| `DB_PASSWORD` | Database password | *(empty)* |
| `HIKARI_MAX_POOL_SIZE` | Max active connections in HikariCP pool | `10` |
| `HIKARI_MIN_IDLE` | Minimum idle connections | `5` |
| `ML_SERVICE_URL` | Base URL for FastAPI fraud service | `http://localhost:8000` |
| `JWT_SECRET` | Secret key for JWT signing | *(configure before production)* |

Create a `.env` or set environment variables in your terminal:
```bash
export DB_HOST=localhost
export DB_PORT=3306
export DB_NAME=bms_db
export DB_USERNAME=root
export DB_PASSWORD=your_mysql_password
```

---

## 3. Database Initialization

Ensure MySQL is running and execute the canonical schema script:
```bash
mysql -u root -p < ../database/schema.sql
```

The database schema includes:
1. `users` — Customer and admin profiles with salt & SHA-256 hashes.
2. `accounts` — Bank accounts with non-negative balance constraints.
3. `transactions` — Financial operations ledger with anomaly scores.
4. `audit_log` — Append-only audit trail with JSON event payloads.
5. `quarantine_queue` — Flagged transactions held for administrative review.

---

## 4. Building and Running

### Build Project
```bash
mvn clean package -DskipTests
```

### Run Tests
```bash
mvn test
```

### Run Application
```bash
mvn spring-boot:run
```
Or run the packaged JAR:
```bash
java -jar target/bms-backend-0.0.1-SNAPSHOT.jar
```

---

## 5. Verification Endpoints

- **Application Health**:
  ```bash
  curl http://localhost:8080/api/health
  ```
  Expected output:
  ```json
  {
    "status": "UP",
    "service": "Advanced Bank Management System - Backend API",
    "version": "1.0.0",
    "timestamp": "2026-11-26T16:05:00Z"
  }
  ```

- **Spring Boot Actuator Health Probe**:
  ```bash
  curl http://localhost:8080/actuator/health
  ```
