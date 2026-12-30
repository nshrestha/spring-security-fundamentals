CREATE TABLE accounts (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    account_number VARCHAR(64) NOT NULL UNIQUE,
    balance NUMERIC(19,2) NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL,
    CONSTRAINT ck_accounts_balance_non_negative CHECK (balance >= 0)
);

-- Transaction event ids already applied. A row is written in the same database transaction as the balance change.
CREATE TABLE processed_events (
    event_id VARCHAR(64) PRIMARY KEY,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL
);
