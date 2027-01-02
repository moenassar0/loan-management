package com.treasury.repository;

import com.treasury.model.TreasuryBalance;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TreasuryBalanceRepository extends JpaRepository<TreasuryBalance, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TreasuryBalance> findForUpdateByCurrency(String currency);

    // For confirm/release commands, we don't have the currency so we use the Loan ID to grab the correct treasury balance
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT b FROM TreasuryBalance b
    WHERE b.id = (
        SELECT r.balance.id FROM FundReservation r
        WHERE r.loanId = :loanId
    )""")
    Optional<TreasuryBalance> findForUpdateByLoanId(
            @Param("loanId") Long loanId
    );
}
