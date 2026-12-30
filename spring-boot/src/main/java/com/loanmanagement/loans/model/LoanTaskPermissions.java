package com.loanmanagement.loans.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Getter
@Setter
public class LoanTaskPermissions {
    boolean canReview;
    boolean canClaim;

    public LoanTaskPermissions(boolean canReview, boolean canClaim){
        this.canClaim = canClaim;
        this.canReview = canReview;
    }
}
