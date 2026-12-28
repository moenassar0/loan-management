--liquibase formatted sql

--changeset loan-management:001
CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    registration_default BOOLEAN DEFAULT NULL UNIQUE,
    CONSTRAINT ck_roles_default CHECK (registration_default IS NULL OR registration_default = TRUE)
);

CREATE TABLE features (
    feature_key VARCHAR(128) PRIMARY KEY
);

CREATE TABLE role_features (
    role_id BIGINT NOT NULL,
    feature_key VARCHAR(128) NOT NULL,
    PRIMARY KEY (role_id, feature_key),
    FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    FOREIGN KEY (feature_key) REFERENCES features(feature_key) ON DELETE CASCADE
);

CREATE TABLE cms_users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role_id BIGINT NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_cms_users_email UNIQUE (email),
    CONSTRAINT fk_cms_users_role FOREIGN KEY (role_id) REFERENCES roles(id)
);

INSERT INTO roles (code, registration_default) VALUES ('ADMIN', NULL), ('REVIEWER', TRUE);
