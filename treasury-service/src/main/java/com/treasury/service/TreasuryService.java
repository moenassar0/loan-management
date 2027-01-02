package com.treasury.service;

import com.treasury.dto.command.ReservationCommand;
import com.treasury.dto.command.FundsEvent;
import com.treasury.dto.command.ReserveFundsCommand;
import com.treasury.enums.CommandType;
import com.treasury.enums.ReservationStatus;
import com.treasury.model.FundReservation;
import com.treasury.model.ProcessedCommand;
import com.treasury.model.TreasuryBalance;
import com.treasury.repository.FundReservationRepository;
import com.treasury.repository.ProcessedCommandRepository;
import com.treasury.repository.TreasuryBalanceRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.UUID;

@RequiredArgsConstructor
@Service
@Validated
public class TreasuryService {
    private final ProcessedCommandRepository processedCommandRepository;
    private final TreasuryBalanceRepository treasuryBalanceRepository;
    private final FundReservationRepository fundReservationRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public FundsEvent reserveFunds(@Valid ReserveFundsCommand command) {
        FundsEvent event;
        TreasuryBalance balance = treasuryBalanceRepository
                .findForUpdateByCurrency(command.getCurrency())
                .orElse(null);

        ProcessedCommand oldProcessedCommand = processedCommandRepository.findById(command.getCommandId()).orElse(null);

        if(oldProcessedCommand != null){
            // Command already processed, republish same event
            return objectMapper.readValue(oldProcessedCommand.getResult(), FundsEvent.class);
        }

        BigDecimal commandAmount = command.getAmount();

        FundReservation existingReservation = fundReservationRepository.findByLoanId(command.getLoanId()).orElse(null);
        if(balance == null){
            event = new FundsEvent(UUID.randomUUID(),
                    command.getCommandId(),
                    command.getLoanId(),
                    "REJECTED",
                    "Currency not supported");
        }
        else if (existingReservation != null) {
            String reason = switch (existingReservation.getStatus()) {
                case RESERVED -> "Funds already reserved for this loan";
                case CONFIRMED -> "Loan already disbursed";
                case RELEASED -> "Previous reservation was released";
            };

            event = new FundsEvent(
                    UUID.randomUUID(),
                    command.getCommandId(),
                    command.getLoanId(),
                    "REJECTED",
                    reason
            );

        }
        else if (balance.getAvailableBalance().compareTo(commandAmount) >= 0) {

            balance.setAvailableBalance(balance.getAvailableBalance().subtract(commandAmount));

            FundReservation reservation = new FundReservation();
            reservation.setAmount(commandAmount);
            reservation.setBalance(balance);
            reservation.setLoanId(command.getLoanId());
            reservation.setStatus(ReservationStatus.RESERVED);

            fundReservationRepository.save(reservation);

            event = new FundsEvent(
                    UUID.randomUUID(),
                    command.getCommandId(),
                    command.getLoanId(),
                    "RESERVED",
                    ""
            );

        }
         else {
            event = new FundsEvent(
                    UUID.randomUUID(),
                    command.getCommandId(),
                    command.getLoanId(),
                    "REJECTED",
                    "Insufficient funds"
            );
        }

        ProcessedCommand processedCommand = new ProcessedCommand();
        processedCommand.setCommandId(command.getCommandId());
        processedCommand.setCommandType(CommandType.RESERVE);
        processedCommand.setLoanId(command.getLoanId());
        processedCommand.setResult(objectMapper.writeValueAsString(event));
        processedCommandRepository.save(processedCommand);

        return event;
    }

    @Transactional
    public FundsEvent confirmReservation(@Valid ReservationCommand command){
        FundReservation reservation = fundReservationRepository
                .findForUpdateByLoanId(command.getLoanId())
                .orElse(null);

        ProcessedCommand oldProcessedCommand = processedCommandRepository.findById(command.getCommandId()).orElse(null);

        if(oldProcessedCommand != null){
            // Command already processed, republish same event
            return objectMapper.readValue(oldProcessedCommand.getResult(), FundsEvent.class);
        }

        FundsEvent event;
        if(reservation == null){
            event = new FundsEvent(
                    UUID.randomUUID(),
                    command.getCommandId(),
                    command.getLoanId(),
                    "REJECTED",
                    "No fund reservation record found!"
            );
        }
        else{
            event = switch (reservation.getStatus()) {
                case RESERVED -> {
                    reservation.setStatus(ReservationStatus.CONFIRMED);

                    yield new FundsEvent(
                            UUID.randomUUID(),
                            command.getCommandId(),
                            command.getLoanId(),
                            "CONFIRMED",
                            ""
                    );
                }

                case CONFIRMED -> new FundsEvent(
                        UUID.randomUUID(),
                        command.getCommandId(),
                        command.getLoanId(),
                        "CONFIRMED",
                        ""
                );

                case RELEASED -> new FundsEvent(
                        UUID.randomUUID(),
                        command.getCommandId(),
                        command.getLoanId(),
                        "REJECTED",
                        "Reservation already released"
                );
            };
        }

        ProcessedCommand processedCommand = new ProcessedCommand();
        processedCommand.setCommandId(command.getCommandId());
        processedCommand.setCommandType(CommandType.CONFIRM);
        processedCommand.setLoanId(command.getLoanId());
        processedCommand.setResult(objectMapper.writeValueAsString(event));
        processedCommandRepository.save(processedCommand);

        return event;
    }

    @Transactional
    public FundsEvent releaseReservation(@Valid ReservationCommand command){
        FundsEvent event;
        TreasuryBalance balance = treasuryBalanceRepository
                .findForUpdateByLoanId(command.getLoanId())
                .orElse(null);

        FundReservation reservation = fundReservationRepository
                .findForUpdateByLoanId(command.getLoanId())
                .orElse(null);

        ProcessedCommand oldProcessedCommand = processedCommandRepository.findById(command.getCommandId()).orElse(null);

        if(oldProcessedCommand != null){
            // Command already processed, republish same event
            return objectMapper.readValue(oldProcessedCommand.getResult(), FundsEvent.class);
        }

        if(reservation == null){
            event = new FundsEvent(UUID.randomUUID(),
                    command.getCommandId(),
                    command.getLoanId(),
                    "REJECTED",
                    "No fund reservation record found");
        }
        else if(balance == null){
            event = new FundsEvent(
                    UUID.randomUUID(),
                    command.getCommandId(),
                    command.getLoanId(),
                    "REJECTED",
                    "Currency not supported!"
            );
        }
        else{
            event = switch (reservation.getStatus()) {
                case RESERVED -> {
                    balance.setAvailableBalance(
                            balance.getAvailableBalance().add(reservation.getAmount())
                    );

                    reservation.setStatus(ReservationStatus.RELEASED);

                    yield new FundsEvent(
                            UUID.randomUUID(),
                            command.getCommandId(),
                            command.getLoanId(),
                            "RELEASED",
                            ""
                    );
                }

                case CONFIRMED -> new FundsEvent(
                        UUID.randomUUID(),
                        command.getCommandId(),
                        command.getLoanId(),
                        "REJECTED",
                        ""
                );

                case RELEASED -> new FundsEvent(
                        UUID.randomUUID(),
                        command.getCommandId(),
                        command.getLoanId(),
                        "RELEASED",
                        "Disbursement already released!"
                );
            };
        }

        ProcessedCommand processedCommand = new ProcessedCommand();
        processedCommand.setCommandId(command.getCommandId());
        processedCommand.setCommandType(CommandType.RELEASE);
        processedCommand.setLoanId(command.getLoanId());
        processedCommand.setResult(objectMapper.writeValueAsString(event));
        processedCommandRepository.save(processedCommand);

        return event;
    }
}
