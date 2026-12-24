# CourseLens

**Intelligent Course Material Q&A and Knowledge Retrieval System**  
**Software Project Training — Java Final Project — Topic 5 (Advanced)**  
**Prepared by:** Godfred Akowuah (Git identity: `Godfred-saja`)

CourseLens is a full-stack university course knowledge platform. Instructors upload PDF, DOCX, TXT and Markdown materials; the application extracts and chunks their text into MySQL. Students ask questions or enter keywords and receive the most relevant passages with document, course, file and page citations. Curated instructor FAQs are prioritised when they strongly match a question. The system never fabricates an answer: when no sufficiently relevant FAQ or passage exists, it clearly reports that.

The project uses Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, MySQL 8, Vue 3, Vite, Element Plus, Axios and Vue Router. It has complete student, instructor and administrator workspaces and is reproducible from the SQL scripts and README.

![Student dashboard](docs/screenshots/11_student_dashboard_after_queries.png)

## 1. What is implemented

### Student
- Dashboard with live counts and recent questions.
- Browse courses, materials and active FAQs.
- Ask a natural-language question or keyword search with optional course filter.
- Search result page with:
  - curated FAQ answer first when matched;
  - top matching passages;
  - source document name, original file name, course and PDF page number when available;
  - relevance percentage/label and matched-term highlighting;
  - protected source download.
- Honest no-result message with suggestions.
- Private query history: open, reopen stored result snapshots and delete own records.
- Profile and password settings.

### Instructor
- Dashboard with own course, document, FAQ, passage and query metrics.
- View assigned courses and edit their titles/descriptions.
- Upload PDF, DOCX, TXT and MD files to own courses with a configurable 20 MiB application limit.
- Truthful processing status (`Uploaded`, `Processing`, `Processed`, `Failed`) and readable failure details.
- Own-material list with filter/search by course, status, title/file name.
- View details, rename, deactivate/reactivate, reprocess, download and delete own documents.
- FAQ management (create, edit, activate/deactivate) for own courses with matching keywords.
- Private-library content search over own courses (does not write student history).
- Aggregate common-question insights for own courses (no student identities).

### Administrator
- Live administration dashboard: users, courses, documents, chunks, FAQs, query totals, seven-day query trend.
- User management: create, edit, assign role, activate/deactivate, reset password and delete inactive unreferenced accounts; self-deactivation and last-active-admin guards.
- Role management: view authorities and counts, edit display label/description (system names immutable).
- Course category management and course management with safe deletion guards.
- System-wide document repository: inspect, edit title, activate/deactivate, reprocess, download/delete.
- FAQ oversight for every course.
- Query activity monitor with filters (outcome, course, student/question search), pagination and aggregate statistics.

### Shared/security
- BCrypt password hashing.
- Stateless HS256 JWT authentication.
- Backend enforcement of role, ownership and state rules (not only hidden UI).
- Ownership checks for instructor courses/documents/FAQs and student history.
- Upload extension + content-type + signature/package validation and safe generated storage names.
- Private local file storage outside web serving; download only through an authorised controller.
- Uniform JSON errors and validation messages.
- CORS allow-list configuration.
- No secrets committed; `.env` is ignored. A missing JWT secret gets an ephemeral development fallback with a warning.
- Responsive Vue UI with loading, empty, error and confirmation states.

## 2. Architecture

![System architecture](docs/diagrams/System_Architecture.png)

```text
Vue 3 SPA ──Axios/JWT──► Spring Security filter ──► REST controllers
                                                     │
                                               service layer
                                  ┌────────────────┼─────────────────┐
                                  ▼                ▼                 ▼
                            Spring Data JPA    local file store   PDFBox / POI
                                  │           (private UUIDs)       + chunker
                                  ▼
                               MySQL 8 (schema, FULLTEXT, history)
```

- **PDF** text is extracted page by page so passages keep page numbers.
- **DOCX** is read with Apache POI (no reliable page numbers).
- **TXT/MD** are decoded as UTF-8; binary content is rejected.
- Text is chunked to at most **1,000 characters**, preserving page boundaries.
- Retrieval does MySQL FULLTEXT candidate selection with a parameterised LIKE fallback for short terms, then Java re-ranking using coverage, TF-IDF-style term weights, phrase and title bonuses. See [System Design](docs/02_System_Design.md).

## 3. Technology stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Backend | Spring Boot 3.5.16, Spring Web, Spring Data JPA, Spring Security, Bean Validation, Maven 3.9.9 |
| Auth | BCrypt, JJWT 0.12.6 (HS256) |
| Document processing | Apache PDFBox 3.0.5, Apache POI 5.4.1 |
| Database | MySQL 8.0, InnoDB, FULLTEXT index |
| Frontend | Vue 3.5, Vite 8.4, Element Plus 2.14, Axios 1.22, Vue Router 4.6 |
| Testing | JUnit 5, Mockito, Spring Security Test, Node fetch API, Playwright Core (Chrome) |
| Tooling | Git, npm, Maven wrapper, PlantUML (diagrams), Python (document deliverables) |

## 4. Prerequisites

- **Java 21 JDK** (`java -version`, `javac -version`).
- **Maven** — a Maven wrapper is committed under `backend/`; no system Maven is required once the wrapper downloads its distribution.
- **MySQL 8.0** server/client. MySQL 8.0.45 was used for verification.
- **Node.js 20.19+** (Node 24.16 was used) and npm.
- Git.
- Chrome or Edge for the optional browser tests/screenshots.
- Windows PowerShell 5.1+ for the optional helper scripts; the manual commands are cross-platform.

## 5. Setup

### 5.1 Environment file

```powershell
Copy-Item .env.example .env
```

Fill in `.env` (never commit it). Minimum values:

```ini
DB_URL=jdbc:mysql://127.0.0.1:3306/course_qa?useSSL=false&allowPublicKeyRetrieval=true&connectionTimeZone=LOCAL&characterEncoding=utf8
DB_USERNAME=course_qa_app
DB_PASSWORD=your-strong-database-password
JWT_SECRET=at-least-32-random-characters
FRONTEND_ORIGIN=http://localhost:5173,http://127.0.0.1:5173
UPLOAD_DIR=./storage/uploads
```

`JWT_SECRET` should be at least 32 UTF-8 bytes. If omitted, the backend generates an ephemeral secret and logs a warning; sessions then reset on each backend restart.

> The shipped `.env.example` targets the isolated **port 3307** helper (Option B below). For an existing MySQL server on port 3306, use Option A, change `DB_URL` to port 3306 and provide your own credentials.

### 5.2 Database

**Option A — an existing MySQL server (recommended for a normal development machine):**

```sql
CREATE DATABASE course_qa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'course_qa_app'@'localhost' IDENTIFIED BY 'use-a-strong-password';
GRANT ALL PRIVILEGES ON course_qa.* TO 'course_qa_app'@'localhost';
FLUSH PRIVILEGES;
```

Set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` accordingly. The backend defaults to port 3306.

**Option B — isolated Windows development instance used for this build (port 3307):**

The repository has an optional `scripts/start-local-mysql.ps1` helper. It uses installed MySQL 8 binaries, stores data in the ignored `_mysql/` directory, and creates the application database/user from `.env`. It does **not** alter the MySQL80 Windows service or its existing data.

```powershell
.\scripts\start-local-mysql.ps1
```

For this workspace, `.env` points at that local instance on `127.0.0.1:3307`. The isolated instance's empty root account is bound to loopback and is for development only; do not use it in production. The normal `MySQL80` service was left untouched.

Then create the schema/seed automatically by starting the backend, or run [database/schema.sql](database/schema.sql) and [database/seed.sql](database/seed.sql) manually. Spring Boot automatically runs the byte-identical classpath copies in `backend/src/main/resources/db/`. Hibernate runs in `validate` mode. See [database/README.md](database/README.md).

The seed is one-time (guard: `app_metadata.seed_v1`). On first ready-run, the app also submits four bundled sample files through the real upload/processing pipeline (guard: `app_metadata.demo_materials_v1`).

### 5.3 Backend

```powershell
# From the repository root; the helper reads .env and uses the Maven wrapper
.\scripts\start-backend.ps1
```

Manual alternative:

```powershell
$env:DB_URL="jdbc:mysql://127.0.0.1:3307/course_qa?useSSL=false&allowPublicKeyRetrieval=true&connectionTimeZone=LOCAL&characterEncoding=utf8"
$env:DB_USERNAME="course_qa_app"
$env:DB_PASSWORD="your-password"
$env:JWT_SECRET="at-least-32-random-characters"
$env:UPLOAD_DIR="./storage/uploads"
cd backend
.\mvnw.cmd spring-boot:run
```

The API starts at `http://localhost:8080`. Health check: `GET http://localhost:8080/api/health`.

### 5.4 Frontend

```powershell
cd frontend
npm install
npm run dev
```

Open `http://127.0.0.1:5173`. Vite proxies `/api` to `http://127.0.0.1:8080`, so no CORS issue occurs in development. For a production build:

```powershell
npm run build
```

If serving `dist/` from another origin, set `VITE_API_BASE_URL=http://localhost:8080/api` at build time (or adapt the deployment), and add that origin to `FRONTEND_ORIGIN`.

Helper: `.\scripts\start-frontend.ps1` installs dependencies if needed and starts Vite.

## 6. Sample accounts

| Role | Username | Password | Assigned scope |
|---|---|---|---|
| Administrator | `admin` | `Admin@123` | All system management |
| Instructor | `instructor` | `Instructor@123` | CS201, CS210 (own courses) |
| Instructor | `instructor2` | `Instructor2@123` | CS305 (own course) |
| Student | `student` | `Student@123` | Browse/search all active materials, private history |
| Student | `student2` | `Student2@123` | Second student for privacy checks |

See [Sample_Test_Accounts.md](docs/Sample_Test_Accounts.md). Passwords are BCrypt hashes in the database. The login page has one-click demo fill buttons for the three main roles. These are demo accounts; change them before any real deployment.

## 7. Testing and verification

```powershell
# Backend unit and security tests (no MySQL required)
cd backend
.\mvnw.cmd test

# API end-to-end against the running backend with demo data
cd ..
node scripts/api-smoke.mjs

# Frontend production build
cd frontend
npm run build

# Browser smoke test (backend + npm run dev required)
npm run test:ui
```

Actual results from the final verification on 17 December 2026:

| Check | Result |
|---|---|
| Maven/JUnit tests | **50 passed, 0 failed** |
| API smoke checks | **140 passed, 0 failed** |
| Browser smoke checks (Chrome) | **42 passed, 0 failed** |
| Frontend production build | succeeded |

Evidence: [api-smoke-results.json](docs/test-results/api-smoke-results.json), [ui-smoke-results.json](docs/test-results/ui-smoke-results.json), [maven-tests.txt](docs/test-results/maven-tests.txt), [frontend-build.txt](docs/test-results/frontend-build.txt), and [Testing report](docs/04_Testing.md). See [Test_Cases.xlsx](docs/Test_Cases.xlsx) for the 58-case workbook.

**Note about the API smoke script:** it creates and removes unique test records and intentionally leaves one deactivated FAQ in CS201 for soft-delete inspection. Run it against a disposable database before a pristine demonstration, or reset/recreate the database afterwards. The delivered demo database was reset and then used for the final browser walkthrough. Stored check details redact bearer JWTs and password fields; assertion names, counts and outcomes are unchanged.

## 8. Project structure

```text
.
├── backend/                       Spring Boot API, tests, Maven wrapper
│   ├── src/main/java/com/courseqa/
│   │   ├── config/               Security, CORS, demo-data initializer
│   │   ├── controller/           REST endpoints by role
│   │   ├── dto/                  Explicit request/response records
│   │   ├── exception/            Uniform API errors
│   │   ├── model/                JPA entities + enums
│   │   ├── repository/           Spring Data JPA + JDBC candidate repository
│   │   ├── security/             JWT service, filter, user details
│   │   └── service/              Auth, catalogue, documents, retrieval, FAQ, analytics
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   ├── db/schema.sql, db/data.sql
│   │   └── sample-materials/     Bundled PDF/DOCX/TXT/MD demo files
│   └── src/test/java/…           JUnit/MockMvc tests
├── frontend/                      Vue 3 SPA
│   ├── src/api/                   Axios modules
│   ├── src/router/                Routes + role guards
│   ├── src/stores/                Session/auth state
│   ├── src/layout/                Role-aware app shell
│   ├── src/components/            Brand, cards, highlights, FAQ manager, etc.
│   ├── src/views/                 Student/instructor/admin pages
│   └── tests/ui-smoke.mjs         Playwright browser test
├── database/                      schema.sql, seed.sql + manual setup notes
├── docs/                          requirements, design, report, diagrams, screenshots, slides, code guide
├── sample-materials/              Demo course files (also bundled in backend resources)
├── scripts/                       Local DB/backend/frontend helpers and API smoke test
├── .github/ISSUE_TEMPLATE/        Peer-testing bug-report template
├── .env.example                   Placeholder environment configuration
└── README.md
```

## 9. Documentation deliverables

| Deliverable | File |
|---|---|
| Requirements specification | [docs/01_Requirements.md](docs/01_Requirements.md) |
| System design | [docs/02_System_Design.md](docs/02_System_Design.md) |
| Development plan | [docs/03_Development_Plan.md](docs/03_Development_Plan.md) |
| Testing report / commands | [docs/04_Testing.md](docs/04_Testing.md) |
| Defense plan and demo script | [docs/06_Defense_Plan.md](docs/06_Defense_Plan.md) |
| API documentation | [docs/API_Documentation.md](docs/API_Documentation.md) |
| Database design | [docs/Database_Design.md](docs/Database_Design.md) |
| Sample accounts | [docs/Sample_Test_Accounts.md](docs/Sample_Test_Accounts.md) |
| Test cases workbook | [docs/Test_Cases.xlsx](docs/Test_Cases.xlsx) |
| AI usage log | [docs/AI_Usage_Log.md](docs/AI_Usage_Log.md) |
| Project report (DOCX/PDF) | [docs/Project_Report.docx](docs/Project_Report.docx), [docs/Project_Report.pdf](docs/Project_Report.pdf) |
| Code explanation guide (PDF) | [docs/Code_Explanation_Guide.pdf](docs/Code_Explanation_Guide.pdf) — 14 chapters, 49 defense questions |
| Presentation | [docs/Presentation_Slides.pptx](docs/Presentation_Slides.pptx), [docs/Presentation_Slides.pdf](docs/Presentation_Slides.pdf), [docs/Presentation_Script.md](docs/Presentation_Script.md) |
| Diagrams | [docs/diagrams/](docs/diagrams/) |
| Screenshots | [docs/screenshots/](docs/screenshots/) |
| Peer-testing checklist | [docs/Peer_Testing_Checklist.md](docs/Peer_Testing_Checklist.md) |
| Change request log | [docs/Change_Request_Log.md](docs/Change_Request_Log.md) |

## 10. API summary

The full API reference is in [API_Documentation.md](docs/API_Documentation.md). The public groups are:

- `/api/auth/*`, `/api/profile` — login/me/logout and profile.
- `/api/courses`, `/api/categories`, `/api/faqs`, `/api/materials`, `/api/documents/{id}/download` — authenticated reads and guarded downloads.
- `/api/student/*` — search, private history, dashboard.
- `/api/instructor/*` — own courses, documents, search, FAQs, dashboard/insights.
- `/api/admin/*` — users/roles, categories, courses, repository, FAQs, query monitoring, dashboard.
- `/api/health` — public health check.

## 11. Security and responsible AI

- Passwords: BCrypt; no password is returned by any API.
- JWT: signed HS256, environment-provided secret (or ephemeral dev fallback).
- Backend authorisation: method security plus service-level ownership/state checks.
- Uploads: extension, content type, signature/package, size limit, private UUID storage, no static mapping.
- SQL: JPA/parameterised native queries; fallback placeholder generation is server-controlled, never user-interpolated.
- `.env`, uploads, build outputs, node_modules and local tool data are ignored by Git.
- The system intentionally does **not** call an LLM. The required retrieval/Q&A flow is deterministic, offline and citation-based. An optional LLM layer would need to use the same retrieved evidence and retain fallback retrieval; it is not claimed here.
- The AI Usage Log in [docs/AI_Usage_Log.md](docs/AI_Usage_Log.md) is honest about the development assistance and the concrete defects that were found and fixed.

## 12. Troubleshooting

| Symptom | Resolution |
|---|---|
| `Missing .env` in helper scripts | Copy `.env.example` to `.env` and fill values. |
| `Unknown database` / connection refused | Ensure MySQL is running; create `course_qa` and user; check port in `DB_URL`. For this workspace, run `scripts/start-local-mysql.ps1` if using the isolated port-3307 instance. |
| `Access denied for user` | Correct `DB_USERNAME`/`DB_PASSWORD` and user host (`localhost` vs `127.0.0.1`). |
| `Schema-validation: wrong column type` | The database has an outdated schema. Recreate from the current SQL scripts or apply the current DDL; do not let a stale schema and validate mode disagree. |
| Upload status `FAILED` | Open document details to read `error_message`; scanned PDFs are not OCR'd, and renamed/corrupt files are rejected. |
| PDF upload gives 400 | Check it is a real PDF (not a renamed image or DOCX), within the size limit. |
| Frontend gets 401 | Sign in again; check that `JWT_SECRET` has not changed after restart while using an old token. |
| Vite shows API errors | Confirm backend is running at `http://127.0.0.1:8080`; Vite dev proxy is configured for `/api`. |
| Port 8080/5173 already in use | Stop the previous process or configure a different port (frontend `vite.config.js`, backend `SERVER_PORT`). |
| Browser test fails to launch | Install Chrome or Edge, install frontend dev dependencies, and run `npm run dev` + backend first. |
| `JWT_SECRET must contain at least 32 UTF-8 bytes` | Use a longer random environment value; or leave it blank only for ephemeral development. |

## 13. Limitations and future improvements

- Retrieval is lexical (full-text + stemming + scoring), not semantic embedding search. Paraphrases/synonyms may not match.
- No OCR for scanned PDFs (university scope explicitly excludes it).
- DOCX/TXT/MD have no reliable page numbers; only PDFs carry page citations.
- Document processing is synchronous; a production system would use a background queue/progress endpoint.
- The SPA stores the bearer token in `sessionStorage`; HttpOnly SameSite cookies plus CSRF protection would be a production hardening improvement. There is no XSS injection through search text because Vue escapes content and no `v-html` is used.
- Local file storage and a single application instance are used.
- No public self-registration; administrators provision accounts.
- No optional LLM synthesis, no vector database, no external search engine.
- The project was assembled in one accelerated session on 17 December 2026. Git timestamps are truthful and were not backdated. The planned multi-day university process, instructor change request, peer testing and GitHub push still require real-world follow-up.

## 14. GitHub and external checkpoints

- **Local Git:** initialized and committed incrementally with meaningful feature/test/documentation messages. Commit dates are actual.
- **GitHub remote:** no authenticated GitHub session/credential was available in this environment, so no repository was created and no push was claimed. The student can create a repository (`intelligent-course-material-qa-system` is suggested), add it as `origin`, push `main` and verify the remote.
- **Day 6 change request:** not received; recorded as pending in [Change_Request_Log.md](docs/Change_Request_Log.md). No fake change was implemented.
- **Day 8 peer testing:** not performed against a classmate's app; no bugs/evidence were invented. The [checklist](docs/Peer_Testing_Checklist.md) and [GitHub issue template](.github/ISSUE_TEMPLATE/bug_report.md) are ready.
- **Defense:** use [the defense plan](docs/06_Defense_Plan.md) and [code explanation guide](docs/Code_Explanation_Guide.pdf). Ownership of every line requires the student's own review and live Q&A practice.

## 15. License

Educational university project. Third-party libraries retain their own licenses.
