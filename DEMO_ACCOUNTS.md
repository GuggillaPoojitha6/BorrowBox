# BorrowBox — Demo Accounts & Local Setup Guide

> **Notice:** All accounts listed below are for **local development and demonstration only**. Demo credentials are intentionally kept out of frontend HTML and JavaScript source files.

---

## 1. Account Status Summary

| Role | Email | Password | Provisioning Status | Login Portal |
|---|---|---|---|---|
| **Admin** | `admin@borrowbox.local` | `Admin@BorrowBox123` | **Pre-seeded by Backend** (`DataSeeder.java` on startup when `ADMIN_SEED_ENABLED=true`) | `frontend/pages/admin-login.html` |
| **Owner** (Standard `USER` role) | `owner.demo@borrowbox.local` | `BorrowBox@Demo123` | **Pending Setup** — created via Registration UI or `database/seed_demo_data.ps1` | `frontend/pages/login.html` |
| **Borrower** (Standard `USER` role) | `borrower.demo@borrowbox.local` | `BorrowBox@Demo123` | **Pending Setup** — created via Registration UI or `database/seed_demo_data.ps1` | `frontend/pages/login.html` |

---

## 2. How Roles Work in BorrowBox

- **Single Normal Account (`USER` Role) — Borrower & Owner Switching:**
  - Any registered normal member (`USER` role) can act as both **Borrower** and **Owner** from the same account.
  - After signing in at `frontend/pages/login.html`, users choose or switch their active role (`BORROWER` or `OWNER`) via `frontend/pages/role-select.html` or the **Profile** dropdown (`Switch to Owner` / `Switch to Borrower`).
  - The horizontal top navigation bar updates strictly for the active role:
    - **Borrower mode:** `Home`, `Explore`, `My Bookings`, `Favourites`, `Notifications`, `Profile`
    - **Owner mode:** `Dashboard`, `My Listings`, `Add Listing`, `Booking Requests`, `My Rentals`, `Notifications`, `Profile`
  - For demonstration clarity, two separate normal accounts (`owner.demo@borrowbox.local` and `borrower.demo@borrowbox.local`) are recommended so you can test booking requests, manual money exchange confirmations, pickup verification, return inspection, and messaging between two distinct users.
- **Separate Admin Account (`ADMIN` Role):**
  - Administrators sign in exclusively through `frontend/pages/admin-login.html` (`POST /api/auth/admin/login`).
  - The Admin Console (`frontend/pages/admin-dashboard.html`) uses a dedicated collapsible sidebar + top bar interface and has **no** Borrower/Owner role switching.
  - All authorization is enforced server-side via Spring Security + JWT (`SecurityConfig.java`).

---

## 3. Provisioning the Demo Borrower & Owner Accounts

Because `backend/src/main/java/com/borrowbox/config/DataSeeder.java` only seeds `USER`/`ADMIN` roles, default categories, and the initial Admin account, the Borrower and Owner demo accounts are **pending setup** until you either:

### Option A: Run the Automated Local Demo Seed Script (Recommended)
With MySQL 8 and the Spring Boot backend running on `http://localhost:8080`, run from the project root in PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File .\database\seed_demo_data.ps1
```

This script uses existing backend REST APIs (`/api/auth/admin/login`, `/api/admin/categories`, `/api/auth/register`, `/api/products`, `/api/products/{id}/images`) to:
1. Ensure all 10 prioritized categories exist without creating duplicates.
2. Register `owner.demo@borrowbox.local` and `borrower.demo@borrowbox.local` via `POST /api/auth/register`.
3. Create 16 realistic Hyderabad demo listings with uploaded product images.

### Option B: Register Manually via Frontend UI
1. Open `frontend/pages/register.html`.
2. Register `owner.demo@borrowbox.local` (password `BorrowBox@Demo123`) and `borrower.demo@borrowbox.local` (password `BorrowBox@Demo123`), or any local test accounts of your choice.

---

## 4. Login Instructions

1. **Borrower / Owner Login:**
   - Open `http://localhost:5500/pages/login.html`
   - Sign in with your normal member email and password.
   - Select **Borrower** or **Owner** (or switch anytime from the top-right **Profile** dropdown).
2. **Admin Login:**
   - Open `http://localhost:5500/pages/admin-login.html`
   - Sign in with `admin@borrowbox.local` / `Admin@BorrowBox123` (or your configured `ADMIN_EMAIL` / `ADMIN_PASSWORD`).
