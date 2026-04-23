CREATE TYPE transaction_type_enum AS ENUM ('CASH_IN', 'CASH_OUT', 'DEBIT', 'PAYMENT', 'TRANSFER');

CREATE TABLE IF NOT EXISTS transaction_customers (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    old_balance NUMERIC(15, 2) NOT NULL CHECK (old_balance >= 0),
    new_balance NUMERIC(15, 2) NOT NULL CHECK (new_balance >= 0),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS transactions (
    id SERIAL PRIMARY KEY,
    step BIGINT NOT NULL UNIQUE,
    transaction_type transaction_type_enum NOT NULL,
    amount NUMERIC(15, 2) NOT NULL CHECK (amount >= 0),
    origin_customer_id INTEGER NOT NULL,
    recipient_customer_id INTEGER NOT NULL,
    is_fraud BOOLEAN NOT NULL DEFAULT FALSE,
    is_flagged_fraud BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_origin_customer FOREIGN KEY (origin_customer_id)
        REFERENCES transaction_customers(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_recipient_customer FOREIGN KEY (recipient_customer_id)
        REFERENCES transaction_customers(id) ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_transaction_customers_name ON transaction_customers (name);
CREATE INDEX IF NOT EXISTS idx_transactions_is_fraud ON transactions (is_fraud);
CREATE INDEX IF NOT EXISTS idx_transactions_is_flagged_fraud ON transactions (is_flagged_fraud);
CREATE INDEX IF NOT EXISTS idx_transactions_transaction_type ON transactions (transaction_type);
CREATE INDEX IF NOT EXISTS idx_transactions_origin_customer_id ON transactions (origin_customer_id);
CREATE INDEX IF NOT EXISTS idx_transactions_recipient_customer_id ON transactions (recipient_customer_id);
CREATE INDEX IF NOT EXISTS idx_transactions_step ON transactions (step);

