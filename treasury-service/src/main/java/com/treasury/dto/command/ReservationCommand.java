package com.treasury.dto.command;

import com.treasury.enums.CommandType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class ReservationCommand {
    @NotNull
    UUID commandId;

    @NotNull
    CommandType type;

    @Positive
    long loanId;
}
