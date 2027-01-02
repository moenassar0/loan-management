package com.treasury;

import com.treasury.dto.command.FundsEvent;
import com.treasury.dto.command.ReservationCommand;
import com.treasury.dto.command.ReserveFundsCommand;
import com.treasury.enums.CommandType;
import com.treasury.service.TreasuryService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class TreasuryMessaging {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final TreasuryService treasuryService;

    @KafkaListener(topics = "treasury.commands")
    public void consumeCommand(String message) {
        JsonNode json = objectMapper.readTree(message);

        JsonNode typeNode = json.get("type");

        if (typeNode == null || !typeNode.isString()) {
            throw new IllegalArgumentException("Missing command type");
        }

        CommandType type = CommandType.valueOf(typeNode.stringValue());

        FundsEvent event = switch (type) {
            case RESERVE -> treasuryService.reserveFunds(
                    objectMapper.treeToValue(json, ReserveFundsCommand.class)
            );

            case CONFIRM -> treasuryService.confirmReservation(
                    objectMapper.treeToValue(json, ReservationCommand.class)
            );

            case RELEASE -> treasuryService.releaseReservation(
                    objectMapper.treeToValue(json, ReservationCommand.class)
            );
        };

        sendEvent(objectMapper.writeValueAsString(event));
    }

    public void sendEvent(String message) {
        kafkaTemplate.send("treasury.events", message).join();
    }
}
