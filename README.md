# ClientHub

ClientHub is a service management app for an IT services company. A client reports a problem, the right engineer takes it, the deadline counts only working hours, the engineer logs time, a manager approves it, and an invoice bills it exactly once.

Java 21, Spring Framework 7 (without Spring Boot), Spring Security 7, Hibernate 7, JSP with JSTL, MySQL 8.4, Flyway, Tomcat 11.

![Dashboard](docs/screenshots/dashboard.png)

![Ticket](docs/screenshots/ticket.png)

![Ticket board](docs/screenshots/board.png)

![Invoice](docs/screenshots/invoice.png)

## What each role can do

| Role | Pages |
|---|---|
| Client | Open tickets, reply, close or reopen resolved tickets, see own issued and paid invoices, download the PDF |
| Engineer | See and claim tickets, reply, write internal notes, log and submit time, see own projects |
| Manager | Dashboard, assign or auto-assign tickets, projects, approve time, create, issue and void invoices |
| Admin | Users, clients, contracts, calendars, skills and categories |

## Run it on Windows

Install these once: [JDK 21](https://adoptium.net/temurin/releases/?version=21) and [Docker Desktop](https://www.docker.com/products/docker-desktop/). You don't need to install Maven, because `mvnw.cmd` in this folder downloads it. Check the tools in PowerShell:

```powershell
java -version
docker --version
```

### With Docker (easiest)

Start Docker Desktop, then run this in the project folder:

```powershell
.\start.cmd
```

It starts MySQL, builds the app and starts Tomcat 11. Open http://localhost:8080. The first start downloads Maven, Tomcat and the libraries, so it takes a few minutes. Stop the app with `Ctrl+C`.

The same in single steps:

```powershell
docker compose up -d --wait
.\mvnw.cmd package cargo:run
```

To run the app itself in Docker too, use `docker compose --profile app up --build`. Java is not needed for this.

### Without Docker

Install MySQL 8.4, open its command line as root, and run:

```sql
CREATE DATABASE clienthub;
CREATE USER 'clienthub'@'localhost' IDENTIFIED BY 'clienthub';
GRANT ALL ON clienthub.* TO 'clienthub'@'localhost';
```

Then run `.\mvnw.cmd package cargo:run`. Set `$env:DB_URL`, `$env:DB_USER` and `$env:DB_PASSWORD` first if your database has other names.

### Common problems

| Problem | Fix |
|---|---|
| Port 8080 is used | `.\mvnw.cmd package cargo:run "-Dserver.port=8090"` |
| Port 3306 is used | `$env:DB_PORT="3307"; docker compose up -d --wait`, then `$env:DB_URL="jdbc:mysql://localhost:3307/clienthub"` and `.\start.cmd` |
| Start again with fresh demo data | `docker compose down -v` deletes the local database, then start it again |

## Demo logins (local only)

The password is `Demo@123` for all of them. The login page has a button for most of them.

| Email | Role |
|---|---|
| manager@clienthub.test | Manager |
| asha@clienthub.test, vikram@clienthub.test, neha@clienthub.test | Engineers |
| priya@saffron.test | Client, Saffron Retail |
| arjun@bluepeak.test | Client, Bluepeak Logistics |
| admin@clienthub.test | Admin |

The Maven run sets `app.seed=true`. The demo data is created only when the database has no users, so a restart never adds it twice.

## Check it yourself

1. Log in as Priya and open a ticket with High priority.
2. Log in as Asha in a private window, claim it, reply, then choose **Wait for client**. The deadline shows **Paused**.
3. Reply as Priya. The ticket goes back to **In progress** and gets a new deadline.
4. As Asha, choose **Log time**, save 20 minutes, submit the week and mark the ticket as resolved.
5. Log in as Rohan (manager), approve the time, then open **Invoices** and create one for Saffron Retail. 20 minutes at ₹1,500 is ₹500.00.
6. Issue it. Now Priya can see it and download the PDF.
7. Change the number in the address of a ticket to one of the other company. Priya gets a "can't find this page" answer with status 404.

## Tests

```powershell
.\mvnw.cmd test      # 75 fast tests, no database
.\mvnw.cmd verify    # all 119 tests, on a real MySQL 8.4
```

`verify` needs Docker. Testcontainers starts its own MySQL and removes it at the end, so your local data is safe. Without Docker, make an empty database as the MySQL root user:

```sql
CREATE DATABASE clienthub_test;
GRANT ALL ON clienthub_test.* TO 'clienthub'@'localhost';
```

Then set these before `verify`:

```powershell
$env:TEST_DB_URL="jdbc:mysql://localhost:3306/clienthub_test"; $env:TEST_DB_USER="clienthub"; $env:TEST_DB_PASSWORD="clienthub"
```

| What is tested | Where |
|---|---|
| Working hours: closing time, nights, weekends, holidays, lunch, 24-hour cover and 4,000 random inputs | `sla/BusinessClockTest` |
| Pause, resume, reopen, missed deadlines and every refused status change | `ticket/TicketTest` |
| 20 engineers claim one ticket at once, internal comments, UTC times | `ticket/TicketIT` |
| One escalation per deadline, five email attempts | `notification/NotificationIT` |
| 1,440 minutes a day when requests arrive together | `timesheet/TimesheetIT` |
| No time on two invoices, void and bill again, totals | `invoice/InvoiceIT` |
| Roles, CSRF, 404 for another company | `web/SecurityIT` |
| Every page in a real Tomcat as each role | `web/PagesIT` |

GitHub Actions runs `mvn verify` on every push.

## Speed

With 100,000 tickets, the ticket list went from 228 ms to 28 ms after one query was changed. The query plans and all numbers are in [docs/PERFORMANCE.md](docs/PERFORMANCE.md).

## Settings

All settings are environment variables. See `src/main/resources/application.properties`.

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | local MySQL | Database |
| `APP_SEED` | false | Demo data. The Maven run turns it on. |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | empty | First administrator, when there are no users and no demo data |
| `ASSIGNMENT_STRATEGY` | least-workload | or `round-robin` |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, `SMTP_FROM` | empty | Without a host, emails are written to the log |

## Database

```mermaid
erDiagram
    CLIENT ||--o{ APP_USER : "has"
    CLIENT ||--o{ CONTRACT : "signs"
    BUSINESS_CALENDAR ||--o{ CONTRACT : "hours for"
    BUSINESS_CALENDAR ||--|{ CALENDAR_HOURS : "opens"
    BUSINESS_CALENDAR ||--o{ CALENDAR_HOLIDAY : "closes"
    CONTRACT ||--o{ SLA_POLICY : "promises"
    CONTRACT ||--o{ TICKET : "covers"
    CONTRACT ||--o{ PROJECT : "pays for"
    SKILL ||--o{ ENGINEER_SKILL : ""
    APP_USER ||--o{ ENGINEER_SKILL : "knows"
    SKILL |o--o{ TICKET_CATEGORY : "needed by"
    TICKET_CATEGORY ||--o{ TICKET : "groups"
    APP_USER |o--o{ TICKET : "works on"
    TICKET ||--o{ TICKET_COMMENT : ""
    TICKET ||--o{ TICKET_EVENT : "history"
    TICKET ||--o{ ESCALATION : "warned by"
    PROJECT ||--o{ PROJECT_MEMBER : ""
    PROJECT ||--o{ MILESTONE : ""
    APP_USER ||--o{ TIME_ENTRY : "logs"
    TICKET |o--o{ TIME_ENTRY : ""
    PROJECT |o--o{ TIME_ENTRY : ""
    CLIENT ||--o{ INVOICE : "pays"
    INVOICE ||--|{ INVOICE_LINE : ""
    TIME_ENTRY |o--o| INVOICE_LINE : "billed once"
```

`outbox_message` stands alone. It holds emails that wait to be sent.

## Where things are

```
src/main/java/com/clienthub
  config         Spring, database, security and demo data
  common, web    shared code, error pages, formatting for JSP
  user, client, contract, sla, assignment
  ticket, notification, project, timesheet, invoice, dashboard
src/main/resources/db/migration   the database, written by hand
src/main/webapp/assets            CSS, JavaScript, icons, fonts
src/main/webapp/WEB-INF/tags      reusable page parts (layout, field, status, deadline)
src/main/webapp/WEB-INF/views     one JSP per page
src/test/java                     *Test are fast, *IT need MySQL
scripts                           adds 100,000 tickets for speed tests
```

More: [how one ticket travels through the code](docs/LEARN.md), [decisions](docs/DECISIONS.md), [interview questions](docs/INTERVIEW.md), [CV points](docs/CV.md), [speed](docs/PERFORMANCE.md), [plan](docs/PLAN.md).

## Put it on GitHub

Create an empty repository on GitHub, then:

```powershell
git init
git add .
git commit -m "ClientHub: tickets, time and invoices"
git branch -M main
git remote add origin https://github.com/YOUR-NAME/clienthub.git
git push -u origin main
```

GitHub Actions then builds the project and runs all tests on every push.

## Known limits

- Round robin assignment remembers its position in memory, so it starts again after a restart.
- Two managers who auto-assign two tickets at the same moment can give an engineer a ninth ticket. The limit of 8 is a guide for sharing work, so it is not locked.
- The search looks for text in the title only.
- The list of logged-in users is in memory, so logging someone out works for one running copy of the app.
- The jobs are written for one running copy of the app. With two copies, an email could be sent twice.
