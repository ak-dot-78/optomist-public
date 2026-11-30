package com.optomist.backend_app.producer;

import java.util.UUID;


import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.optomist.backend_app.config.KafkaConfig;

@Component
public class OrderValidationProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;

    public OrderValidationProducer(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishOrderForValidation(UUID orderId) {
        kafkaTemplate.send(KafkaConfig.ORDER_VALIDATION_TOPIC, orderId.toString(), orderId.toString());
    }
}
