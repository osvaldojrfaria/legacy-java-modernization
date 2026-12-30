# What was wrong with the legacy application

Found by recording its answers, by running it in another time zone and by using it from many places
at once. None of it shows in the happy path. `legacy/` still has every one of these.

| Finding | How to see it | Cause |
|---|---|---|
| An invoice paid in full stays `OPEN` forever: it cannot be paid again or cancelled | `contract/golden/pay-the-rest.json`: 0.10 + 0.20 + 164.02 paid of 164.32, balance 0, still open | `double`: the sum is compared with `==` |
| Tax is a cent short on some lines | `contract/golden/invoice-half-a-cent.json`: 7.25% of 14.00 is 1.015, billed as 1.01 | `double` holds 1.01499... |
| 20 people pay the same invoice at once: 10 payments are accepted | `contract/run.sh legacy -Drace=true` | Read, check and write without a lock |
| 20 invoices created at once: 7 saved, 13 errors | same command | The number is `count() + 1` |
| Reports fail at random under load | `bench/run.sh`: 19 failures in 10 s with 20 connections | One `SimpleDateFormat` shared by all threads |
| New invoices are stored a day early on a server west of Greenwich | `contract/run.sh legacy -Dtarget.timezone=America/Sao_Paulo` | A date without time is read as midnight UTC, then saved in local time |
| Searching for `o'neill` is an error 500, and the search accepts SQL | `contract/golden/customers-search-quote.json` | SQL built by joining strings |
| Every kind of bad request is a 500 that shows Java class names | `customer-id-is-text`, `invoice-not-json`, `wrong-method` | One handler for `Exception` |
| 31 June is accepted, and means 1 July | `statement-day-31-of-june.json` | Lenient `SimpleDateFormat` |
| A slow exchange rate system stops everything else | `bench/run.sh`: 9 requests per second | No time limit, and a database connection held during the call |

The two race results vary from run to run; the numbers are from one run.
