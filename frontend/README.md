# ABMS Frontend — React + Vite + TypeScript

Modern, responsive fintech frontend for the **Advanced Bank Management System (ABMS)**.

---

## 1. Prerequisites

- **Node.js**: v18+ (tested with v26.13)
- **npm**: v9+
- **Spring Boot Backend**: Running on `http://localhost:8080` (from `backend/`)
- **FastAPI ML Service**: Running on `http://localhost:8000` (from `ml-service/`)

---

## 2. Environment Variables

Create a `.env` file in `frontend/` (based on `.env.example`):
```bash
VITE_API_BASE_URL=http://localhost:8080
```

---

## 3. Running Locally

### Install dependencies
```bash
npm install
```

### Start Vite development server
```bash
npm run dev
```
The app will be accessible at: `http://localhost:3000` (or the port specified by Vite).

### Production build
```bash
npm run build
```
Build output is generated into the `frontend/dist/` directory.

---

## 4. Default Test Credentials

| Role | Username | Password |
|---|---|---|
| **Administrator** | `admin` | `admin123` |
| **Customer 1** | `john_doe` | `pass1234` |
| **Customer 2** | `jane_smith` | `pass5678` |

Or register a new customer account directly from the **Register Customer Account** screen with KYC details.
