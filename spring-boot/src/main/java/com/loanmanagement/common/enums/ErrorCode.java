package com.loanmanagement.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Common
    VALIDATION_ERROR(
            HttpStatus.BAD_REQUEST,
            "One or more request fields are invalid."
    ),

    INTERNAL_SERVER_ERROR(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "An unexpected error occurred. Please try again later."
    ),

    // CMS
    INVALID_CREDENTIALS(
            HttpStatus.UNAUTHORIZED,
            "Invalid email or password."
    ),

    INVALID_USER(
            HttpStatus.UNAUTHORIZED,
            "Invalid user Id."
    ),

    EMAIL_ALREADY_REGISTERED(
            HttpStatus.CONFLICT,
            "This email is already registered."
    ),

    // Loans
    LOAN_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "The requested loan does not exist."
    ),

    LOAN_NOT_PENDING(
            HttpStatus.CONFLICT,
            "This loan is no longer pending."
    ),

    // Tasks
    TASK_ALREADY_REVIEWED(
            HttpStatus.CONFLICT,
            "This task has already been reviewed."
    ),

    TASK_NOT_ACTIVE(
            HttpStatus.CONFLICT,
            "Task state isn't CREATED."
    ),

    TASK_ALREADY_ASSIGNED(
            HttpStatus.CONFLICT,
            "This task has already been assigned."
    ),

    WORKFLOW_NOT_ACTIVE(
            HttpStatus.CONFLICT,
            "The loan approval workflow is no longer active."
    ),

    CLAIM_NOT_ALLOWED(
            HttpStatus.FORBIDDEN,
            "You do not have permission to claim this task."
    ),

    REVIEW_NOT_ALLOWED(
            HttpStatus.FORBIDDEN,
            "You do not have permission to review this task."
    );

    private final HttpStatus httpStatus;
    private final String message;
}
