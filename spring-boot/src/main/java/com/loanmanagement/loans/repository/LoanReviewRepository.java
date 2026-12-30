package com.loanmanagement.loans.repository;

import com.loanmanagement.loans.model.LoanReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LoanReviewRepository extends JpaRepository<LoanReview, Long> {
    Optional<LoanReview> findByTaskKey(long userTaskKey);
    Optional<LoanReview> findByLoanIdAndElementId(long loanId, String elementId);
    List<LoanReview> findByLoanIdOrderByReviewedAtAscIdAsc(long loanId);
}
