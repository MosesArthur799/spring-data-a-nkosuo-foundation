# Nkosuo Foundation: Persistence Layer

The Spring Data JPA persistence layer (Spring Boot 4.1, JDK 21) for a charity's donors and donations. The team's tests passed, but staging misbehaved: the dashboard was slow, a failed import left money behind, and its audit record could not be trusted. This change finds out why, fixes it, and adds an **import history page**.

> **Diagnosis first:** [DIAGNOSIS.md](DIAGNOSIS.md) was written and committed before any code was changed. This README describes what was fixed, how to check it, and why it was designed this way.

## 1. Deliverables map

| # | Brief deliverable | Where it is |
|---|---|---|
| 1 | Written diagnosis, committed before the fixes | [DIAGNOSIS.md](DIAGNOSIS.md); ranked by risk in section 2 |
| 2 | Corrected persistence layer | `src/main`; sections 3 and 4 |
| 3 | Dashboard figures cached in Redis | `CacheConfig`, `DashboardService`, `ImportService`; section 5 |
| 4 | Query-log evidence, before and after | `evidence/`; section 7 |
| 5 | Test that the import rolls back and the audit record survives | `ImportRollbackTest`; section 8 |
| 6 | Design rationale: transactions, cache, donor messages, recurring donations | Sections 5 and 6 |
| 7 | One improvement | Import history page; section 9 |

## 2. What was wrong, ranked by risk

| Risk | Problem | Why the team's tests passed | Before | After |
|---|---|---|---|---|
| 1 | A failed import left money behind | They never import a rejected row | 481 donations | 480 donations |
| 2 | The audit record did not say the import failed | They never read it | `STARTED` | Kept, marked `FAILED` |
| 3 | The donor search allowed SQL injection and returned private details | They never search | Typed SQL finds every donor | Typed SQL finds nobody |
| 4 | The dashboard queried once per donor | They never count queries | 121 queries | 1 query |
| 5 | The donor list had no paging and queried once per donor | They never open it | 120 donors, 121 queries | 20 donors, 2 queries |
| 6 | Open-in-view hid the lazy loading in the donor list | They never open a page | On | Off |

Money and the audit come first, because a charity's totals must be right for the auditors. The slow pages are annoying, but they never change the money. The seventh problem in the diagnosis is the weak tests: there were 2, now there are 44.

**Why the audit record vanished.** The starter kept the audit record and the donations in one transaction, so they shared one fate. Which fate depended on the kind of error:

| The bad row | Exception in the starter | What Spring did | Donations before it | Audit record |
|---|---|---|---|---|
| Repeated reference | `ImportException` (checked) | Committed | Stayed | Stayed, as `STARTED` |
| Unknown donor | `IllegalArgumentException` (unchecked) | Rolled back | Removed | **Vanished** |

The staging script only tries a repeated reference, so the diagnosis did not see the record vanish. An import with an unknown donor shows it. Now the record has its own transaction, so it stays in both cases.

## 3. Project structure

New files are marked ★; changed starter files are marked ✎. Files where only the layout changed are not marked.

```
src/
├── main/
│   ├── java/com/nkosuo/foundation/
│   │   ├── bootstrap/
│   │   │   ├── DataSeeder.java                 ✎ (exact amounts)
│   │   │   └── StagingSimulation.java          ✎ (uses the logger)
│   │   ├── config/
│   │   │   ├── AuditingConfig.java             ★
│   │   │   ├── CacheConfig.java                ★
│   │   │   └── ImportProperties.java           ★
│   │   ├── controller/
│   │   │   ├── DashboardController.java
│   │   │   ├── DonorController.java            ✎ (one page at a time)
│   │   │   └── ImportHistoryController.java    ★
│   │   ├── dto/
│   │   │   ├── DonorTotal.java                 ★
│   │   │   ├── DonorView.java
│   │   │   ├── ImportRow.java                  ✎ (exact amounts)
│   │   │   ├── ImportRun.java                  ★
│   │   │   └── ImportView.java                 ★
│   │   ├── exception/
│   │   │   └── ImportException.java            ✎ (keeps the cause)
│   │   ├── model/
│   │   │   ├── Donation.java                   ✎ (unique reference, exact amount, who recorded it)
│   │   │   ├── Donor.java
│   │   │   └── ImportAudit.java                ✎ (status, failure reason, who ran it)
│   │   ├── repository/
│   │   │   ├── DonationRepository.java
│   │   │   ├── DonorRepository.java            ✎ (three queries added)
│   │   │   └── ImportAuditRepository.java
│   │   ├── service/
│   │   │   ├── DashboardService.java           ✎ (one query, cached)
│   │   │   ├── DonationBatchService.java       ★
│   │   │   ├── DonorService.java               ★
│   │   │   ├── ImportAuditService.java         ★
│   │   │   ├── ImportHistoryService.java       ★
│   │   │   ├── ImportService.java              ✎ (audit and donations split, clears the cache)
│   │   │   ├── PageSettings.java               ★
│   │   │   └── SearchService.java              ✎ (bound parameter, no email or notes)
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
    │   ├── ImportPropertiesTest.java           ★
    │   ├── ImportRollbackTest.java             ★
    │   ├── ImportRulesTest.java                ★
    │   ├── ImportServiceTest.java              ★
    │   ├── OpenInViewTest.java                 ★
    │   └── PersistenceTests.java
    └── resources/config/
        └── application.properties              ★
```

## 4. How it works

**Endpoints**

| Method | Path | What it does |
|---|---|---|
| GET | `/api/dashboard` | One line per donor, with the number of donations and the total |
| GET | `/api/donors?page=0` | 20 donors per page, sorted by id |
| GET | `/api/imports?page=0` | 20 imports per page, newest first, with who ran it and the reason if it failed |

Pages start from 0, and a negative page gets a 400. `/api/donors` used to return a plain list. It now returns `content` (the donors) and `page` (size, page number and totals).

**The path of an import**

1. `ImportService` asks `ImportAuditService` to save a record with the status `STARTED` and who ran it, in its own transaction.
2. `DonationBatchService` saves every donation in one transaction. A repeated reference, an unknown donor, a missing reference or a bad amount throws `ImportException`, and the whole batch rolls back.
3. **If it failed**, the record is marked `FAILED` with the reason, a line is logged, and the error is passed on.
4. **If it worked**, the record is marked `SUCCEEDED` in the same transaction as the donations. Then the dashboard cache is cleared.

## 5. Key decisions and why

| Problem | Decision |
|---|---|
| A failed import rolled back the audit record too | Two transactions. The audit uses `REQUIRES_NEW`, so it stays when the donations roll back. |
| A method that calls another method in its own class skips Spring's proxy, so no new transaction opens | Two classes, `ImportAuditService` and `DonationBatchService`, called from `ImportService`. |
| `ImportException` is a checked exception, and by default Spring commits when one is thrown | `rollbackFor = ImportException.class` on `DonationBatchService.saveAll`. |
| The money and the word `SUCCEEDED` must never disagree | `recordSuccess` joins the donations' transaction (`MANDATORY`), so both are saved or neither is. |
| The foundation must be able to say who recorded a donation | Spring Data fills in `@CreatedBy` on every import and donation. There is no login yet, so it is the account that runs the app, or the name given with `--imports.run-by`. The app does not start if that name is blank. |
| `double` cannot hold every amount exactly | `BigDecimal`, with 2 decimals in the database. An amount that is missing, 0, negative or has more than 2 decimals is refused. |
| Two imports can check the same reference at the same moment, and both find nothing | A unique rule in the database, because every save goes through it. The check in Java stays, and the import that loses the race gets the same clear message. |
| The dashboard is read on every refresh, but changes only after an import | One grouped query, cached in Redis and cleared after a successful import. |
| Redis can go down | The error is logged and the database answers instead. A good import is not reported as failed just because the cache could not be cleared. |
| Spring sends a cache clear without waiting for the answer | `immediateWrites()`, so a failed clear is noticed and logged. |
| The donor list needed open-in-view | `DonorService` loads everything inside its transaction, so open-in-view could be turned off. |

**How old can the dashboard figures be?**

The dashboard figures are kept in Redis. After a successful import the cache is cleared, so the next person who opens the dashboard gets new figures. A failed import does not clear it, because no donation was saved.

If something goes wrong, the figures can be old for **at most 10 minutes**. This can happen when:

- Redis was down when the import tried to clear the cache
- someone changed the database directly, without using the import
- the app stopped after the donations were saved but before the cache was cleared
- someone opened the dashboard at the very moment an import was finishing, and the old figures were saved just after the cache was cleared. Clearing the cache before the import as well would not help: more people would then read the old figures from the database while the import runs, and save them again

After 10 minutes Redis removes the figures by itself. If Redis is down, the dashboard still works and reads from the database, and a warning is logged.

## 6. Donor messages and monthly giving

These are recommendations. They are not built in this project.

**Where to keep the donors' messages.** I recommend keeping them in the same SQL database, in their own `donor_message` table. Each row links to a donor. The text goes in a normal column, and the parts that change from message to message go in a JSON column.

- **They belong together.** Each message belongs to a donor, so one query can join them.
- **They are saved together.** A donation and its message can go in one transaction, so we never keep one without the other.
- **There is less to look after.** A small team has one database to back up, secure and repair.

I also considered MongoDB. It is good when records have many different shapes and do not need to be joined to anything. Here the messages do need their donor, so a second database would add work without solving a problem we have. I would think again if the messages grew into the millions, or if staff needed powerful search inside the text.

**Monthly giving.** A promise to give is not a donation, because the money has not arrived yet. If a donor promises 50 a month for a year and we save that as donations, the dashboard shows 600 when the charity may have nothing.

So I recommend a new `giving_promise` table with the donor, the amount, the day of the month, and the start and end dates. When a payment really arrives, it is saved as a normal donation that links to its promise. The dashboard and the donor list keep working without any change.

Each payment gets its own reference, such as `PROMISE-12-2027-02`. If the monthly job runs twice, the unique rule refuses the second one.

- **A payment fails:** no donation is saved, so the totals stay right. The promise keeps the date and the reason, so staff can follow up.
- **A donor pauses or stops:** the promise gets a status, `ACTIVE`, `PAUSED` or `ENDED`, and the job only collects active ones.
- **A donor changes the amount:** the old promise ends and a new one starts, so the history stays true.

## 7. Evidence

Each fix has a log of its test failing before the change, and a log of the tests passing after it, in `evidence/`.

| Fix | Before | After |
|---|---|---|
| Import rolls back | `import-before.log` | `import-after.log` |
| Audit record survives | `audit-before.log` | `audit-after.log` |
| Dashboard in one query | `dashboard-before.log` | `dashboard-after.log` |
| Donor list in pages | `donor-list-before.log` | `donor-list-after.log` |
| Open-in-view off | `open-in-view-before.log` | `open-in-view-after.log` |
| Safe donor search | `search-before.log` | `search-after.log` |
| Dashboard cache | `cache-before.log` | `cache-after.log` |
| Redis outage | `cache-outage-before.log` | `cache-outage-after.log` |
| No repeated donation | `reference-before.log` | `reference-after.log` |
| Import history page | `import-history-before.log` | `import-history-after.log` |
| Reason for a failure | `failure-reason-before.log` | `failure-reason-after.log` |

**One dashboard refresh, before (121 queries).** The first query ran once, and the second ran once for each of the 120 donors:

```sql
select ... from donor d1_0
select ... from donations d1_0 where d1_0.donor_id=?
```

**After (1 query):**

```sql
select d1_0.name, count(d2_0.id), coalesce(sum(d2_0.amount), 0.00)
from donor d1_0
left join donations d2_0 on d1_0.id=d2_0.donor_id
group by d1_0.id, d1_0.name
order by d1_0.id
```

- The latest fixes (who ran an import, exact amounts, the clash between two imports, and saving the success with the money) are proved by `ImportRulesTest` and `ImportHistoryTest`. They have no separate before logs; `final-test-run.log` shows them passing.
- `before-staging.log`, `donor-list.log` and `view-off.log` are the logs used in the diagnosis.
- `redis-check.log` and `redis-keys.log` come from the app running with a real Redis: two dashboard reads, one query, and the key with its seconds left.
- Every query is printed twice in the logs, so 2 matching lines mean 1 query.

## 8. Tests

**Results:** the last Maven run (JDK 27, 2027-01-01) recorded **44 tests, 0 failures, 0 errors, 0 skipped**. The log is `evidence/final-test-run.log`.

| Test class | Tests | What it proves |
|---|---|---|
| `PersistenceTests` | 2 | The team's original tests, unchanged |
| `ImportRollbackTest` | 2 | A failed import leaves no donations behind, and its audit record stays as `FAILED` |
| `DashboardQueryTest` | 2 | The totals are right, and they come from one query |
| `DonorListTest` | 4 | 20 donors and 2 queries; page 1 starts at donor 21; a negative page gets a 400 |
| `OpenInViewTest` | 1 | Open-in-view is off |
| `DonorSearchTest` | 3 | A name finds its donors; typed SQL finds nobody; no email or notes in the results |
| `DashboardCacheTest` | 3 | The second read makes no query; a successful import shows on the next read; the figures can be stored in Redis and read back |
| `CacheOutageTest` | 3 | With Redis down: the dashboard answers, a saved import is not reported as failed, and a new import still shows, with the failed clear logged |
| `DonationReferenceTest` | 1 | The database refuses a repeated reference |
| `ImportRulesTest` | 12 | A clean import saves every row; bad amounts and rows with no reference are refused; cents are exact; a donation says who recorded it; two imports that clash get a clear message; no money is saved without its success record |
| `ImportServiceTest` | 1 | If the audit fails as well, the first error is still the one reported |
| `ImportPropertiesTest` | 4 | The app does not start with a blank or very long name for "who ran it" |
| `ImportHistoryTest` | 6 | Newest first; who ran the import; a failed import is listed; the reason for a repeated donation, an unknown donor and an unexpected error |

**Test note**

- The tests do not need Docker. `DashboardCacheTest` uses a cache in memory, and `CacheOutageTest` points at a port where nothing is listening.
- `CacheOutageTest`, `ImportHistoryTest` and `ImportRulesTest` log warnings and one error on purpose; they are not failures.

## 9. The improvement: import history page

`GET /api/imports` shows every import, newest first, with its batch, number of rows, status, time, who ran it and the reason if it failed.

- If the problem is one we expect, such as a repeated donation, an unknown donor, a missing reference or a bad amount, staff see the exact reason.
- For anything else they see a plain sentence, and the details go in the log. A technical message could show details of the database.

**Why:** staff could not see whether an import had failed, or why, unless someone opened the database. Now they read the reason, fix the file and import it again, before the auditors find the gap.

## 10. Requirements and commands

Needs JDK 21 or later and Maven. Docker is needed only for Redis. The same commands work in Git Bash and PowerShell.

```bash
mvn test                    # runs all 44 tests
docker compose up -d        # starts Redis
mvn spring-boot:run         # starts the app on http://localhost:8080
```

To see a failed import on the history page, start the app with the staging profile instead:

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=staging"
```

To use another H2 database or Redis server, set these environment variables. Another kind of database, such as PostgreSQL, also needs its driver in `pom.xml`. If they are not set, the app uses the in-memory database and a local Redis.

| Variable | Default |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | In-memory H2, `sa`, empty |
| `REDIS_HOST`, `REDIS_PORT` | `localhost`, `6379` |

If port 8080 is busy, add `"-Dspring-boot.run.jvmArguments=-Dserver.port=8081"`.

## 11. Known limits

- **No login:** "who ran it" is the account that runs the app, not a person who signed in. Whoever starts the app can also type another name, and anyone who can reach the app can open its pages. When a login is added, only `AuditingConfig` has to change.
- **The unique rule needs clean data:** a real database that already has repeated references must be cleaned first.
- **The dashboard returns lines of text**, because the team's own test relies on it. Separate fields would be easier for a website to use.
- **No coverage report:** the tests cover each fix, but the coverage percentage has not been measured.
- **No page calls the donor search yet.** It was made safe before anyone connects it.
- **In memory:** the H2 database is empty again after a restart, and is filled with sample donors.
