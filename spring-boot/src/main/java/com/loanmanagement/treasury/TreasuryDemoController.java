package com.loanmanagement.treasury;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequiredArgsConstructor
public class TreasuryDemoController {
    private final TreasuryMessaging treasury;

    public record ReserveFundsRequest(
            @NotNull @Positive Long loanId,
            @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal amount,
            @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency
    ) {}

    @PostMapping("/api/treasury/reserve-funds")
    public void reserveFunds(@Valid @RequestBody ReserveFundsRequest request) {
        treasury.sendReserveFunds(request.loanId(), request.amount(), request.currency());
    }
}
