# Legacy Java modernization: a billing API

From Java 8 and Spring Boot 2.7 to **Java 25 and Spring Boot 4.2**, step by step, with proof of
what changed for clients and what did not.

`legacy/` is the kind of API many companies still run: invoices, payments and an overdue report,
with `javax`, `java.util.Date`, money in `double` and three unit tests. It works, so nobody touches it.

**The commit history is the deliverable.** Before any change, 50 requests and their answers were
recorded (51 today). After each step the same requests must give the same answers, except for what changed on
purpose, [listed case by case](docs/intended-changes.md): 3 wrong results corrected, and 24 errors in the
standard format, which keep the fields that clients already read.

## Results

| | Legacy (Java 8, Boot 2.7) | Modern (Java 25, Boot 4.2) |
|---|---|---|
| Invoice paid in cents (0.10 + 0.20 + the rest) | stays open forever | paid |
| 20 people pay the same invoice at once | 10 payments accepted | 1 |
| 20 invoices created at once | 7 saved, 13 errors | 20 saved |
| Server in São Paulo | new invoices stored a day early | right day |
| Search for `o'neill` | error 500, open to SQL injection | finds O'Neill Bikes |
| Requests per second, waiting 200 ms for another system | 46 | 320 (**7x**) |
| The same, when that system takes 1 s | 9, some fail | 367 (**40x**) |
| Overdue report, requests per second | 98, some fail | 488 (**5x**) |
| Start | 8.9 s | 9.8 s |
| Memory after start | 395 MB | 379 MB |

All the defects, and how to see each one: [docs/legacy-findings.md](docs/legacy-findings.md).

Measured by `bench/run.sh` on a four-core laptop that also ran the database and the load, 10 seconds
per line. Start and memory did not improve in a way worth claiming.

**Where the speed comes from.** Mostly not from the new versions. The legacy application kept a
database connection while it waited for the other system, and had ten. With that fixed, and still on
platform threads, the modern one does 255 and 180 requests per second in the two waiting tests.
Virtual threads take it to 320 and 367: they matter when many requests wait for long.

## How it was done

| # | Commit | What it shows |
|---|---|---|
| 1 | [Import the legacy billing API as found](https://github.com/osvaldojrfaria/legacy-java-modernization/commit/8317246) | Start from the real thing, warts included |
| 2 | [Record what the API answers: 50 requests, before any change](https://github.com/osvaldojrfaria/legacy-java-modernization/commit/562cb05) | The current behavior is pinned before any change |
| 3 | [Start the modern tree from an exact copy](https://github.com/osvaldojrfaria/legacy-java-modernization/commit/6977136) | Two trees, so old and new can always be compared |
| 4 | [Contract: leave out the wording of unexpected failures](https://github.com/osvaldojrfaria/legacy-java-modernization/commit/76f3bce) | The wording of an unexpected error is not a promise |
| 5 | [Spring Boot 2.7 to 3.5 and Java 8 to 17, by OpenRewrite plus two manual fixes](https://github.com/osvaldojrfaria/legacy-java-modernization/commit/226b59b) | A tool does the bulk; the contract finds what it broke |
| 6 | [Spring Boot 3.5 to 4.2 and Java 17 to 25: 4.0 by OpenRewrite, 4.2 by hand](https://github.com/osvaldojrfaria/legacy-java-modernization/commit/573a573) | The second jump is small when the first one is clean |
| 7 | [java.time, records, constructor injection and SQL parameters](https://github.com/osvaldojrfaria/legacy-java-modernization/commit/3d056cb) | The code people read every day |
| 8 | [Money in BigDecimal; one payment and one invoice number at a time](https://github.com/osvaldojrfaria/legacy-java-modernization/commit/41d10bd) | Bugs that cost money, fixed and listed |
| 9 | [Problem details for errors, RestClient with time limits, no internals in a 500](https://github.com/osvaldojrfaria/legacy-java-modernization/commit/da45fac) | Better errors that old clients can still read |
| 10 | [Virtual threads, no connection held while waiting, one query per report](https://github.com/osvaldojrfaria/legacy-java-modernization/commit/9aa00a9) | Measured, and with the reason explained |

What the tool did alone, and what it missed: [docs/migration-log.md](docs/migration-log.md). After the
first automatic step the code compiled and its unit tests passed, but two addresses had started to
answer 500. Only the recorded answers showed it.

## Before and after

```java
// legacy: 0.1 + 0.2 + 164.02 is not 164.32
double paid = 0;
for (Payment payment : invoice.getPayments()) {
    paid += payment.getAmount();
}
if (paid == invoice.getTotal()) {
    invoice.setStatus("PAID");
}
```

```java
// modern: exact amounts, and the rule lives in the invoice
payments.add(new Payment(this, paidOn, amount));
if (balance().signum() == 0) status = Status.PAID;
```

## Run it

Needs JDK 25, Maven and Docker; also JDK 8 for the legacy application (`JAVA8_HOME`, by default
`/usr/lib/jvm/java-8-openjdk-amd64`).

```sh
scripts/build.sh            # both applications
contract/run.sh legacy      # the recorded answers, against the old one
contract/run.sh app         # the same, against the new one
bench/run.sh                # the measurements above, ~2.5 minutes
scripts/verify.sh           # every check; a git hook requires it before a push
```

## Layout

```
legacy/     the application as found, kept unchanged
app/        the modern one, which started as a copy
contract/   the requests, the recorded answers (golden/) and the intended changes (intended/)
db/         tables and fictitious data, the same for both: going back is always possible
bench/      start-up, memory and load
docs/       findings, migration log, intended changes
```

`legacy/` has known defects and old libraries on purpose. Do not deploy it.

All code was written from scratch for this portfolio; it is not taken from any employer or client.
Companies and people in the data are fictitious.

## License

[MIT](LICENSE)
