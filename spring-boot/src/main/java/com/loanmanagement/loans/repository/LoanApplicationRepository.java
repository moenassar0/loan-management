package com.loanmanagement.loans.repository;

import com.loanmanagement.loans.model.LoanApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {
    Page<LoanApplication> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Optional<LoanApplication> findByProcessInstanceKey(long processInstanceKey);
}
