CREATE TABLE wallets (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    status VARCHAR(32) NOT NULL CHECK (status IN ('ACTIVE', 'FROZEN', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE wallet_accounts (
    id UUID PRIMARY KEY,
    wallet_id UUID NOT NULL,
    currency VARCHAR(16) NOT NULL,
    balance NUMERIC(19, 4) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_wallet_accounts_wallet
        FOREIGN KEY (wallet_id)
        REFERENCES wallets (id)
        ON DELETE CASCADE,
    CONSTRAINT uk_wallet_accounts_wallet_currency
        UNIQUE (wallet_id, currency),
    CONSTRAINT ck_wallet_accounts_currency
        CHECK (currency IN ('USD', 'NGN', 'GBP', 'EUR'))
);
