# ReuniteNet

A disaster-relief family reunification system. After a disaster, shelters, hospitals and relief camps
each keep their own list of the people they have taken in, in their own file formats. Families file
missing-person reports. ReuniteNet imports those facility lists, searches them for likely matches to
each report, and takes every case through review until the family is reunited.

**Live demo: [reunitenet.com](https://reunitenet.com)**. Choose "Continue as Coordinator" or
"Continue as Volunteer" on the login page; no password needed. The backend runs on a free tier that sleeps when idle, so the first sign-in can take about
a minute while it wakes up.

![ReuniteNet sign-in page: how it works in three steps on the left, one-click demo buttons above the sign-in form on the right](docs/screenshots/login.png)

**Stack:** Java 21 · Spring Boot 4 · Spring Security (JWT) · Spring Data JPA · Flyway · PostgreSQL 16 ·
React 19 + TypeScript + Vite · Leaflet · JUnit 5 + Testcontainers · Docker · GitHub Actions

> **Origin.** ReuniteNet began as a four-person group project for CSYE 7374 (Design Patterns):
> a Java 17 Swing desktop app on SQLite with 75 JUnit tests. This repository is my port of
> it to a hosted web app: a Spring Boot REST API, a React frontend and Postgres. In the original I built the
> matching engine, region-widening search, the case lifecycle, review requests and their tests, so the
> port is centered on those.

## Features

- **Role-based login.** Three roles (Administrator, Coordinator, Volunteer), each granting a fixed set
  of permissions. Stateless JWT authentication; every service method is guarded with `@PreAuthorize`.
- **User management.** Administrators add accounts, change roles, reset passwords, and disable or unlock people. Disabling
  someone, or changing their role or password, ends their open sessions at once instead of when their token expires.
- **Facility imports.** Upload a shelter CSV, a hospital XML or a legacy relief-camp TXT feed. Each format
  has its own adapter, and all three produce the same survivor records.
- **Deleting an import.** A coordinator asks for a wrong file to be removed; an administrator sees what would change, then
  deletes or keeps it. Cases lose those candidates, and a file with a confirmed match cannot be deleted.
- **Match search with region widening.** Search starts in the region where the person was last seen,
  widens to regions within 900 km, then searches everywhere, stopping as soon as a strong match (score ≥ 0.75)
  appears. Every candidate comes back with a per-strategy score breakdown.
- **Automatic re-matching.** Importing a facility list searches again for every active case. When someone in the new
  file is a possible match (score ≥ 0.60), they join the case's candidates and an alert appears on the dashboard.
- **Case lifecycle.** File a report → possible match → confirm or reject → mark reunited. Volunteers can
  request a coordinator's review; only coordinators can confirm a match or close a case. Optimistic locking stops two people from overwriting
  each other's change to the same case.
- **Sibling reports.** Add a missing brother or sister from an existing case: the new case copies the reporter,
  contacts, place and incident, and links back to the original.
- **Emails to families.** Confirming a match or marking a case reunited writes the reporter an email. It is saved in the same
  transaction as the case change (a transactional outbox), sent in the background, and tried up to three times. Emails never
  say where the person is, because nobody has checked who filed the report. On the live demo, sending is simulated.
- **Audit trail.** Every import, report, search, decision and user change is recorded with who did it, in which role, and when.
  Coordinators and administrators can read it, by day, filtered by person or kind of action.
- **Report export.** Download a case summary, the audit trail or the operation's statistics as PDF, HTML or CSV.
  Each export is itself recorded in the audit trail.
- **Facilities map.** Every facility on a Leaflet map with its current survivor count.

## Design patterns

The original app was built to exercise GoF patterns. In the port I kept the ones that still do real work,
and let Spring replace the ones that only existed to wire the desktop app together.

| Pattern | Where | What it does |
|---|---|---|
| **Strategy** | `matching/MatchingStrategyAPI` + `PhoneticNameStrategy`, `AgeRangeStrategy`, `LocationStrategy`, `DescriptionKeywordStrategy`, `IncidentStrategy` | Each strategy scores one aspect of a candidate from 0 to 1 (name by Soundex, age within a tolerance, …). |
| **Composite** | `matching/WeightedCompositeStrategy` | A weighted group of strategies that is itself a strategy, so a whole scoring recipe is used like a single strategy. Also produces the score breakdown. |
| **Template Method** | `matching/AbstractMatchingPipeline` → `StandardSearchPipeline`, `ChildPrioritySearchPipeline` | Fixed search algorithm (filter → build strategy → score → rank) with steps the subclasses fill in. The child pipeline weights physical description more heavily and widens the age tolerance. |
| **State** | `casestate/CaseStateAPI` → `OpenState`, `PossibleMatchState`, `ConfirmedState`, `ReunitedState` | Each case status decides which actions are legal. An illegal transition throws `InvalidTransitionException`, which the API returns as `409 Conflict`. |
| **Adapter** | `importer/CsvShelterAdapter`, `XmlHospitalAdapter`, `LegacyFeedAdapter` | Turns three unrelated facility formats into one `SurvivorRecordSourceAPI`. The legacy adapter wraps `LegacyRedCrossFeed`, an older fixed-format feed. |
| **Factory Method** | `importer/AbstractRecordSourceFactory` → one factory per format | Creates the right adapter for an uploaded file. Callers never name an adapter class. |
| **Prototype** | `model/MissingPersonReport.cloneForSibling` | Creates a sibling's report by copying an existing one and replacing only the person's own details. |
| **Observer** | `importer/DatasetImported` → `service/AutoRematchListener` | `ImportService` publishes an event and the listener re-matches active cases, so importing knows nothing about matching. It runs after the import commits, so a failed re-match never loses imported data. |
| **Observer** | `notification/CaseStatusChanged` → `notification/FamilyEmailListener` | `CaseService` announces a new status and the listener writes the family's email, so case handling knows nothing about email. |
| **Observer** | `audit/ActionPerformed` → `audit/AuditListener` | Services publish what a user did and the listener records it. It runs inside the action's own transaction, so an action and its audit entry are saved together or not at all. |
| **Bridge** | `report/AbstractReport` (`CaseSummaryReport`, `AuditTrailReport`, `OperationStatisticsReport`) → `report/ReportRendererAPI` (`PdfReportRenderer`, `HtmlReportRenderer`, `CsvReportRenderer`) | What a report says and which file format it becomes vary independently, so a new format works for every report and a new report comes in every format. |
| **Adapter** | `notification/EmailGatewayAPI` → `SmtpEmailGateway`, `SimulatedEmailGateway` | Wraps Spring's `JavaMailSender` behind the app's own interface. A setting picks the real or the simulated one at startup. |

**Replaced by Spring:**

| In the Swing app | In this port |
|---|---|
| Hand-written Abstract Factory as the composition root | Spring's dependency-injection container (`@Service`, `@Component`, constructor injection) |
| Singleton registry | Spring beans, which are singletons by default |
| Protection Proxy around the service layer | Spring Security filter chain + `@PreAuthorize` method security |
| `ReunificationFacade` | `@Service` classes such as `CaseService` and `ImportService` |
| SQLite DAOs | JPA entities and repositories, schema managed by Flyway |

Two pipelines are registered as beans, and `RegionWideningSearch` gets them through constructor
injection as a `List<AbstractMatchingPipeline>`. Adding a third search mode means adding one class, with no
changes to existing code.

## Project layout

```
backend/                       Spring Boot API (package com.reunitenet)
  src/main/java/.../matching   Strategy, Composite, Template Method, region widening
  src/main/java/.../casestate  State pattern for the case lifecycle
  src/main/java/.../importer   Adapters + Factory Method for facility files
  src/main/java/.../notification   Emails to families: outbox, retries, SMTP or simulated delivery
  src/main/java/.../report     Bridge: reports and their PDF, HTML and CSV renderers
  src/main/java/.../security   JWT, roles and permissions, demo accounts
  src/main/java/.../web        REST controllers and request/response records
  src/main/resources/db/migration   Flyway migrations (schema + reference data)
frontend/                      React + TypeScript + Vite
docker-compose.yml             Local Postgres 16
.github/workflows/ci.yml       CI: backend tests, frontend build + lint, Docker image build
```

## API

All endpoints are under `/api` and, except login, need an `Authorization: Bearer <token>` header.
Errors come back as RFC 9457 problem-details JSON.

| Method | Path | Permission |
|---|---|---|
| `POST` | `/api/auth/login` | public |
| `GET` | `/api/auth/me` | signed in |
| `GET` | `/api/users`, `/api/users/roles` | `MANAGE_USERS` |
| `POST` | `/api/users` | `MANAGE_USERS` |
| `POST` | `/api/users/{username}/role` (or `disable`, `enable`, `unlock`, `password`) | `MANAGE_USERS` |
| `GET` | `/api/reference` | `VIEW_DATA` |
| `GET` | `/api/facilities` | `VIEW_DATA` |
| `POST` | `/api/imports` (multipart file) | `IMPORT_DATA` |
| `GET` | `/api/imports` (the latest ten, or `?all=true`) | `IMPORT_DATA` |
| `POST` | `/api/imports/{id}/deletion-request` | `REQUEST_DATASET_DELETION` |
| `DELETE` | `/api/imports/{id}/deletion-request` (keep the data) | `DELETE_DATASET` |
| `GET` | `/api/imports/{id}/deletion-impact` | `DELETE_DATASET` |
| `DELETE` | `/api/imports/{id}` | `DELETE_DATASET` |
| `GET` | `/api/alerts` | `VIEW_DATA` |
| `GET` | `/api/audit?page=0` (optional: `username`, `type`) | `VIEW_AUDIT` |
| `GET` | `/api/audit/export?format=PDF` (or `HTML`, `CSV`) | `VIEW_AUDIT` + `EXPORT_REPORTS` |
| `GET` | `/api/statistics/export?format=PDF` (or `HTML`, `CSV`) | `EXPORT_REPORTS` |
| `POST` | `/api/reports` | `FILE_REPORT` |
| `POST` | `/api/matches/search` | `SEARCH_MATCHES` |
| `GET` | `/api/cases`, `/api/cases/{id}` | `VIEW_DATA` |
| `GET` | `/api/cases/{id}/export?format=PDF` (or `HTML`, `CSV`) | `EXPORT_REPORTS` |
| `GET` | `/api/cases/{id}/emails` | `VIEW_DATA` |
| `POST` | `/api/cases/{id}/siblings` | `FILE_REPORT` |
| `POST` | `/api/cases/{id}/review-request` | `REQUEST_REVIEW` |
| `POST` | `/api/cases/{id}/confirm` | `CONFIRM_MATCH` |
| `POST` | `/api/cases/{id}/reject` | `REJECT_MATCH` |
| `POST` | `/api/cases/{id}/reunite` | `MARK_REUNITED` |
| `GET` | `/actuator/health` | public |

Volunteers have `VIEW_DATA`, `FILE_REPORT`, `SEARCH_MATCHES` and `REQUEST_REVIEW`. Coordinators also
import data, confirm, reject, mark cases reunited, read the audit trail and export reports. Administrators have every permission.

## Run locally

Requirements: Java 21, Node 20+, Docker.

**1. Database.** Starts Postgres 16 on host port **5433** (so it doesn't clash with a local Postgres on 5432), and Mailpit, a test
inbox for emails:

```bash
docker compose up -d
```

Flyway creates the schema and the reference data (regions, facilities, incidents) when the backend
starts.

**2. Backend** on http://localhost:8080. The app refuses to start without a JWT secret. Put local settings
in `backend/application-local.properties` (gitignored; never commit it):

```properties
reunitenet.security.jwt-secret=<at least 32 random characters, e.g. from: openssl rand -hex 32>
# Optional: demo accounts are created only for the passwords you set
reunitenet.security.demo.admin-password=...
reunitenet.security.demo.coordinator-password=...
reunitenet.security.demo.volunteer-password=...
```

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

The demo usernames are `admin`, `coordinator` and `volunteer`.

Emails to families are simulated by default. To send them to the Mailpit test inbox instead, set
`REUNITENET_EMAIL_DELIVERY=smtp` when starting the backend, and read them at http://localhost:8025.

**3. Frontend** on http://localhost:5173:

```bash
cd frontend
npm install
npm run dev
```

**Sample data.** Fictional facility files in all three formats are in
`backend/src/test/resources/sample-data/`. Sign in as a coordinator and upload them on the Import page,
which also offers one of each format to download.

## Tests

```bash
cd backend && ./mvnw verify          # JUnit 5 + Spring Boot Test; Testcontainers starts a real Postgres
cd frontend && npm run build && npm run lint
```

The backend tests cover the matching strategies and pipelines, region widening, every case-state
transition, all three import formats, every endpoint, and the authorization rules. They need Docker
running. CI runs the same commands on every push and pull request.

## Deploy

The backend ships as a Docker image (`backend/Dockerfile`: a Maven build stage, then a slim Java 21 runtime
running as a non-root user). The database is hosted Postgres, and the frontend is a static Vite build.

```bash
docker build -t reunitenet-backend backend
```

### Backend environment variables

| Variable | Required | Purpose |
|---|---|---|
| `DB_URL` | yes | JDBC URL, e.g. `jdbc:postgresql://<host>/<db>?sslmode=require` |
| `DB_USERNAME` | yes | Database user |
| `DB_PASSWORD` | yes | Database password |
| `REUNITENET_SECURITY_JWT_SECRET` | yes | Signs login tokens; at least 32 random characters. Changing it signs everyone out. |
| `REUNITENET_CORS_ALLOWED_ORIGINS` | yes | The frontend's public URL, e.g. `https://reunitenet.example.app` (comma-separate several). Default: `http://localhost:5173`. |
| `REUNITENET_SECURITY_DEMO_ADMIN_PASSWORD` | no | Creates the `admin` demo account |
| `REUNITENET_SECURITY_DEMO_COORDINATOR_PASSWORD` | no | Creates the `coordinator` demo account |
| `REUNITENET_SECURITY_DEMO_VOLUNTEER_PASSWORD` | no | Creates the `volunteer` demo account |
| `REUNITENET_EMAIL_DELIVERY` | no | `simulated` (default) records emails without sending them; `smtp` really sends. Render's free tier blocks SMTP ports 25, 465 and 587. |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | with `smtp` | The mail server |
| `REUNITENET_EMAIL_FROM` | no | Sender address. Default: `ReuniteNet <no-reply@reunitenet.com>`. |
| `PORT` | no | Port to listen on. Render and Railway set it automatically. Default: `8080`. |

Flyway runs the migrations automatically on startup, so a new empty database needs no manual setup.
Use `/actuator/health` as the host's health check.

### Frontend environment variables

| Variable | Purpose |
|---|---|
| `VITE_API_URL` | The backend's public URL, e.g. `https://reunitenet-api.example.app`. Read at **build** time, so redeploy the frontend after changing it. |
| `VITE_DEMO_COORDINATOR_PASSWORD` | Optional. Shows a one-click "Continue as Coordinator" button on the login page. Must match the backend's demo password. Public once set. |
| `VITE_DEMO_VOLUNTEER_PASSWORD` | Optional. Same, for the `volunteer` account. The admin account is never shown. |
| `VITE_CARTO_API_KEY` | Basemap key from [CARTO](https://carto.com/basemaps/apikey) (free for non-commercial use). Restrict it to the frontend's domain; CARTO requires a separate key for `localhost`. Without it the map tiles show a watermark. |

Build command `npm run build`, output directory `dist`, root directory `frontend`.
