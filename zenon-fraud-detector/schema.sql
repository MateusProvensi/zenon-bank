CREATE TYPE transaction_type_enum AS ENUM ('CASH_IN', 'CASH_OUT', 'DEBIT', 'PAYMENT', 'TRANSFER');

CREATE TABLE IF NOT EXISTS transactions (
    id SERIAL PRIMARY KEY,
    step BIGINT NOT NULL,
    transaction_type transaction_type_enum NOT NULL,
    amount NUMERIC(15, 2) NOT NULL CHECK (amount >= 0),
    origin_name VARCHAR(100) NOT NULL,
    origin_old_balance NUMERIC(15, 2) NOT NULL CHECK (origin_old_balance >= 0),
    origin_new_balance NUMERIC(15, 2) NOT NULL CHECK (origin_new_balance >= 0),
    recipient_name VARCHAR(100) NOT NULL,
    recipient_old_balance NUMERIC(15, 2) NOT NULL CHECK (recipient_old_balance >= 0),
    recipient_new_balance NUMERIC(15, 2) NOT NULL CHECK (recipient_new_balance >= 0),
    is_fraud BOOLEAN NOT NULL DEFAULT FALSE,
    is_flagged_fraud BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );