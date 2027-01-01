# Nkosuo Foundation: Persistence Layer

The persistence layer for a charity's donors and donations, built with Spring Data JPA on
Spring Boot 4.1. The team's tests passed, but staging misbehaved: the dashboard was slow, a failed
import left money behind, and its audit record could not be trusted.

[DIAGNOSIS.md](DIAGNOSIS.md) was written before any code was changed. This file explains what I
fixed, how to check it, and why I designed it this way.

## What was wrong, ranked by risk

| Risk | Problem | Why the team's tests passed | Before | After |
|---|---|---|---|---|
| 1 | A failed import left money behind | They never import a rejected row | 481 donations | 480 donations |
| 2 | The audit record did not say that the import failed | They never read it | `STARTED` | Kept, marked `FAILED` |
| 3 | The donor search allowed SQL injection and returned private details | They never search | Finds every donor | Finds nobody |
| 4 | The dashboard queried once per donor | They never count queries | 121 queries | 1 query |
| 5 | The donor list had no paging and queried once per donor | They never open it | 120 donors, 121 queries | 20 donors, 2 queries |
| 6 | Open-in-view hid the lazy loading in the donor list | They never open a page | On | Off |

Money and the audit come first, because a charity's totals must be right for the auditors. Slow
pages are annoying, but they never change the money.

The seventh problem in the diagnosis is the weak tests. There were 2 tests, and now there are 25.
The team's 2 tests are unchanged.

## Running it

Needs JDK 21 or later and Maven. Docker is needed only for Redis.

Git Bash:

```bash
mvn test
docker compose up -d
mvn spring-boot:run
mvn spring-boot:run "-Dspring-boot.run.profiles=staging"
```

PowerShell:

```powershell
mvn test
docker compose up -d
mvn spring-boot:run
mvn spring-boot:run "-Dspring-boot.run.profiles=staging"
```

Choose one of the two `spring-boot:run` lines. The `staging` profile also runs one import that
fails, so the import history has something to show. The tests do not need Docker.

If port 8080 is busy, add `"-Dspring-boot.run.jvmArguments=-Dserver.port=8081"`.

| Endpoint | What it returns |
|---|---|
| `GET /api/dashboard` | One line for each donor, with their number of donations and total |
| `GET /api/donors?page=0` | 20 donors on each page, sorted by id |
| `GET /api/imports?page=0` | 20 imports on each page, newest first, with the reason if one failed |

Pages start from 0, and a negative page is refused with 400. `/api/donors` used to return a plain
list. It now returns `content` (the donors) and `page` (the size, the page number and the totals).

## Evidence

Each fix has a log of the test failing before the change, and a log of the full test run passing
after it. They are all in the `evidence` folder.

| Fix | Test | Before | After |
|---|---|---|---|
| Failed import rolls back | `ImportRollbackTest` | `import-before.log` | `import-after.log` |
| Audit record survives | `ImportRollbackTest` | `audit-before.log` | `audit-after.log` |
| Dashboard in one query | `DashboardQueryTest` | `dashboard-before.log` | `dashboard-after.log` |
| Donor list in pages | `DonorListTest` | `donor-list-before.log` | `donor-list-after.log` |
| Open-in-view off | `OpenInViewTest` | `open-in-view-before.log` | `open-in-view-after.log` |
| Safe donor search | `DonorSearchTest` | `search-before.log` | `search-after.log` |
| Dashboard cache | `DashboardCacheTest` | `cache-before.log` | `cache-after.log` |
| Redis outage | `CacheOutageTest` | `cache-outage-before.log` | `cache-outage-after.log` |
| No repeated donation | `DonationReferenceTest` | `reference-before.log` | `reference-after.log` |
| Import history page | `ImportHistoryTest` | `import-history-before.log` | `import-history-after.log` |
| Reason for a failure | `ImportHistoryTest` | `failure-reason-before.log` | `failure-reason-after.log` |

`import-after.log` is the one exception: it has only the import test, not the full run.

The cache tests do not use a real Redis. `redis-check.log` and `redis-keys.log` come from running
the app with Redis: two dashboard reads, one query, and the key with its seconds left.

The logs named in the diagnosis are `before-staging.log`, `donor-list.log` and `view-off.log`.
Every query is printed twice in the logs, so 2 matching lines mean 1 query.

## Design decisions

### Transaction boundaries

The donations and the audit record are saved in two separate transactions. If they shared one, a
failed import would roll back the audit record as well, and nobody would know the import was tried.

They are also in two separate classes. Spring opens a transaction through a proxy, and a method
that calls another method in its own class skips that proxy. So `ImportService` calls
`ImportAuditService` for the record and `DonationBatchService` for the donations.

`ImportService` has no transaction of its own. It marks the import as succeeded only after the
donations are committed.

`ImportException` is a checked exception, and by default Spring commits when one is thrown. That is
why `DonationBatchService` uses `rollbackFor`.

### How fresh is the dashboard?

The dashboard figures are kept in Redis. After a successful import the cache is cleared, so the next
person who opens the dashboard gets new figures. A failed import does not clear it, because no
donation was saved.

If something goes wrong, the figures can be old for **at most 10 minutes**. This can happen when:

- Redis was down when the import tried to clear the cache
- someone changed the database directly, without using the import
- someone opened the dashboard at the very moment an import was finishing, and the old figures were
  saved just after the cache was cleared

After 10 minutes Redis removes the figures by itself. If Redis is down, the dashboard still works
and reads from the database, and a warning is logged.

### The same donation twice

The import checks whether a reference is already there, which gives staff a clear message. But two
imports can check at the same moment and both find nothing. So the database also has a unique rule
on the reference, because every save goes through it.

### Where to keep the donors' messages

I recommend keeping them in the same SQL database, in their own `donor_message` table. Each row
links to a donor. The text goes in a normal column, and the parts that change from message to
message go in a JSON column.

- **They belong together.** Each message belongs to a donor, so one query can join them.
- **They are saved together.** A donation and its message can go in one transaction, so we never
  keep one without the other.
- **There is less to look after.** A small team has one database to back up, secure and repair.

I also considered MongoDB. It is good when records have many different shapes and do not need to be
joined to anything. Here the messages do need their donor, so a second database would add work
without solving a problem we have. I would think again if the messages grew into the millions, or if
staff needed powerful search inside the text.

This is a recommendation. It is not built in this project.

### Monthly giving

A promise to give is not a donation, because the money has not arrived yet. If a donor promises 50 a
month for a year and we save that as donations, the dashboard shows 600 when the charity may have
nothing.

So I recommend a new `giving_promise` table with the donor, the amount, the day of the month, and
the start and end dates. When a payment really arrives, it is saved as a normal donation that links
to its promise. The dashboard and the donor list keep working without any change.

Each payment gets its own reference, such as `PROMISE-12-2027-02`. If the monthly job runs twice,
the unique rule refuses the second one.

This is a recommendation. It is not built in this project.

## Beyond the brief: the import history page

Staff could not see whether an import had failed, or why. Someone had to open the database. Now they
can open `/api/imports`, read the reason, fix the file and import it again. That saves time, and it
means a failed import is noticed before the auditors find it.

If the problem is one we expect, such as a repeated donation or an unknown donor, staff see the exact
reason. For anything else they see a plain sentence and the details go in the log, because a
technical message could show details of the database.

## Known limits

- The app has no login, so the import history cannot show who ran an import, and anyone who can
  reach the app can open its pages.
- Amounts are stored as `double`, as in the starter. Exact decimals would be safer for money.
- A real database that already has repeated references must be cleaned before the unique rule can be
  added.
- No page calls the donor search yet. I made it safe before anyone connects it.

## Project files: what I added and changed

- ★ a file I added
- ✎ a file I changed, with what changed
- no mark: the starter's file, left as it was

```text
src/
├── main/
│   ├── java/com/nkosuo/foundation/
│   │   ├── bootstrap/
│   │   │   ├── DataSeeder.java
│   │   │   └── StagingSimulation.java
│   │   ├── config/
│   │   │   └── CacheConfig.java                ★ (turns the cache on, handles a Redis outage)
│   │   ├── controller/
│   │   │   ├── DashboardController.java
│   │   │   ├── DonorController.java            ✎ (returns one page of donors)
│   │   │   └── ImportHistoryController.java    ★
│   │   ├── dto/
│   │   │   ├── DonorTotal.java                 ★
│   │   │   ├── DonorView.java
│   │   │   ├── ImportRow.java
│   │   │   └── ImportView.java                 ★
│   │   ├── exception/
│   │   │   └── ImportException.java
│   │   ├── model/
│   │   │   ├── Donation.java                   ✎ (unique rule on the reference)
│   │   │   ├── Donor.java
│   │   │   └── ImportAudit.java                ✎ (always begins as STARTED, keeps the failure reason)
│   │   ├── repository/
│   │   │   ├── DonationRepository.java
│   │   │   ├── DonorRepository.java            ✎ (queries for the totals, the pages and the search)
│   │   │   └── ImportAuditRepository.java
│   │   ├── service/
│   │   │   ├── DashboardService.java           ✎ (one query, through the cache)
│   │   │   ├── DonationBatchService.java       ★ (saves every donation in an import, or none)
│   │   │   ├── DonorService.java               ★
│   │   │   ├── ImportAuditService.java         ★ (saves the audit record in its own transaction)
│   │   │   ├── ImportHistoryService.java       ★
│   │   │   ├── ImportService.java              ✎ (runs the steps in order, clears the cache)
│   │   │   └── SearchService.java              ✎ (safe parameter, no private details)
│   │   └── DonationsApplication.java
│   └── resources/
│       └── application.properties              ✎ (open-in-view off, Redis cache)
└── test/
    ├── java/com/nkosuo/foundation/
    │   ├── CacheOutageTest.java                ★
    │   ├── DashboardCacheTest.java             ★
    │   ├── DashboardQueryTest.java             ★
    │   ├── DonationReferenceTest.java          ★
    │   ├── DonorListTest.java                  ★
    │   ├── DonorSearchTest.java                ★
    │   ├── ImportHistoryTest.java              ★
    │   ├── ImportRollbackTest.java             ★
    │   ├── OpenInViewTest.java                 ★
    │   └── PersistenceTests.java
    └── resources/config/
        └── application.properties              ★ (runs the other tests without a cache)
```

Outside `src`, I added `DIAGNOSIS.md` and the `evidence` folder, and rewrote this README. `pom.xml`,
`docker-compose.yml` and `.gitignore` are unchanged.
