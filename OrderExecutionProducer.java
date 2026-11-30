package com.optomist.backend_app.producer;

import com.optomist.backend_app.model.Order;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.optomist.backend_app.config.KafkaConfig;



@Component
public class OrderExecutionProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;

    public OrderExecutionProducer(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishOrderForExecution(Order order) {
        kafkaTemplate.send(KafkaConfig.ORDER_EXECUTION_TOPIC, order.getId().toString(), order.getId().toString());
    }
}
