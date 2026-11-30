package com.optomist.backend_app.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.optomist.backend_app.model.Order;
import com.optomist.backend_app.model.enums.Market;
import com.optomist.backend_app.model.enums.OrderStatus;
import com.optomist.backend_app.repository.OrderRepository;
import com.optomist.backend_app.producer.OrderValidationProducer;

@Service
public class OrderScheduler {


    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderValidationProducer orderValidationProducer;

    @Scheduled(cron = "0 30 9 * * MON-FRI", zone = "America/New_York")
    public void processUSMarketOpenOrders() {

        List<Order> orders_to_process =
            orderRepository.findByStatus(OrderStatus.PENDING_MARKET_CLOSE);

        for (Order order : orders_to_process) {
            if (order.getInstrument().getMarket() == Market.US) {
                orderValidationProducer.publishOrderForValidation(order.getId());
            }
        }

    }

    @Scheduled(cron = "0 15 9 * * MON-FRI", zone = "Asia/Kolkata")
    public void processINMarketOpenOrders() {

        List<Order> orders_to_process =
            orderRepository.findByStatus(OrderStatus.PENDING_MARKET_CLOSE);

        for (Order order : orders_to_process) {
            if (order.getInstrument().getMarket() == Market.IN) {
                orderValidationProducer.publishOrderForValidation(order.getId());
            }
        }

    }
    
    @Scheduled(fixedDelay = 3_600_000) // every hour
    public void processLimitOrders() {

        List<Order> orders_to_process =
            orderRepository.findByStatusAndLimitPriceIsNotNull(OrderStatus.PENDING_LIMIT);

        for (Order order : orders_to_process) {
            orderValidationProducer.publishOrderForValidation(order.getId());
        }
    }

    @Scheduled(fixedDelay = 60_000) // every minute
    public void processScheduledOrders() {

        List<Order> orders_to_process = 
            orderRepository.findByStatusAndScheduledTradeTimeIsNotNull(OrderStatus.PENDING_SCHEDULED);

        for (Order order : orders_to_process) {
            orderValidationProducer.publishOrderForValidation(order.getId());
        }

    }

}
