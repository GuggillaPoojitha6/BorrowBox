# BorrowBox Backend

Spring Boot 3.3.8 (Java 21) REST API for BorrowBox Peer-to-Peer Rental Marketplace.

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `SERVER_PORT` | `8080` | HTTP port |
| `DB_URL` | `jdbc:mysql://localhost:3306/borrowbox?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | MySQL 8 JDBC URL |
| `DB_USERNAME` | `root` | MySQL username |
| `DB_PASSWORD` | `root` | MySQL password |
| `JWT_SECRET` | Built-in dev key | HMAC-SHA256 signing secret (override in production) |
| `JWT_EXPIRATION_MS` | `86400000` | Standard token TTL (24h) |
| `JWT_REMEMBER_EXPIRATION_MS` | `604800000` | Remember-me token TTL (7d) |
| `UPLOAD_DIR` | `./uploads` | Local directory for uploaded product, profile, and dispute images |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5500,...` | Comma-separated allowed frontend origins |
| `PASSWORD_RESET_MODE` | `DEV_PREVIEW` | `DEV_PREVIEW` returns reset code in API response; set `EMAIL_ONLY` when wiring an external email service |
| `ADMIN_SEED_ENABLED` | `true` | Seeds initial Admin user on startup |
| `ADMIN_EMAIL` | `admin@borrowbox.local` | Seeded admin email |
| `ADMIN_PASSWORD` | `Admin@BorrowBox123` | Seeded admin password |

## Run & Test

```bash
mvn test
mvn spring-boot:run
```
