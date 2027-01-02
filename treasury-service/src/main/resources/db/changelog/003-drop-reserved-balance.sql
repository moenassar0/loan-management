--liquibase formatted sql

--changeset treasury:003-drop-reserved-balance
ALTER TABLE treasury_balances DROP COLUMN reserved_balance;
