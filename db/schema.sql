CREATE TABLE customer (
    id      bigserial PRIMARY KEY,
    name    varchar(100) NOT NULL,
    email   varchar(100) NOT NULL,
    country varchar(2)   NOT NULL
);

CREATE TABLE invoice (
    id            bigserial PRIMARY KEY,
    number        varchar(20)    NOT NULL UNIQUE,
    customer_id   bigint         NOT NULL REFERENCES customer,
    currency      varchar(3)     NOT NULL,
    issue_date    date           NOT NULL,
    due_date      date           NOT NULL,
    status        varchar(10)    NOT NULL,
    net           numeric(12, 2) NOT NULL,
    tax           numeric(12, 2) NOT NULL,
    total         numeric(12, 2) NOT NULL,
    exchange_rate numeric(12, 6) NOT NULL,
    total_usd     numeric(12, 2) NOT NULL
);

CREATE TABLE invoice_line (
    id          bigserial PRIMARY KEY,
    invoice_id  bigint         NOT NULL REFERENCES invoice,
    description varchar(200)   NOT NULL,
    quantity    integer        NOT NULL,
    unit_price  numeric(12, 2) NOT NULL,
    tax_rate    numeric(5, 2)  NOT NULL
);

CREATE TABLE payment (
    id         bigserial PRIMARY KEY,
    invoice_id bigint         NOT NULL REFERENCES invoice,
    paid_on    date           NOT NULL,
    amount     numeric(12, 2) NOT NULL
);

CREATE INDEX invoice_customer ON invoice (customer_id);
CREATE INDEX invoice_line_invoice ON invoice_line (invoice_id);
CREATE INDEX payment_invoice ON payment (invoice_id);
