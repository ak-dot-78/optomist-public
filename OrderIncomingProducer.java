package com.optomist.backend_app.producer;

import org.springframework.kafka.core.KafkaTemplate;
import java.util.UUID;
import org.springframework.stereotype.Component;

import com.optomist.backend_app.config.KafkaConfig;

import com.optomist.backend_app.dto.OrderRequest;
import com.optomist.backend_app.model.Order;

import com.optomist.backend_app.service.OrderService;

@Component
public class OrderIncomingProducer {

    private final OrderService orderService;

    private final KafkaTemplate<String, String> kafkaTemplate;

    public OrderIncomingProducer(OrderService orderService, KafkaTemplate<String, String> kafkaTemplate) {
        this.orderService = orderService;
        this.kafkaTemplate = kafkaTemplate;
    }

    public Order publishOrderRequest(OrderRequest request) {

        Order order = orderService.createOrderFromRequest(request);
        UUID orderId = order.getId();

        kafkaTemplate.send(
            KafkaConfig.ORDER_INCOMING_TOPIC,
            order.getId().toString(),
            orderId.toString()
        );
        System.out.println("Published order request: " + request);
        return order;
    }
}