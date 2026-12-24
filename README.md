# Emergency Volunteer Dispatch System

A full-stack emergency volunteer dispatch application. Citizens submit help requests with location and urgency; the system assigns the nearest hub and offers the request to available volunteers. Admins manage hubs and volunteers and view analytics through an embedded Apache Superset dashboard.

**Repository:** https://github.com/K-harsha-vardhan18/oops-ididit.git

## Tech stack

| Layer | Technology |
|-------|------------|
| Backend | Java 21, Spring Boot 3.4, Spring Data JPA |
| Database | H2, embedded and in memory (PostgreSQL optional) |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS, Leaflet |
| Analytics | Apache Superset (Docker), embedded via guest token |
| Tests | JUnit 5, Mockito, Spring MockMvc |

## Features

- **User flow:** Submit a help request with location, urgency, and required speciality; track request status.
- **Volunteer flow:** Select a volunteer profile, view offers, accept/reject assignments, mark work complete.
- **Admin flow:** CRUD hubs and volunteers; embedded Superset dashboard for operational metrics.
- **Dispatch logic:** Nearest-hub assignment (Haversine distance), sequential volunteer offers, unassigned fallback when no one is available.

## Project structure

```
oops-ididit/
├── src/main/java/com/emergency/dispatch/
│   ├── controller/     # REST API (prefixed with /api)
│   ├── service/        # Business logic (dispatch, requests, hubs, volunteers)
│   ├── repository/     # JPA repositories
│   ├── entity/         # Domain models
│   ├── dto/            # Request/response objects
│   └── util/           # Haversine distance utility
├── src/test/java/      # Unit and API tests
├── frontend/           # React SPA
├── superset/           # Local Apache Superset Docker setup (see Superset section)
├── pom.xml             # Maven backend build
└── mvnw.cmd            # Maven wrapper (Windows)
```

## Prerequisites

Install the following before running the project:

- **Java 21** (JDK)
- **Maven** (optional — the project includes `mvnw.cmd`)
- **Node.js 20+** and **npm**
- **PostgreSQL 14+** (optional, only for the `postgres` profile)
- **Docker Desktop** (for Apache Superset)

## Quick start

Start services in this order:

1. Superset (Docker)
2. Spring Boot backend
3. React frontend

### 1. Database

Nothing to set up. The app uses an embedded H2 database held in memory, so data is lost when it stops.

To use PostgreSQL instead, create a database called `volunteer_dispatch` and start the backend with the `postgres` profile:

```powershell
$env:SPRING_PROFILES_ACTIVE = "postgres"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "<your-password>"
.\mvnw.cmd spring-boot:run
```

### 2. Backend

From the project root:

```powershell
cd "C:\Users\synch\git projects\oops-ididit"
.\mvnw.cmd spring-boot:run
```

The API listens on **http://localhost:8080**. All REST controllers are mounted under `/api`.

### 3. Frontend

```powershell
cd frontend
copy .env.example .env
npm install
npm run dev
```

The app runs at **http://localhost:5173**.

| Route | Purpose |
|-------|---------|
| `/` | Home — links to user, volunteer, and admin flows |
| `/user/request` | Submit a help request |
| `/user/status/:id` | Track request status |
| `/volunteer` | Select volunteer profile |
| `/volunteer/offers` | View and respond to offers |
| `/volunteer/active/:id` | Active assignment details |
| `/admin/dashboard` | Embedded Superset analytics |
| `/admin/hubs` | Manage dispatch hubs |
| `/admin/volunteers` | Manage volunteers |

### 4. Apache Superset (admin dashboard)

The admin dashboard embeds Superset using the `@superset-ui/embedded-sdk` and a guest token issued by the Spring Boot backend.

#### First-time Superset setup

If the `superset/` folder is not present, clone Apache Superset alongside the project:

```powershell
cd "C:\Users\synch\git projects\oops-ididit"
git clone https://github.com/apache/superset.git
```

Apply the local embedding overrides in `superset/docker/pythonpath_dev/superset_config_docker.py` (included in this repo when present). Key settings:

- `EMBEDDED_SUPERSET` feature flag enabled
- `GUEST_ROLE_NAME = "Gamma"`
- `GUEST_TOKEN_JWT_SECRET` matching `superset/docker/.env`
- `TALISMAN_ENABLED = False` for local development (allows iframe scripts)

Ensure `superset/docker/.env` contains:

```env
GUEST_TOKEN_JWT_SECRET=local-dev-guest-token-secret-change-me
SUPERSET_FEATURE_EMBEDDED_SUPERSET=true
```

Start Superset:

```powershell
cd superset
docker compose -f docker-compose-image-tag.yml up -d
```

The first startup can take several minutes while containers initialize. Superset UI: **http://localhost:8088** (default login: `admin` / `admin`).

#### Enable dashboard embedding

1. Open Superset and create or import a dashboard connected to the `volunteer_dispatch` PostgreSQL database.
2. Open the dashboard → **⋯** → **Embed dashboard**.
3. Enable embedding and add allowed domains: `http://localhost:5173`, `http://127.0.0.1:5173`.
4. Copy the **embed UUID** (not the permalink slug).

Update configuration with your embed UUID:

**Backend** — `src/main/resources/application.yml`:

```yaml
superset:
  url: http://localhost:8088
  username: admin
  password: admin
  dashboard-id: <your-embed-uuid>
```

**Frontend** — `frontend/.env`:

```env
VITE_API_URL=http://localhost:8080/api
VITE_SUPERSET_DOMAIN=http://localhost:8088
VITE_SUPERSET_DASHBOARD_ID=<your-embed-uuid>
VITE_SUPERSET_DASHBOARD_URL=http://localhost:8088/superset/dashboard/p/<permalink>/
```

Restart the backend and frontend after changing these values.

> **Note:** The `superset/` directory is a full Apache Superset clone and is typically not committed to this repository. Only the custom `superset_config_docker.py` overrides are project-specific.

## Environment variables

### Backend (`application.yml`)

| Property | Description |
|----------|-------------|
| `spring.datasource.*` | Database connection (H2 by default) |
| `server.port` | API port (default `8080`) |
| `superset.url` | Superset base URL |
| `superset.username` / `superset.password` | Superset admin credentials for guest token API |
| `superset.dashboard-id` | Dashboard **embed UUID** |

### Frontend (`frontend/.env`)

| Variable | Description |
|----------|-------------|
| `VITE_API_URL` | Backend API base URL |
| `VITE_SUPERSET_DOMAIN` | Superset origin for embedded SDK |
| `VITE_SUPERSET_DASHBOARD_ID` | Dashboard embed UUID |
| `VITE_SUPERSET_DASHBOARD_URL` | Direct Superset link (fallback / troubleshooting) |

## API reference

Base URL: `http://localhost:8080/api`

### Help requests

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/requests` | Create a help request (triggers dispatch) |
| `GET` | `/requests` | List all requests |
| `GET` | `/requests/{id}` | Get request by ID |
| `PUT` | `/requests/{id}/complete` | Mark request completed |

### Assignments

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/assignments` | List assignments |
| `GET` | `/assignments/{id}` | Get assignment |
| `PUT` | `/assignments/{id}/accept` | Volunteer accepts offer |
| `PUT` | `/assignments/{id}/reject` | Volunteer rejects offer |
| `PUT` | `/assignments/{id}/complete` | Volunteer completes assignment |

### Hubs

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/hubs` | Create hub |
| `GET` | `/hubs` | List hubs |
| `GET` | `/hubs/{id}` | Get hub |
| `PUT` | `/hubs/{id}` | Update hub |
| `DELETE` | `/hubs/{id}` | Delete hub (blocked if volunteers/requests exist) |

### Volunteers

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/volunteers` | Create volunteer |
| `GET` | `/volunteers` | List volunteers |
| `GET` | `/volunteers/{id}` | Get volunteer |
| `PUT` | `/volunteers/{id}` | Update volunteer |
| `DELETE` | `/volunteers/{id}` | Delete volunteer |

### Superset (admin)

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/admin/superset/guest-token` | Issue short-lived embed token |

## Building for production

### Backend

```powershell
.\mvnw.cmd clean package
java -jar target\volunteer-dispatch-1.0.0-SNAPSHOT.jar
```

### Frontend

```powershell
cd frontend
npm run build
npm run preview
```

Production build output is in `frontend/dist/`.

## Unit tests

The project includes backend unit and API tests using JUnit 5 and Mockito.

Run all tests:

```powershell
.\mvnw.cmd test
```

Run a single test class:

```powershell
.\mvnw.cmd test -Dtest=DispatchServiceTest
```

Test reports are written to `target/surefire-reports/`.

| Test class | What it covers |
|------------|----------------|
| `HaversineUtilTest` | Geographic distance calculations |
| `DispatchServiceTest` | Nearest hub, volunteer offers, unassigned handling |
| `HelpRequestServiceTest` | Request creation, completion validation |
| `HubServiceTest` | Hub deletion rules and conflicts |
| `HelpRequestControllerTest` | HTTP status codes for request endpoints |

## Troubleshooting

| Issue | Fix |
|-------|-----|
| `mvnw.cmd` fails on paths with spaces | Use the included wrapper from the project root (fixed for spaced paths). |
| Backend cannot connect to PostgreSQL | Only applies to the `postgres` profile. Check that PostgreSQL is running and `DB_USERNAME` and `DB_PASSWORD` are set. |
| Superset containers stopped | `cd superset && docker compose -f docker-compose-image-tag.yml up -d` |
| Embedded dashboard is blank | Confirm embed UUID (not permalink ID), backend is running, and `TALISMAN_ENABLED = False` in dev config. |
| Guest token fails | Enable embedding on the dashboard in Superset; check `superset.username` / `superset.password`. |
| CORS errors | Backend allows all origins in development via `WebConfig`. |

## License

Course project — see course policy for usage and submission terms.
