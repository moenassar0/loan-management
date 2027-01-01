package com.treasury;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class TreasuryMessaging {

    @KafkaListener(topics = "treasury.commands", autoStartup = "false")
    public void consumeCommand(String message) {
    }

    public void sendEvent(String message) {
    }
}
