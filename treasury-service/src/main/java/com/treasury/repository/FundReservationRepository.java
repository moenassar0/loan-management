package com.treasury.repository;

import com.treasury.model.FundReservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface FundReservationRepository extends JpaRepository<FundReservation, Long> {
    Optional<FundReservation> findByLoanId(Long loanId);

    // On confirm/release operations, we introduce a database lock to solve any concurrency issues.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FundReservation> findForUpdateByLoanId(Long loanId);

}
