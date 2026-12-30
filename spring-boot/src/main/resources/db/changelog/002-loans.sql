--liquibase formatted sql

--changeset loan-management:002-applications
CREATE TABLE loan_applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_name VARCHAR(120) NOT NULL,
    amount DECIMAL(15,2) NOT NULL CHECK (amount > 0),
    currency VARCHAR(3) NOT NULL,
    duration_months INT NOT NULL CHECK (duration_months > 0),
    submitted_by BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    workflow_status VARCHAR(16) NOT NULL DEFAULT 'NOT_STARTED',
    process_instance_key BIGINT UNIQUE,
    workflow_retry_count INT NOT NULL DEFAULT 0,
    last_workflow_attempt TIMESTAMP NULL,
    workflow_error TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_loan_submitter FOREIGN KEY (submitted_by) REFERENCES cms_users(id),
    CONSTRAINT ck_loan_status CHECK (status IN ('PENDING','APPROVED','REJECTED','CANCELLED')),
    CONSTRAINT ck_loan_workflow CHECK (workflow_status IN
        ('NOT_STARTED','STARTING','STARTED','FAILED','COMPLETED','CANCELLED'))
);

--changeset loan-management:002-reviews
CREATE TABLE loan_reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    loan_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    task_key BIGINT NOT NULL UNIQUE,
    element_id VARCHAR(255) NOT NULL,
    decision VARCHAR(16) NOT NULL CHECK (decision IN ('APPROVED','REJECTED')),
    comments TEXT,
    reviewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_loan FOREIGN KEY (loan_id) REFERENCES loan_applications(id),
    CONSTRAINT fk_review_reviewer FOREIGN KEY (reviewer_id) REFERENCES cms_users(id),
    CONSTRAINT uq_review_user UNIQUE (loan_id, reviewer_id),
    CONSTRAINT uq_review_stage UNIQUE (loan_id, element_id)
);
