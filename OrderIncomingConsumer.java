package com.optomist.backend_app.consumer;

import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;

import java.util.UUID;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.optomist.backend_app.config.KafkaConfig;

import com.optomist.backend_app.model.Order;
import com.optomist.backend_app.service.OrderService;
import com.optomist.backend_app.service.OrderValidationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.Instant;
import java.util.Queue;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentLinkedQueue;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component 
public class OrderIncomingConsumer {

    private static final Logger logger = LoggerFactory.getLogger(OrderIncomingConsumer.class);
    private final OrderService orderService;
    private final OrderValidationService orderValidationService;

    public OrderIncomingConsumer(OrderService orderService, OrderValidationService orderValidationService) {
        this.orderService = orderService;
        this.orderValidationService = orderValidationService;
    }

    @KafkaListener(
        topics = KafkaConfig.ORDER_INCOMING_TOPIC, 
        groupId = KafkaConfig.INCOMING_CONSUMER_GROUP
    )
    @Transactional
    public void consume(String orderIdString) {
        try {
            UUID orderId = UUID.fromString(orderIdString);
            Order order = orderService.getOrderDirect(orderId);
            orderValidationService.enqueueForValidation(order);
            logger.info("Order enqueued for validation: {}", order.getId());
        } catch (Exception e) {
            logger.error("Error processing incoming order", e);
            throw e;
        }
    }

    @KafkaListener(
        topics = KafkaConfig.ORDER_INCOMING_DLT,
        groupId = KafkaConfig.INCOMING_CONSUMER_GROUP + "-dlt"
    )
    public void consumeDlt(
        String orderIdString,
        @Header(KafkaHeaders.EXCEPTION_MESSAGE) String exceptionMessage,
        @Header("kafka_receivedTopic") String topic
    ) {
        logger.error("DLT message received: exception='{}' topic='{}' order_id='{}'",
            exceptionMessage, topic, orderIdString
        );
    }
}

