--liquibase formatted sql

--changeset treasury:001-balances
CREATE TABLE treasury_balances (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    currency CHAR(3) NOT NULL UNIQUE,
    available_balance DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    reserved_balance DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT ck_available_balance CHECK (available_balance >= 0),
    CONSTRAINT ck_reserved_balance CHECK (reserved_balance >= 0)
);

--changeset treasury:001-reservations
CREATE TABLE fund_reservations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    loan_id BIGINT NOT NULL UNIQUE,
    balance_id BIGINT NOT NULL,
    amount DECIMAL(19,2) NOT NULL CHECK (amount > 0),
    status VARCHAR(16) NOT NULL DEFAULT 'RESERVED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_reservation_balance FOREIGN KEY (balance_id) REFERENCES treasury_balances(id),
    CONSTRAINT ck_reservation_status CHECK (status IN ('RESERVED', 'CONFIRMED', 'RELEASED'))
);
