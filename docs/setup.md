# Setup

For Windows local development, install Node.js 20+, Java 21+, and Maven 3.9+. In one PowerShell window run `cd frontend; npm ci; npm run dev`; in another run `cd backend; mvn spring-boot:run`. Open `http://localhost:5173` and register a farmer account. The local H2 database is in memory.

For persistent PostgreSQL, use the root Docker Compose setup and environment steps in [README.md](../README.md). Flyway applies schema migrations on startup.
