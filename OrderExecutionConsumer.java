package com.optomist.backend_app.consumer;

import com.optomist.backend_app.service.MarketDataService;
import com.optomist.backend_app.service.OrderExecutionService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.optomist.backend_app.config.KafkaConfig;
import java.math.BigDecimal;
import java.util.UUID;
import com.optomist.backend_app.model.Order;
import com.optomist.backend_app.model.enums.OrderStatus;
import com.optomist.backend_app.repository.OrderRepository;
import com.optomist.backend_app.service.OrderService;

@Component
public class OrderExecutionConsumer {

    private static final Logger logger = LoggerFactory.getLogger(OrderExecutionConsumer.class);
    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final OrderExecutionService orderExecutionService;
    private final MarketDataService marketDataService;

    public OrderExecutionConsumer(OrderRepository orderRepository, OrderService orderService, OrderExecutionService orderExecutionService, MarketDataService marketDataService) {
        this.orderRepository = orderRepository;
        this.orderService = orderService;
        this.orderExecutionService = orderExecutionService;
        this.marketDataService = marketDataService;
    }

    @KafkaListener(
        topics = KafkaConfig.ORDER_EXECUTION_TOPIC,
        groupId = KafkaConfig.EXECUTION_CONSUMER_GROUP
    )
    @Transactional
    public void consume(String orderIdString) {
        UUID orderId = UUID.fromString(orderIdString);
        try {
            Order order = orderService.getOrderDirect(orderId);
                logger.info("Starting order execution: orderId={} action={}",
                    order.getId(), order.getAction());

            if (order.getStatus() != OrderStatus.VALIDATED) {
                throw new RuntimeException(
                    "Order not in validated state, cannot execute: " + order.getId()
                );
            }

            BigDecimal executionPrice = switch (order.getAction()) {
                case BUY_NOW, SELL_NOW, ADD -> order.getInitialPrice();
                case BUY_LATER, SELL_LATER, BUY_LIMIT, SELL_LIMIT, TRANSFER ->
                        marketDataService.getLivePrice(order.getInstrument());
            };

            orderExecutionService.settleOrder(order, executionPrice);
                logger.info("Order execution succeeded: orderId={} executionPrice={}",
                    order.getId(), executionPrice);

            orderService.transitionOrThrow(order, OrderStatus.SUCCESSFUL);
            orderRepository.save(order);
            orderService.publishOrderUpdate(order);

        } catch (Exception e) {
            Order order = orderService.getOrderDirect(orderId);
                logger.error("Order execution failed: orderId={} reason={}",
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
