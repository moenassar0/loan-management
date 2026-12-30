package com.loanmanagement.loans.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class CreateLoanApplicationRequest {
    @NotBlank
    @Size(max = 120)
    public String customerName;

    @NotNull
    @Positive
    @Digits(integer = 13, fraction = 2)
    public BigDecimal amount;

    @NotNull
    @Positive
    public Integer durationMonths;

    @NotBlank
    @Pattern(regexp = "[A-Z]{3}")
    public String currency;

}
