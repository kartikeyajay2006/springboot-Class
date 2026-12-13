# Local setup

This is the Group B starter package: `com.devconnect.DevConnect`. The application uses PostgreSQL; H2 is included only for automated tests.

## Requirements

- Java 17 or newer. The verified build used JDK 21 and targets Java 17.
- PostgreSQL and its `psql` client.
- Git. The Maven Wrapper downloads Maven and dependencies on first use.
- Python 3.10+ only if running the optional automated HTTP/restart checklist.

## 1. Clone and create the database

```bash
git clone https://github.com/kartikeyajay2006/springboot-Class.git
cd springboot-Class
java -version
psql -h localhost -U postgres
```

The clone gives you the completed source. `java -version` checks which JDK the terminal uses. The last command opens a PostgreSQL administrator session; use your own administrator account if it is not `postgres`.

Inside `psql`, run:

```sql
CREATE ROLE devconnect_b LOGIN;
\password devconnect_b
CREATE DATABASE "devconnectB" OWNER devconnect_b;
\q
```

The password prompt keeps the password out of the SQL command. Quoting `devconnectB` preserves the uppercase `B`. If the role or database already exists, use it instead of creating it again.

## 2. Set connection details

For Bash on Linux/macOS:

```bash
export DB_URL='jdbc:postgresql://localhost:5432/devconnectB'
export DB_USERNAME='devconnect_b'
read -rsp 'Database password: ' DB_PASSWORD
export DB_PASSWORD
printf '\n'
```

Enter the password from step 1. These settings apply to the current terminal and child processes. The project does not automatically load `.env` files.

For Windows PowerShell:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/devconnectB'
$env:DB_USERNAME = 'devconnect_b'
$dbSecret = Read-Host 'Database password' -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $dbSecret).Password
```

Both prompts hide the password. Keep the configured terminal open when starting the application.

| Variable | Default / purpose |
| :--- | :--- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/devconnectB` |
| `DB_USERNAME` | `devconnect_b` |
| `DB_PASSWORD` | Required; no password is checked into the repository |
| `PORT` | `8080` |

The standard `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` overrides also work.

## 3. Build and run

```bash
bash ./mvnw clean verify
bash ./mvnw spring-boot:run
```

The first command runs the 18 automated tests against a separate in-memory H2 database and builds the executable jar. It does not need a local PostgreSQL connection. The second starts the actual application against PostgreSQL using the environment configured above.

Windows equivalents:

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

In another terminal, check startup:

```bash
curl -i http://localhost:8080/health
curl -i http://localhost:8080/api/v1/status
```

Both should return `200`. The health body is `Devconnect backend is LIVE and HEALTHY!!!`. Hibernate creates/updates the local schema with `ddl-auto=update`; application restarts preserve the records.

## 4. Add the skill catalog

After the first successful start, run:

```bash
psql -h localhost -U devconnect_b -d devconnectB -f docs/sample-skills.sql
```

This inserts Java, SQL and Spring Boot without duplicating existing names, then displays their IDs. Use the displayed IDs in requests; they are not necessarily `1`, `2` and `3` in an existing database. Skills are catalog records referenced by ID, so a separate skill-management API is outside this lab.

## 5. Review the APIs

Import [`DevConnect-Lab01.postman_collection.json`](DevConnect-Lab01.postman_collection.json) into Postman. Set `baseUrl`, `javaSkillId` and `sqlSkillId`. Run the Developer folder, then the Project folder. Request scripts save the generated developer/project IDs automatically. A fresh run ID avoids collisions when repeating the collection.

Stop and restart the application before running the last, manual restart folder. For a fully automated process restart check, use the script below instead.

```bash
python3 scripts/verify_api.py --skill-id 1 --skill-id 2
```

Replace the IDs with your Java/SQL catalog IDs. Run this from the configured terminal after building the jar. It starts its own application on `127.0.0.1:18081`, creates sample profiles/projects, performs the checks, stops that process, starts it again and verifies the saved data. It leaves its sample records in the lab database and writes a JSON report to the temporary directory. `--port` and `--output` can change the port and report location.

## Optional: run the same automated tests on PostgreSQL

Create a **separate test database**, for example `devconnect_test`, owned by `devconnect_b`. These tests use `create-drop` and recreate that database's application tables; do not point them at the normal lab database.

```bash
TEST_DATABASE_URL='jdbc:postgresql://localhost:5432/devconnect_test' \
TEST_DATABASE_USERNAME='devconnect_b' \
TEST_DATABASE_PASSWORD="$DB_PASSWORD" \
TEST_DATABASE_DRIVER='org.postgresql.Driver' \
bash ./mvnw clean verify
```

These overrides affect this Maven invocation only. Without them, tests use H2. The application itself continues to use PostgreSQL.
