package com.loanmanagement.loans.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.loanmanagement.loans.enums.ReviewDecision;
import com.loanmanagement.loans.model.LoanReview;

import java.time.Instant;

public record LoanReviewResponse(
        Long id,
        @JsonProperty("loan_id") Long loanId,
        @JsonProperty("reviewer_id") Long reviewerId,
        String elementId,
        ReviewDecision decision,
        String comments,
        Instant reviewedAt
) {
    public LoanReviewResponse(LoanReview review) {
        this(review.getId(), review.getLoan().getId(), review.getReviewer().getId(),
                review.getElementId(), review.getDecision(), review.getComments(), review.getReviewedAt());
    }
}
