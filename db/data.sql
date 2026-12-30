-- Fictitious data, the same on every run.
INSERT INTO customer (name, email, country) VALUES
    ('Acorn Tools', 'accounts@acorn.example', 'US'),
    ('Blue Harbor Cafe', 'office@blueharbor.example', 'US'),
    ('Cedar & Sons', 'billing@cedar.example', 'GB'),
    ('Delta Print', 'finance@deltaprint.example', 'DE'),
    ('Elm Street Books', 'books@elmstreet.example', 'US'),
    ('Fjord Outdoor', 'post@fjord.example', 'NO'),
    ('Granite Labs', 'ap@granite.example', 'US'),
    ('Hana Ceramics', 'hello@hana.example', 'JP'),
    ('O''Neill Bikes', 'shop@oneill.example', 'IE'),
    ('Juniper Studio', 'studio@juniper.example', 'BR');

INSERT INTO invoice (number, customer_id, currency, issue_date, due_date, status, net, tax, total, exchange_rate, total_usd)
SELECT 'INV-' || lpad(n::text, 5, '0'), 1 + n * 7 % 10,
       CASE WHEN n % 5 = 0 THEN 'EUR' ELSE 'USD' END,
       date '2026-06-01' + n * 3 / 2, date '2026-06-01' + n * 3 / 2 + 30,
       CASE WHEN n % 11 = 0 THEN 'CANCELLED' ELSE 'OPEN' END,
       0, 0, 0, CASE WHEN n % 5 = 0 THEN 1.1 ELSE 1 END, 0
FROM generate_series(1, 120) n;

INSERT INTO invoice_line (invoice_id, description, quantity, unit_price, tax_rate)
SELECT i.id, (ARRAY ['Consulting hours', 'Annual license', 'Support plan', 'Setup'])[1 + (i.id + l) % 4],
       1 + (i.id * l) % 9, 19.35 + (i.id * 37 % 400) + l * 0.1, (ARRAY [0, 7.25, 20])[1 + (i.id + l) % 3]
FROM invoice i, generate_series(1, 3) l
WHERE l <= 1 + i.id % 3
ORDER BY i.id, l;

UPDATE invoice i
SET net = s.net, tax = s.tax, total = s.net + s.tax, total_usd = round((s.net + s.tax) * exchange_rate, 2)
FROM (SELECT invoice_id, sum(quantity * unit_price) AS net, sum(round(quantity * unit_price * tax_rate / 100, 2)) AS tax
      FROM invoice_line GROUP BY invoice_id) s
WHERE s.invoice_id = i.id;

-- Every third invoice is paid in full, every seventh in part.
INSERT INTO payment (invoice_id, paid_on, amount)
SELECT id, issue_date + 20, CASE WHEN id % 3 = 0 THEN total ELSE round(total / 3, 2) END
FROM invoice
WHERE status = 'OPEN' AND (id % 3 = 0 OR id % 7 = 0)
ORDER BY id;

UPDATE invoice SET status = 'PAID' WHERE status = 'OPEN' AND id % 3 = 0;
