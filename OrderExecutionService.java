package com.optomist.backend_app.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.optomist.backend_app.dto.InstrumentRequest;
import com.optomist.backend_app.model.Holding;
import com.optomist.backend_app.model.Instrument;
import com.optomist.backend_app.model.Order;
import com.optomist.backend_app.model.enums.Currency;
import com.optomist.backend_app.model.enums.InstrumentType;
import com.optomist.backend_app.model.enums.Market;
import com.optomist.backend_app.repository.HoldingRepository;
import com.optomist.backend_app.repository.OrderRepository;

@Service
public class OrderExecutionService {

    private static final Logger logger = LoggerFactory.getLogger(OrderExecutionService.class);

    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderService orderService;

    @Autowired
    private InstrumentService instrumentService;

    private void addCash(Order order) {
        Holding cashHolding = findCashHolding(order.getUser().getId(), order.getCurrency());

        if (cashHolding == null) {
            cashHolding = new Holding();
            cashHolding.setOrder(order);
            cashHolding.setInstrument(getCashInstrument(order));
            cashHolding.setQuantity(order.getQuantity());
            cashHolding.setPurchasePrice(BigDecimal.ONE);
            cashHolding.setPurchaseAt(LocalDateTime.now());
        } else {
            cashHolding.setQuantity(cashHolding.getQuantity().add(order.getQuantity()));
        }

        holdingRepository.save(cashHolding);
        logger.info("Cash holding increased: orderId={} amount={} ticker={}-CASH",
            order.getId(), order.getQuantity(), order.getCurrency());
    }

    private void deductCash(Order order, BigDecimal executionPrice) {
        BigDecimal requiredCash = executionPrice.multiply(order.getQuantity());
        Holding cashHolding = findCashHolding(order.getUser().getId(), order.getCurrency());

        if (cashHolding == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    order.getCurrency() + " cash holding not found for order: " + order.getId());
        }

        BigDecimal cashValue = cashHolding.getPurchasePrice().multiply(cashHolding.getQuantity());
        if (cashValue.compareTo(requiredCash) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient " + order.getCurrency() + " cash for order: " + order.getId());
        }

        BigDecimal cashQuantityToDeduct = requiredCash.divide(
                cashHolding.getPurchasePrice(), 4, java.math.RoundingMode.HALF_UP);
        cashHolding.setQuantity(cashHolding.getQuantity().subtract(cashQuantityToDeduct));
        holdingRepository.save(cashHolding);

        logger.info("Cash holding reduced: orderId={} amount={} ticker={}-CASH",
                order.getId(), requiredCash, order.getCurrency());
    }

    private Instrument getCashInstrument(Order order) {
        Currency currency = order.getCurrency();
        return instrumentService.getOrCreateInstrument(
                new InstrumentRequest(
                        currency + "-CASH",
                        InstrumentType.CASH,
                        order.getInstrument().getMarket(),
                        currency + " Cash"));
    }

    private Holding findCashHolding(UUID userid, Currency currency) {
        String cashTicker = String.format("%s-CASH", currency);
        return holdingRepository.findAllByOrderUserId(userid)
                .stream()
                .filter(holding -> holding.getInstrument() != null
                        && holding.getInstrument().getType() == InstrumentType.CASH
                        && cashTicker.equals(holding.getInstrument().getTicker()))
                .findFirst()
                .orElse(null);
    }

    private void settleTransfer(Order order, BigDecimal executionPrice) {
        order.setQuantity(order.getQuantity().divide(executionPrice, 4, java.math.RoundingMode.HALF_UP));
        deductCash(order, executionPrice);
        orderService.createBuyPosition(order, executionPrice);
    }

    private void convertFxSaleProceeds(Order order, BigDecimal executionPrice) {
        order.setQuantity(order.getQuantity().multiply(executionPrice).setScale(4, java.math.RoundingMode.HALF_UP));
    }

    public void settleOrder(Order order, BigDecimal executionPrice) {
        if (executionPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Execution price must be greater than 0");
        }

        order.setFinalPrice(executionPrice);
        order.setTradedAt(LocalDateTime.now());
        orderRepository.save(order);
        orderService.publishOrderUpdate(order);

        switch (order.getAction()) {
            case ADD -> addCash(order);
            case TRANSFER -> settleTransfer(order, executionPrice);
            case BUY_NOW, BUY_LATER, BUY_LIMIT -> {
                deductCash(order, executionPrice);
                orderService.createBuyPosition(order, executionPrice);
            }
            case SELL_NOW, SELL_LATER, SELL_LIMIT -> {
                orderService.reduceSellingPosition(order, executionPrice);
                if (order.getInstrument().getMarket() == Market.FX) {
                    convertFxSaleProceeds(order, executionPrice);
                }
                addCash(order);
            }
            default -> throw new IllegalArgumentException("Unexpected value: " + order.getAction());
        }
    }
  
}