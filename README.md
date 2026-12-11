# PeopleOps · Employee Management System

PeopleOps is a portfolio project for managing employee records, payroll history, and documents. It uses a Spring Boot REST API, MySQL 8, and a SvelteKit frontend written in JavaScript with Tailwind CSS.

- **Manager** can search and maintain employee records, add salary revisions, generate and update payslips, and upload, verify, and download documents.
- **Admin** can also soft-delete employees, delete documents, manage manager accounts, and view audit and login logs.

## Architecture

```mermaid
flowchart LR
    subgraph UI["SvelteKit · JavaScript · Tailwind CSS"]
        SignIn["/auth/login"]
        Workspaces["/manager and /admin"]
        Client["Shared fetch helper"]
        SignIn --> Client
        Workspaces --> Client
    end
    subgraph API["Spring Boot API"]
        Security["Spring Security and JWT"]
        Controllers["Controllers and DTOs"]
        Services["Services and transactions"]
        JPA["JPA repositories"]
        Migrations["Flyway migrations"]
        Security --> Controllers --> Services --> JPA
    end
    Client -->|"REST requests with a Bearer token after login"| Security
    JPA --> DB[("MySQL 8")]
    Migrations --> DB
    Services --> Files[("Local upload directory")]
```

SvelteKit selects the workspace and hides actions outside the user's role. Spring Security enforces those permissions at the API. The browser keeps the JWT in tab-scoped `sessionStorage` so a refresh preserves sign-in. Browser scripts can read that storage, so preventing script injection matters. The API checks the signature, expiry, and the account's current token version.

## Database

```mermaid
erDiagram
    DEPARTMENTS |o--o{ EMPLOYEES : groups
    EMPLOYEES |o--o{ EMPLOYEES : manages
    EMPLOYEES ||--o{ SALARY_HISTORY : has
    EMPLOYEES ||--o{ PAYSLIPS : receives
    EMPLOYEES ||--o{ EMPLOYEE_DOCUMENTS : has
    APP_USERS |o--o{ LOGIN_LOGS : attempts

    DEPARTMENTS {
        bigint id PK
        varchar name UK
    }
    EMPLOYEES {
        bigint id PK
        varchar employee_code UK
        varchar work_email UK
        bigint department_id FK
        bigint reporting_manager_id FK
        boolean deleted
    }
    SALARY_HISTORY {
        bigint id PK
        bigint employee_id FK
        date effective_from
        decimal gross
        decimal net
    }
    PAYSLIPS {
        bigint id PK
        bigint employee_id FK
        smallint pay_year
        tinyint pay_month
        decimal net_pay
        varchar status
    }
    EMPLOYEE_DOCUMENTS {
        bigint id PK
        bigint employee_id FK
        varchar stored_file_name UK
        boolean verified
    }
    APP_USERS {
        bigint id PK
        varchar username UK
        varchar role
        bigint token_version
        datetime locked_until
    }
    LOGIN_LOGS {
        bigint id PK
        bigint user_id FK
        boolean success
        varchar failure_reason
    }
    CODE_SEQUENCES {
        varchar name PK
        bigint next_val
    }
    AUDIT_LOGS {
        bigint id PK
        varchar entity_type
        bigint entity_id
        varchar performed_by
    }
```

The code sequence is a standalone counter. Audit records identify the actor and target through stored values. MySQL enforces one salary revision per employee and effective date and one payslip per employee and month. Flyway creates the nine application tables, five departments, and the employee code counter. Employee and payroll records are created through the app.

## Run locally on Windows

Use PowerShell 7, JDK 21 or newer, and Node.js 22.12 or newer. For the database, use an existing MySQL 8.0.16 or newer installation or Docker Desktop with Compose v2. Maven Wrapper downloads Maven on first use.

### Choose a MySQL setup

**Existing MySQL.** Create the database in MySQL Workbench or the MySQL client.

```sql
CREATE DATABASE IF NOT EXISTS ems_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

From the repository root, set the API connection in PowerShell.

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/ems_db'
$env:DB_USER = 'root'
$env:DB_PASS = Read-Host 'MySQL password' -MaskInput
```

**Docker Compose.** This optional setup gives reviewers the same MySQL configuration from one command. Compose starts only MySQL, with a separate app account and host port `3307` so it can coexist with MySQL on `3306`. The API and UI still run from their own terminals.

```powershell
$env:MYSQL_ROOT_PASSWORD = Read-Host 'Choose a Docker MySQL root password' -MaskInput
$env:MYSQL_PASSWORD = Read-Host 'Choose a Docker EMS database password' -MaskInput
docker compose up -d --wait mysql

$env:DB_URL = 'jdbc:mysql://localhost:3307/ems_db'
$env:DB_USER = 'ems_user'
$env:DB_PASS = $env:MYSQL_PASSWORD
```

The named Docker volume keeps the database between restarts. Keep the database passwords from the first initialization when reusing that volume. Use `docker compose down` to stop the container and retain its data.

### Start the API

Continue in the same PowerShell window. Choose your EMS admin credentials separately from the database credentials. The admin seeder creates the first account when MySQL has no admin. Later runs use the account already in MySQL.

```powershell
Set-Location .\api\ems
$env:ADMIN_USERNAME = 'admin'
$env:ADMIN_PASSWORD = Read-Host 'Choose an EMS admin password' -MaskInput
$env:JWT_SECRET = [Convert]::ToBase64String(
    [System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32)
)
.\mvnw.cmd spring-boot:run
```

The API listens on port `8080` by default. Keep the same JWT key across restarts if existing sessions should stay valid. Upload files default to `./uploads` relative to the API's working directory and can be relocated with `UPLOAD_DIR`. Set `SWAGGER_ENABLED=false` to disable API documentation.

### Start the frontend

Open another PowerShell window at the repository root.

```powershell
Set-Location .\ui
npm.cmd ci
npm.cmd run dev
```

Open [PeopleOps sign-in](http://localhost:5173/auth/login). A manager enters `/manager` and an admin enters `/admin`. For another API origin, set `VITE_EMS_API_URL` before starting or building the UI. For another browser origin, set `UI_ORIGIN` before starting the API.

### API quick reference

- `/api/auth/login` and `/api/auth/me` issue a token and read the signed-in user.
- `/api/employees` and `/api/departments` support the directory and employee forms.
- `/api/employees/{id}/salary-history`, `/api/employees/{id}/payslips`, and `/api/payslips/{id}/status` handle payroll.
- `/api/employees/{id}/documents` handles uploads and lists. Use `/api/documents/{id}/download`, `/api/documents/{id}/verify`, and `DELETE /api/documents/{id}` for individual documents.
- `/api/admin/users`, `/api/admin/audit-logs`, and `/api/admin/login-logs` are admin routes.

Use [Swagger UI](http://localhost:8080/swagger-ui.html) to try the requests. Sign in through `POST /api/auth/login` and paste the returned token into **Authorize**.

## Verify the full project

- [ ] Flyway creates the schema and the first admin can sign in. A request to `GET /api/auth/me` without a token returns `401`.
- [ ] A manager can create, search, and edit an employee. A manager's delete request returns `403`. An admin delete returns `204`, hides the employee, and leaves the row and an audit entry in MySQL.
- [ ] Generate a payslip, then add a salary revision. The issued payslip keeps its amounts. A second payslip for the same employee and month returns `409`.
- [ ] Upload, verify, and download a PDF. An invalid file type is rejected and a file over 5 MB returns `413`. An admin can delete the document.
- [ ] On a test account, five incorrect passwords trigger a 15-minute lock. An admin can review the recorded login attempts.

### Automated tests

Create a dedicated MySQL schema using an administrative database account.

```sql
CREATE DATABASE IF NOT EXISTS ems_test
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

For Compose, open the MySQL prompt with `docker compose exec mysql mysql --user=root --password`, run the SQL above, then grant the container's app user access with `GRANT ALL PRIVILEGES ON ems_test.* TO 'ems_user'@'%';`. Use the API environment setup with credentials for this test schema. Run from `api/ems` and use port `3307` in the URL if you chose Compose.

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/ems_test'
$env:EMS_PHASE3_TEST_DB_URL = $env:DB_URL
$env:EMS_PHASE3_TEST_UPLOAD_DIR = Join-Path $env:TEMP "ems-test-uploads-$([guid]::NewGuid())"
.\mvnw.cmd test
```

The integration tests write sample rows to the test schema and use the temporary upload directory. For the frontend, run `npm.cmd run lint` and `npm.cmd run build` from `ui`.

## Three-minute resume demo

For a populated local demo, open [demo-data.sql](demo-data.sql) in MySQL Workbench, select the migrated `ems_db` schema, and execute the entire file. It adds three fictional employees, salary history, and payslips. You can rerun it safely. Search for **Maya Rao** to see the ₹50,000 October and ₹55,000 November 2026 payslips.

1. **Show both roles.** Sign in as admin, create a manager in **User accounts**, and sign in as that manager in a private window. Show that both workspaces use the same employee features.
2. **Create one fictional employee.** Use Asha Patel, `asha.patel@example.invalid`, designation **Software Engineer**, department **Engineering**, joining date `2025-01-03`, birth date `1995-04-05`, and phone `+12025550123`. Search for Asha and open the record. Explain how MySQL locks one counter row while the API assigns an employee code.
3. **Show a payslip snapshot.** Add a salary effective `2025-01-03` with a basic salary of ₹50,000 and leave the other amounts blank. Generate the January 2025 payslip, then add a revision effective `2025-01-15` at ₹55,000. Return to the Payslips table and point to the January row, where Gross and Net both remain ₹50,000. The API copies the salary effective at month-end when it generates the payslip.
4. **Show permissions and an audit trail.** Upload a sample PDF, verify it, and download it. In the admin window, delete the document or employee and open **Audit logs** to show the action and actor.

A concise resume line you can adapt:

> Built a role-based employee management system with Spring Boot, MySQL, and SvelteKit, including salary snapshots, document uploads, and audit logs.

For portfolio screenshots, capture sign-in, the employee directory, employee details, salary history, and the admin audit trail using fictional records.

## Future improvements

- Start the test database automatically in CI.
- Use shared object storage for documents when running multiple API instances.
