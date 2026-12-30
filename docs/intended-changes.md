# What changed on purpose

The modern application must give the 51 recorded answers of the legacy one (`contract/golden/`).
Where it should not, the new answer is in `contract/intended/`, one file per case, so every
difference is visible in a diff. There are 27: 3 successful answers and 24 errors, of three kinds.

**Results that were wrong**

- `invoice-half-a-cent`: half a cent of tax goes up, as the rule says.
- `pay-the-rest`, `pay-again`: an invoice with nothing left to pay is `PAID`; paying it again is a 409.
- `customers-search-quote`: a quote is part of the name.

**Errors with a better status**

- 500 to 400: text where a number or date is expected, broken JSON, a missing parameter, an unknown currency.
- 500 to 405: a method that does not exist. 200 to 400: 31 June.
- New: 502 when the exchange rate system does not answer within 5 seconds.

**Errors that say more**

- Every error is an RFC 9457 problem detail (`application/problem+json`). The old fields `timestamp`,
  `status`, `error` and `message` are still there with the same content, and a test checks it.
  `timestamp` now has the time, not only the date. A client that compares the content type must be told.

Outside the recorded cases: amounts sent with more than two decimals are rounded on arrival. The
legacy application calculated with all of them and stored two.
