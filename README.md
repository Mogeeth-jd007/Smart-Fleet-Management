# Smart Fleet Management & Logistics Optimization System (MVP)

Modular monolith built with **React (Vite)**, **Spring Boot 4.2.0 (Java 25)**, and **MySQL**.

## Project Structure

- `backend/` — Spring Boot REST API, Flyway migrations (`src/main/resources/db/migration/`), JPA, validation, and global error handling.
- `frontend/` — React + React Router client with shared `apiClient` and feature module folders.

## Prerequisites

- Java 25 (Temurin / OpenJDK 25)
- Node.js 20+ and npm
- MySQL 8.x server

## Environment Configuration

Copy `.env.example` values into your environment (do not commit `.env`):

- `DB_URL` (default: `jdbc:mysql://localhost:3306/smart_fleet?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
- `DB_USERNAME` (default: `root`)
- `DB_PASSWORD` (default: empty)
- `SERVER_PORT` (default: `8080`)
- `CORS_ALLOWED_ORIGINS` (default: `http://localhost:5173`)

## Running Locally

### 1. Backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Run tests:

```powershell
cd backend
.\mvnw.cmd test
```

Once MySQL is running, verify full Spring context + Flyway + MySQL connection:

```powershell
$env:RUN_DB_TESTS="true"
.\mvnw.cmd test
```

### 2. Frontend

```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` — the M0 Foundation page calls `GET /api/health` via the Vite `/api` proxy.
