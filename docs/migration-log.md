# Migration log: what the tool did, what needed a person

Each step ends with both the build and the contract passing. The recipes are from
[OpenRewrite](https://docs.openrewrite.org) (`rewrite-spring` 6.37.1, `rewrite-migrate-java` 3.42.1).

## Spring Boot 2.7 to 3.5, Java 8 to 17

**The tool** (`UpgradeSpringBoot_3_5`): 14 files. `javax` to `jakarta`, JUnit 4 to 5, versions in the
pom. The result compiled and its unit tests passed.

**The contract** then found two answers that had changed:

| Request | Before | After the tool | Why | Fix |
|---|---|---|---|---|
| `GET /api/customers/` | 200 | 500 | Spring 6 no longer ignores the last slash | `UrlHandlerFilter` |
| `GET /api/nothing` | 404 | 500 | An unknown path is now an exception, and the application's handler for `Exception` took it | Its own handler |

Neither gives a compiler error or a warning.

## Spring Boot 3.5 to 4.2, Java 17 to 25

**The tool** (`UpgradeSpringBoot_4_0`, `UpgradeToJava25`): the new starters and versions.

**By hand:** 4.0 to 4.2, for which there was no recipe yet (one line), and removing a Mockito agent
that the recipe adds and nothing here uses. The contract passed.

## Modernization, by hand

No tool decides these. The database did not change, so either version can run on it.

| Step | Before | After |
|---|---|---|
| Dates | `Date`, `Calendar`, `SimpleDateFormat` | `LocalDate` |
| Data | mutable DTOs, one class for request and response | records, one for each |
| Money | `double` | `BigDecimal`, rounded in one place |
| Rules | spread over a service | in `Invoice`, tested without Spring |
| SQL | joined strings | parameters |
| Same time | nothing | a lock per invoice when it is paid or cancelled, and one for numbers |
| Errors | a handler of `instanceof` | `switch` with patterns, problem details |
| Other system | `RestTemplate`, no time limit | `RestClient`, 2 s to connect and 5 s to answer |
| Waiting | a thread and a database connection each | virtual threads, no connection held |
| Overdue report | 1 query, plus more for each invoice and customer | 1 query |
