package com.loanmanagement.loans.dto.request;

import java.math.BigDecimal;

public class CreateLoanApplicationRequest {
    public String customerName;
    public BigDecimal amount;
    public Integer durationMonths;
    public String currency;

}
