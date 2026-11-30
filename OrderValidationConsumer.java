package com.optomist.backend_app.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.optomist.backend_app.config.KafkaConfig;
import java.util.UUID;
import com.optomist.backend_app.model.Order;
import com.optomist.backend_app.model.enums.OrderStatus;
import com.optomist.backend_app.repository.OrderRepository;
import com.optomist.backend_app.producer.OrderExecutionProducer;
import com.optomist.backend_app.service.OrderService;

@Component
public class OrderValidationConsumer {

    private static final Logger logger = LoggerFactory.getLogger(OrderValidationConsumer.class);
    private final OrderRepository orderRepository;
    private final OrderExecutionProducer executionProducer;
    private final OrderService orderService;

    public OrderValidationConsumer(OrderRepository orderRepository, OrderExecutionProducer executionProducer, OrderService orderService) {
        this.orderRepository = orderRepository;
        this.executionProducer = executionProducer;
        this.orderService = orderService;
    }

    @KafkaListener(
        topics = KafkaConfig.ORDER_VALIDATION_TOPIC,
        groupId = KafkaConfig.VALIDATION_CONSUMER_GROUP
    )
    @Transactional
    public void consume(String orderIdString) {
        UUID orderId = UUID.fromString(orderIdString);
        try {
            Order order = orderService.getOrderDirect(orderId);
            logger.info("Consuming order validation event for order: {}", order.getId());

            // Check if the order is in a pending state before validation
            if (order.getStatus() != OrderStatus.PENDING
                    && order.getStatus() != OrderStatus.PENDING_MARKET_CLOSE
                    && order.getStatus() != OrderStatus.PENDING_SCHEDULED
                    && order.getStatus() != OrderStatus.PENDING_LIMIT) {
                logger.info("Order is not in a pending state: orderId={} status={}", order.getId(), order.getStatus());
                return;
            }

            // ready is necessary because the order could have been parked into pending state and needs re-validation
            boolean ready = orderService.validateOrderForExecution(order);
            if (!ready) {
                logger.info("Order is not ready for execution: orderId={} status={}", order.getId(), order.getStatus());
                return;
            }
            logger.info("Order validation passed: orderId={} action={}",
                order.getId(), order.getAction());

            orderService.transitionOrThrow(order, OrderStatus.VALIDATED);
            orderRepository.save(order);
            orderService.publishOrderUpdate(order);

            logger.info("Order validated and enqueued for execution: {}", order.getId());
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    executionProducer.publishOrderForExecution(order);
                }
            });

        } catch (Exception e) {
            Order order = orderService.getOrderDirect(orderId);
            logger.error("Order validation failed: orderId={} reason={}",
                    order.getId(), e.getMessage(), e);
            orderService.transitionOrThrow(
                    order,
                    OrderStatus.REJECTED,
                    orderService.businessRejectionReason(e));
            orderRepository.save(order);
            orderService.publishOrderUpdate(order);
        }
    }
}
