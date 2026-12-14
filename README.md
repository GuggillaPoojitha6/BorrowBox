# BorrowBox — Share • Rent • Earn

BorrowBox is a complete full-stack peer-to-peer rental marketplace where community members list unused household items, furniture, appliances, study gear, and outdoor equipment for rent within their city, while borrowers discover and request items for direct peer-to-peer meetup.

> **Important Business Rule:** BorrowBox does **not** include online payments, payment gateways, wallets, or platform commissions. Daily rental rates and optional security deposits are displayed for informational purposes and settled directly between Owner and Borrower during meetup.

---

## Architecture

- **Frontend:** HTML5, CSS3, Vanilla JavaScript (Fetch API), Lucide Icons, Responsive CSS (no React/Angular/Vue, horizontal top navigation only).
- **Backend:** Java 21, Spring Boot 3.3.8 (Spring Web, Spring Data JPA, Hibernate, Spring Security, Bean Validation), layered modular monolith (`Controller -> Service -> Repository -> MySQL`).
- **Database:** MySQL 8 (`database/schema.sql`).
- **Authentication:** JWT (HMAC-SHA256) with BCrypt password hashing and token-blacklist logout invalidation.
- **Image Storage:** Replaceable `FileStorageService` backed by configurable local storage (`LocalFileStorageService`).

---

## Project Structure

```
BorrowBox/
├── frontend/
│   ├── index.html
│   ├── pages/
│   ├── css/
│   └── js/
├── backend/
│   ├── src/
│   ├── pom.xml
│   ├── Dockerfile
│   └── README.md
├── database/
│   └── schema.sql
└── README.md
```

---

## Quick Start

### 1. MySQL 8 Setup
Run `database/schema.sql` in MySQL 8 (or let Hibernate `ddl-auto: update` + `DataSeeder` initialize the schema and default categories automatically):

```sql
SOURCE database/schema.sql;
```

### 2. Start the Backend
Set your environment variables (see `backend/README.md`) and run:

```bash
cd backend
mvn spring-boot:run
```

Backend runs on `http://localhost:8080`.
Default seeded Admin credentials (configurable via env vars `ADMIN_EMAIL` and `ADMIN_PASSWORD`):
- **Email:** `admin@borrowbox.local`
- **Password:** `Admin@BorrowBox123`

### 3. Serve the Frontend
Serve `frontend/` with any static HTTP server (e.g., VS Code Live Server on port `5500`, `npx serve frontend`, or `python -m http.server 5500` inside `frontend/`), then open:

`http://localhost:5500/index.html`

The API base URL is centrally configured in `frontend/js/config.js` (defaults to `http://localhost:8080/api`).

---

## Password Recovery Configuration

No external SMTP provider is required out of the box. By default (`PASSWORD_RESET_MODE=DEV_PREVIEW`), requesting a password reset on `pages/forgot-password.html` generates a time-limited token in `password_reset_tokens` and displays it so the reset flow can be completed end-to-end. To connect an email provider later, inject a mail sender into `AuthService.initiatePasswordReset` and set `PASSWORD_RESET_MODE=EMAIL_ONLY`.

---

## Automated Tests

Run the full Spring Boot integration test suite:

```bash
cd backend
mvn test
```
