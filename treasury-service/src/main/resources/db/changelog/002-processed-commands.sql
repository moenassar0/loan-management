--liquibase formatted sql

--changeset treasury:002-processed-commands
CREATE TABLE processed_commands (
    command_id CHAR(36) PRIMARY KEY,
    command_type VARCHAR(50) NOT NULL,
    loan_id BIGINT NOT NULL,
    result JSON NOT NULL,
    processed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
