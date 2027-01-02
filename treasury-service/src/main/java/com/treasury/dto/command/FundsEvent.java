package com.treasury.dto.command;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class FundsEvent {
    UUID eventId;
    UUID commandId;
    long loanId;
    String status;
    String reason;
}
