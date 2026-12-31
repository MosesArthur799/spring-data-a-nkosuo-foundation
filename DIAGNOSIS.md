# Diagnosis: Nkosuo Foundation persistence layer

Written before any code change. The starter was run exactly as received.

The brief mentions campaigns, but the starter has no campaign table, only donors, donations and import audits. I worked with what is there, so "the dashboard" here means the donor dashboard.

## 1. The team's tests

**Command**

```powershell
mvn test
```

**Result**

```text
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

**Why the tests pass while the app fails**

The import test only sends good rows, so the import always succeeds. It never tries a bad row, so it never checks that a failed import leaves the database unchanged.

The dashboard test only checks that something comes back. It never counts the queries, so it can't see the N+1 problem: 121 queries instead of 1.

## 2. The dashboard sends too many queries

**Command**

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=staging" | Tee-Object before-staging.log
```

**Result: one dashboard refresh**

| Query | Times |
|---|---|
| Get all donors | 1 |
| Get the donations of one donor | 120 |
| **Total** | **121** |

This query repeats once for each donor (each one is printed twice in the log, so I counted it once):

```sql
select d1_0.donor_id, d1_0.id, d1_0.amount, d1_0.date, d1_0.reference
from donations d1_0
where d1_0.donor_id=?
```

On my laptop the refresh took under one second, because the database is in memory.

**What went wrong**

The dashboard is slow because of the N+1 problem. One query gets all the donors, then it runs one more query for each donor's donations. For one refresh:

**N + 1 = 120 + 1 = 121 queries**

**Risk to the foundation**

The risk grows with the foundation. With 1,000 donors, one refresh would send 1,000 + 1 = 1,001 queries. Staff would wait longer and longer for the dashboard, and it gets worse with every new donor.

## 3. A failed import leaves money behind

**Command:** the same staging run as above, then I opened `http://localhost:8080/api/dashboard`.

**Result: the log**

```text
import failed: Row REF-1-2 has already been imported
```

**Result: the dashboard afterwards**

| Donor | Before the import | After the failed import |
|---|---|---|
| Adom Trust 1 | 4 donations, total 1000.0 | **5 donations, total 1050.0** |
| The other 119 donors | 4 donations, total 1000.0 | 4 donations, total 1000.0 |

The "before" figures come from the starter's sample data (100 + 200 + 300 + 400).

**What went wrong**

When the import hits a bad row, one that is already in the database, it stops and says it failed. But the rows before it stay saved. So in a file of 20 with a bad fifth row, rows 1 to 4 go in and the rest don't. It should be all or nothing.

`ImportException` extends `Exception`, so it is a checked exception. By default, Spring commits on a checked exception, so the donation saved before the bad row was kept. That is why the 50 stayed.

**Risk to the foundation**

The foundation can't trust the dashboard total, because a failed import can still add some donations. And they can't just correct the list and import it again, because the rows that stayed now count as "already imported", so it fails again. Only fixing the import itself solves it.

## 4. The audit record

**Commands**

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=staging" "-Dspring-boot.run.jvmArguments=-Dserver.port=8081" "-Dspring-boot.run.arguments=--spring.datasource.url=jdbc:h2:file:./target/diag"
 
$h2 = (Get-ChildItem "$HOME\.m2" -Recurse -Filter "h2-2*.jar" | Select-Object -First 1).FullName
java -cp $h2 org.h2.tools.Shell -url jdbc:h2:file:./target/diag -user sa -sql "select count(*) as donors from donor; select * from import_audit"
```

**Result**

```text
DONORS
120
(1 row, 20 ms)
ID | AT                         | BATCH_REF   | ROW_COUNT | STATUS
1  | 2026-12-31 06:03:44.462341 | BATCH-RERUN | 3         | STARTED
(1 row, 1 ms)
```

- The 120 donors show that the app ran fully, so the result can be trusted.
- In this failure the audit record **stayed**. The brief says it vanishes, so this run does not reproduce that.
- The status is still `STARTED`, although the import failed.
- The table has no column for **who** ran the import.

**What went wrong**

The audit record is written when the import starts, but it is never updated. So even when the import fails, the status stays `STARTED`, never `FAILED`. It also doesn't record who ran the import.

The audit record and the donations are saved in one transaction, like two things in one envelope. This time the error kept the whole transaction, so the 50 and the audit record both stayed. After the fix, a failure will roll the transaction back, and the audit record would go with it. So the audit record needs its own transaction. Then the donations are undone, but the record stays and says `FAILED`.

(I have not reproduced a rollback yet. That part comes from reading `ImportService`.)

## 5. The donor list has no paging and the same query problem

**Commands**

```powershell
mvn spring-boot:run "-Dspring-boot.run.jvmArguments=-Dserver.port=8081" "-Dspring-boot.run.arguments=--logging.level.org.hibernate.SQL=DEBUG" | Tee-Object donor-list.log
```

I opened `http://localhost:8081/api/donors` once, stopped the app, then ran:

```powershell
(Select-String -Path donor-list.log -Pattern "d1_0.donor_id=\?").Count
```

**Result**

- The page returned all 120 donors in one response.
- The count was `240`. Each query is printed twice, so that is **120 queries** for donations, plus 1 for the donors: **121**.

**What went wrong**

The donor list has the same N+1 problem as the dashboard. One query gets the donors, then it runs one more query for each donor to count their donations:

**N + 1 = 120 + 1 = 121 queries**

It also sends all 120 donors at once, with no pages. We don't need all the information at once. It should use pagination, so the database sends only one page at a time.

## 6. The open-in-view setting

`application.properties` has `spring.jpa.open-in-view=true`.

**Command**

```powershell
mvn spring-boot:run "-Dspring-boot.run.jvmArguments=-Dserver.port=8081 -Dspring.jpa.open-in-view=false" | Tee-Object view-off.log
```

The setting was switched off for this run only, from the command line. No file was changed.
I opened `http://localhost:8081/api/donors`, stopped the app, then ran:

```powershell
Select-String -Path view-off.log -Pattern "LazyInitializationException" | Select-Object -First 1
```

**Result**

With the setting on, this page lists all 120 donors. With it off, it shows an error page, and the log says:

```text
org.hibernate.LazyInitializationException: Cannot lazily initialize collection of role
'com.nkosuo.foundation.model.Donor.donations' with key '1' (no session)
```

**What went wrong**

The donor page asks for each donor's donations late, while it is building the page. With open-in-view on, the session stays open, so that works. With it off, the session is already closed, and the page fails with "no session". The page should get everything it needs before the session closes.

With open-in-view on, each request can hold its database connection until the whole page is finished. When many people use the app at once, all the connections get used up, and the next person has to wait or gets an error.

(The foundation reported running out of connections. I have not reproduced that with many users.)

## 7. The donor search is unsafe

This comes from reading the code. No page calls it yet, and the brief does not mention it.

`SearchService` joins the search text straight into the SQL:

```java
String sql = "SELECT * FROM donor WHERE name LIKE '%" + q + "%'";
```

**What went wrong**

The donor search glues the user's text straight into the SQL, so it is open to SQL injection. Someone could type SQL into the search and the database would run it. The fix is to use a parameter (`?` or `:name`), so the input is treated as plain text, never as part of the query.

## 8. The most dangerous problem

The most dangerous problem is the failed import leaving money behind. The foundation is a charity, so its totals must be exactly right for the auditors. A failed import can add donations even though it says it failed, so the totals are wrong and nobody knows. The slow dashboard is annoying, but it never changes the money.
 
