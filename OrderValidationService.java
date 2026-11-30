package com.optomist.backend_app.service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import com.optomist.backend_app.dto.market_data.QuoteResponse;
import com.optomist.backend_app.model.Holding;
import com.optomist.backend_app.model.Instrument;
import com.optomist.backend_app.model.Order;
import com.optomist.backend_app.model.enums.Action;
import com.optomist.backend_app.model.enums.Currency;
import com.optomist.backend_app.model.enums.InstrumentType;
import com.optomist.backend_app.model.enums.Market;
import com.optomist.backend_app.model.enums.OrderStatus;
import com.optomist.backend_app.producer.OrderValidationProducer;
import com.optomist.backend_app.repository.HoldingRepository;
import com.optomist.backend_app.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class OrderValidationService {

    private static final Logger logger = LoggerFactory.getLogger(OrderValidationService.class);

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderValidationProducer orderValidationProducer;

    public void enqueueForValidation(Order order) {
        orderService.transitionOrThrow(order, OrderStatus.PENDING);
        orderRepository.save(order);
        orderService.publishOrderUpdate(order);

        // Publish only after commit so the validation consumer reads PENDING.
        UUID orderId = order.getId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                orderValidationProducer.publishOrderForValidation(orderId);
            }
        });
    }
    
}
