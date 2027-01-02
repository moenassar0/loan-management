package com.treasury;

import com.treasury.dto.command.FundsEvent;
import com.treasury.dto.command.ReserveFundsCommand;
import com.treasury.service.TreasuryService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TreasuryMessaging {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final BigDecimal balance = new BigDecimal("10000");
    private final ObjectMapper objectMapper;
    private final TreasuryService treasuryService;

    @KafkaListener(topics = "treasury.commands")
    public void consumeCommand(String message) {
        ReserveFundsCommand fundsCommand = objectMapper.readValue(message, ReserveFundsCommand.class);
        FundsEvent fundsEvent = treasuryService.reserveFunds(fundsCommand);
        sendEvent(objectMapper.writeValueAsString(fundsEvent));
    }

    public void sendEvent(String message) {
        kafkaTemplate.send("treasury.events", message).join();
    }
}
