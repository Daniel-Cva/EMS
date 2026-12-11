# EMS Build Guide

Run PeopleOps locally, verify the installation, and find the code for your first change. The SvelteKit UI runs on port `5173`, the Spring Boot API on `8080`, and MySQL stores the employee and payroll data. For the architecture and database diagrams, see the [project README](README.md).

## 1. Clone the project

Use Windows with PowerShell 7, Git, JDK 21 or newer, and Node.js 22.12 or newer with npm. Choose either MySQL 8.0.16 or newer or Docker Desktop with Compose v2. Allow internet access for the first dependency download.

```powershell
git --version
java -version
javac -version
node --version
npm.cmd --version

$repoUrl = Read-Host 'GitHub repository URL'
git clone $repoUrl PeopleOps
Set-Location PeopleOps
```

Keep this first terminal at the repository root for database setup. Use your own database and application credentials.

## 2. Choose one MySQL setup

### Installed MySQL on port 3306

Start the MySQL service. In MySQL Workbench or the MySQL client, run the following with an account that can create databases.

```sql
CREATE DATABASE IF NOT EXISTS ems_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

In the first PowerShell terminal, enter credentials for an account that can create tables and read and write data in `ems_db`.

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/ems_db'
$env:DB_USER = Read-Host 'MySQL username'
$env:DB_PASS = Read-Host 'MySQL password' -MaskInput
```

### Docker MySQL on port 3307

Start Docker Desktop and wait for its engine. Run these commands from the repository root in the first terminal.

```powershell
$env:MYSQL_ROOT_PASSWORD = Read-Host 'Choose the Docker MySQL root password' -MaskInput
$env:MYSQL_PASSWORD = Read-Host 'Choose the ems_user password' -MaskInput
docker compose up -d --wait mysql
docker compose ps

$env:DB_URL = 'jdbc:mysql://localhost:3307/ems_db'
$env:DB_USER = 'ems_user'
$env:DB_PASS = $env:MYSQL_PASSWORD
```

The [Compose file](docker-compose.yml) starts MySQL and creates the database and app account on first initialization. Look for a healthy service before continuing. A named volume keeps the data across restarts. Save both passwords for future sessions.

## 3. Start the API and create the first admin

Continue in the first terminal so the API inherits the database settings.

```powershell
$env:ADMIN_USERNAME = 'admin'
$env:ADMIN_PASSWORD = Read-Host 'Choose your PeopleOps admin password' -MaskInput
$env:JWT_SECRET = [Convert]::ToBase64String(
    [System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32)
)
Set-Location .\api\ems
.\mvnw.cmd spring-boot:run
```

The Maven Wrapper downloads Maven on first use. Flyway applies the schema migrations, and the application creates the admin when the database has no admin account. Keep this terminal running. Open [Swagger UI](http://localhost:8080/swagger-ui.html) and try `POST /api/auth/login` with the PeopleOps credentials. A successful response contains a token.

## 4. Start the UI

Open a second PowerShell terminal at the repository root.

```powershell
Set-Location .\ui
npm.cmd ci
npm.cmd run dev
```

Keep this terminal running. Open [PeopleOps sign-in](http://localhost:5173/auth/login) and enter the admin credentials from step 3. The admin workspace should open.

## 5. Load demo data and verify the app

Wait for the API to finish its first startup. For installed MySQL, open [demo-data.sql](demo-data.sql) in Workbench, select `ems_db` as the default schema, and execute the entire file. For Docker, open a third terminal at the repository root and run the following. Compose reads both password variables when it loads its configuration.

```powershell
$env:MYSQL_ROOT_PASSWORD = Read-Host 'Docker MySQL root password' -MaskInput
$env:MYSQL_PASSWORD = Read-Host 'Docker ems_user password' -MaskInput
Get-Content -Raw -Encoding utf8 .\demo-data.sql |
    docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql --default-character-set=utf8mb4 -uems_user ems_db'
```

The seed adds three fictional employees, four salary revisions, and four payslips. Running it again skips existing demo records.

| Action | Expected result |
|---|---|
| Search the employee directory for Maya Rao and open Payroll | October 2026 shows ₹50,000 and November shows ₹55,000 |
| Create a manager under User accounts and sign in in a private window | The manager workspace opens |
| In the admin window, open Audit logs and Login logs | The account creation and sign-in activity appear in their respective logs |
| Call `GET /api/auth/me` from Swagger without a bearer token | The API returns HTTP 401 |

## 6. Run the tests before making changes

Use a dedicated test database because the integration tests write employees, payroll records, users, and logs. For installed MySQL, open Workbench. For Docker, use the third terminal from step 5 and run `docker compose exec mysql mysql -uroot -p` to open a MySQL prompt. Create the test schema.

```sql
CREATE DATABASE IF NOT EXISTS ems_test
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

For Docker, also run the following in that prompt, then type `exit` to return to PowerShell.

```sql
GRANT ALL PRIVILEGES ON ems_test.* TO 'ems_user'@'%';
```

In a separate PowerShell terminal at the repository root, configure the test run. Use port `3306` for installed MySQL or `3307` for Docker. For Docker, the database username is `ems_user`.

```powershell
$dbPort = Read-Host 'MySQL port'
$env:DB_URL = "jdbc:mysql://localhost:$dbPort/ems_test"
$env:DB_USER = Read-Host 'MySQL username with access to ems_test'
$env:DB_PASS = Read-Host 'MySQL password' -MaskInput
$env:EMS_PHASE3_TEST_DB_URL = $env:DB_URL
$env:EMS_PHASE3_TEST_UPLOAD_DIR = Join-Path $env:TEMP "ems-test-uploads-$([guid]::NewGuid())"
$env:ADMIN_USERNAME = 'testadmin'
$env:ADMIN_PASSWORD = Read-Host 'PeopleOps admin password for the test schema' -MaskInput
$env:JWT_SECRET = [Convert]::ToBase64String(
    [System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32)
)

Push-Location .\api\ems
.\mvnw.cmd test
Pop-Location
Push-Location .\ui
npm.cmd run lint
npm.cmd run build
Pop-Location
```

The verified baseline is 10 backend tests with zero failures, errors, or skips. Both test environment variables above are needed for full integration coverage. Reuse the test admin password on later runs against the same schema. The frontend checks verify formatting and compile the production build.

## 7. Find the code for a change

| Change | Start here |
|---|---|
| Role-specific screens | [Admin routes](ui/src/routes/admin), [manager routes](ui/src/routes/manager), or [sign-in](ui/src/routes/auth/login) |
| Shared UI and API calls | [SvelteKit library](ui/src/lib) |
| Request handling and validation | [Controllers](api/ems/src/main/java/com/dj/ems/controller) and [DTOs](api/ems/src/main/java/com/dj/ems/dto) |
| Employee or payroll business rules | [Services](api/ems/src/main/java/com/dj/ems/service) |
| Authentication and permissions | [Security](api/ems/src/main/java/com/dj/ems/security) |
| Database structure | Add the next versioned [Flyway migration](api/ems/src/main/resources/db/migration) so existing databases receive the change |
| Regression tests | [Backend tests](api/ems/src/test) |

For a first contribution, follow an existing feature end to end. For example, trace the employee status filter from the directory screen to the API, then test a new filter with both a matching employee and an empty result.

## Restarting and troubleshooting

| Symptom or task | What to do |
|---|---|
| Stop or restart the app | Press Ctrl+C in each application terminal. Rerun the API and UI start commands in those terminals. A new terminal needs its environment variables set again |
| Stop Docker MySQL | From the repository root with both Compose password variables set, run `docker compose down`. Restart it with `docker compose up -d --wait mysql` |
| Database connection fails | Check that MySQL is running, the schema exists, and the credentials and port match the setup from step 2 |
| Existing admin cannot sign in | Use the password originally set for that database. The startup seeder only creates the first admin |
| UI opens but API requests fail | Check Swagger on port 8080 and the origin printed by Vite. For custom ports, set `UI_ORIGIN` on the API and `VITE_EMS_API_URL` on the frontend before starting them |
| Existing sessions expire after an API restart | Reuse the same private JWT signing key across restarts to preserve otherwise valid tokens |
| Windows cannot replace the packaged JAR | Stop the API process using that JAR before running the package command again |
