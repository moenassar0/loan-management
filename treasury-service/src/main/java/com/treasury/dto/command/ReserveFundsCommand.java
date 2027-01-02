package com.treasury.dto.command;

import com.treasury.enums.CommandType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class ReserveFundsCommand {
    @NotNull
    UUID commandId;

    @Positive
    long loanId;

    @NotNull
    CommandType type;

    @NotNull
    @Positive
    @Digits(integer = 13, fraction = 2)
    BigDecimal amount;

    @NotBlank
    @Pattern(regexp = "[A-Z]{3}")
    String currency;
}
