package com.optomist.backend_app.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.time.DayOfWeek;
import java.util.UUID;
import com.optomist.backend_app.model.enums.Action;
import com.optomist.backend_app.model.enums.Market;
import com.optomist.backend_app.model.enums.OrderStatus;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.optomist.backend_app.dto.OrderRequest;
import com.optomist.backend_app.dto.OrderResponse;
import com.optomist.backend_app.dto.OrderStatusUpdate;
import com.optomist.backend_app.dto.AdminOrderUpdateRequest;
import com.optomist.backend_app.repository.HoldingRepository;
import com.optomist.backend_app.repository.InstrumentRepository;
import com.optomist.backend_app.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.optomist.backend_app.repository.UserRepository;
import com.optomist.backend_app.model.User;
import com.optomist.backend_app.model.enums.Currency;
import com.optomist.backend_app.model.enums.InstrumentType;
import com.optomist.backend_app.model.enums.Market;
import com.optomist.backend_app.model.enums.OrderStatus;
import com.optomist.backend_app.model.Holding;
import com.optomist.backend_app.model.Instrument;
import com.optomist.backend_app.model.Order;
import com.optomist.backend_app.producer.OrderValidationProducer;
import java.util.List;
import java.util.NoSuchElementException;
import java.math.BigDecimal;

@Service
public class OrderService {

    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);

    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MarketDataService marketDataService;

    @Autowired
    private InstrumentService instrumentService;

    @Autowired
    private OrderValidationProducer orderValidationProducer;   

    public List<Order> getAllOrders() {
        enforceAdmin();
        List<Order> orders = orderRepository.findAll();

        return orders;
    }

    public Order getOrder(UUID id) {
        enforceSelfOrAdmin(id);

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        return order;
    }

    // For internal async operations (Kafka consumers, scheduled tasks) - bypasses auth checks
    public Order getOrderDirect(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    public List<Order> getAllUserOrders(UUID id) {
        enforceSelfOrAdmin(id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        return orderRepository.findAllByUserId(user);
    }

    public Order updateOrder(UUID id, OrderRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order payload is required");
        }

        Order existingOrder = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        enforceSelfOrAdmin(existingOrder.getUser().getId());

        if (request.instrument() != null) {
            Instrument instrument = instrumentService.getOrCreateInstrument(request.instrument());
            existingOrder.setInstrument(instrument);
        }

        existingOrder.setQuantity(request.quantity());

        if (request.action() != null) {
            existingOrder.setAction(request.action());
        }

        existingOrder.setTradedAt(LocalDateTime.now());

        orderRepository.save(existingOrder);
        
        return existingOrder;
    }

    public Order updateOrderAsAdmin(UUID id, AdminOrderUpdateRequest request) {
        enforceAdmin();
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order payload is required");
        }

        Order existingOrder = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        if (request.status() != null) {
            if (request.status() != OrderStatus.CANCELED) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Administrators may only change an order status to CANCELED");
            }
            if (existingOrder.getStatus() != OrderStatus.PENDING
                    && existingOrder.getStatus() != OrderStatus.PROCESSING) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Only PENDING or PROCESSING orders can be canceled");
            }
            existingOrder.setStatus(OrderStatus.CANCELED);
        }
        if (request.error() != null) {
            existingOrder.setError(nullableText(request.error()));
        }
        if (request.notes() != null) {
            existingOrder.setNotes(nullableText(request.notes()));
        }

        return orderRepository.save(existingOrder);
    }

    private String nullableText(String value) {
        return value.trim().isEmpty() ? null : value;
    }

    private void enforceAdmin() {
        User currentUser = getCurrentUserOrThrow();
        boolean isAdmin = currentUser.getRole() != null
                && "admin".equalsIgnoreCase(currentUser.getRole().name());
        if (!isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator access is required");
        }
    }

    private void enforceSelfOrAdmin(UUID targetUserId) {
        User currentUser = getCurrentUserOrThrow();
        boolean isAdmin = currentUser.getRole() != null && "admin".equalsIgnoreCase(currentUser.getRole().name());
        if (!isAdmin && !currentUser.getId().equals(targetUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only access your own user record");
        }
    }

    public User getCurrentUserOrThrow() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User is not authenticated");
        }

        User currentUser = userRepository.findByEmail(authentication.getName());
        if (currentUser == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Authenticated user not found");
        }

        return currentUser;
    }

    public User getUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));
    }

    private OrderResponse toOrderResponse(Order order) {
        return new OrderResponse(
                order.getStatus(),
                order,
                "Order created successfully");
    }

    public boolean validateOrderForExecution(Order order) {
        switch (order.getAction()) {
            case ADD, TRANSFER -> {
                return true;
            }
            case BUY_NOW, SELL_NOW -> {
                if (!validateTime(order)) {
                    return false;
                }
                if (order.getAction() == Action.BUY_NOW) {
                    validateCash(order, order.getInitialPrice());
                } else {
                    validateHoldings(order);
                }
                return true;
            }
            case BUY_LIMIT, SELL_LIMIT -> {
                return validateLimitOrder(order);
            }
            case BUY_LATER, SELL_LATER -> {
                return validateScheduledOrder(order);
            }
        }
        throw new IllegalArgumentException("Unexpected value: " + order.getAction());
    }

    private boolean validateScheduledOrder(Order order) {
        if (order.getScheduledTradeTime() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Scheduled trade time is required");
        }

        Instrument instrument = order.getInstrument();
        if (instrument == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Instrument is required");
        }

        ZonedDateTime scheduledTime = order.getScheduledTradeTime().atZone(ZoneId.of("UTC"));
        if (!validateTime(order, scheduledTime)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "market is closed at the scheduled trade time");
        }

        if (ZonedDateTime.now(ZoneId.of("UTC")).isBefore(scheduledTime)) {
            parkOrder(order, OrderStatus.PENDING_SCHEDULED);
            return false;
        }

        validateResources(order, marketDataService.getLivePrice(order.getInstrument()));
        return true;
    }

    private boolean validateLimitOrder(Order order) {
        if (order.getLimitPrice() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limit price is required");
        }

        Instrument instrument = order.getInstrument();
        if (instrument == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Instrument is required");
        }

        if (!validateTime(order)) {
            return false;
        }
        logger.info("Completed validating time");
        BigDecimal livePrice = marketDataService.getLivePrice(order.getInstrument());
        logger.info("Retrieved live price: {}", livePrice);
        boolean limitReached = order.getAction() == Action.SELL_LIMIT
                ? livePrice.compareTo(order.getLimitPrice()) >= 0
                : livePrice.compareTo(order.getLimitPrice()) <= 0;

        if (!limitReached) {
            logger.info("Limit not reached for order: {}", order.getId());
            parkOrder(order, OrderStatus.PENDING_LIMIT);
            return false;
        }

        logger.info("Limit reached for order: {}", order.getId());
        validateResources(order, livePrice);
        return true;
    }

    private void parkOrder(Order order, OrderStatus status) {
        if (order.getStatus() != status) {
            transitionOrThrow(order, status);
            orderRepository.save(order);
        }
    }

    private void validateResources(Order order, BigDecimal price) {
        if (order.getAction() == Action.BUY_LIMIT || order.getAction() == Action.BUY_LATER) {
            validateCash(order, price);
        } else if (order.getAction() == Action.SELL_LIMIT || order.getAction() == Action.SELL_LATER) {
            validateHoldings(order);
        }
    }

    private void validateCash(Order order, BigDecimal price) {
        BigDecimal requiredCash = price.multiply(order.getQuantity());

        List<Holding> holdings = holdingRepository.findAllByOrderUserId(order.getUser().getId());
        BigDecimal availableCash = BigDecimal.ZERO;

        for (Holding holding : holdings) {
            if (holding.getInstrument().getType() == InstrumentType.CASH
                    && holding.getOrder().getCurrency() == order.getCurrency()) {
                availableCash = availableCash.add(holding.getPurchasePrice().multiply(holding.getQuantity()));
            }
        }

        if (availableCash.compareTo(requiredCash) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient funds. Available: " + availableCash + ", Required: " + requiredCash);
        }
    }

    private void validateHoldings(Order order) {
        if (order.getHoldingId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Holding is required for sell orders");
        }

        Holding holding = holdingRepository.findById(order.getHoldingId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected holding not found: " + order.getHoldingId()));

        if (!holding.getOrder().getUser().getId().equals(order.getUser().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Selected holding does not belong to the order user");
        }

        if (!holding.getInstrument().getId().equals(order.getInstrument().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected holding does not match the order instrument");
        }

        if (holding.getQuantity().compareTo(order.getQuantity()) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected holding quantity is insufficient. Available: "
                            + holding.getQuantity() + ", Required: " + order.getQuantity());
        }
    }

    private boolean validateTime(Order order) {
        return validateTime(order, ZonedDateTime.now(ZoneId.of("UTC")));
    }

    private boolean validateTime(Order order, ZonedDateTime timeUTC) {
        DayOfWeek dayOfWeek = timeUTC.getDayOfWeek();
        LocalTime currentTimeUTC = timeUTC.toLocalTime();
        Market market = order.getInstrument().getMarket();

        if (dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY) {
            parkOrder(order, OrderStatus.PENDING_MARKET_CLOSE);
            return false;
        }

        if (market == Market.US) {
            LocalTime marketOpen = timeUTC.withHour(13).withMinute(30).toLocalTime();
            LocalTime marketClose = timeUTC.withHour(20).withMinute(0).toLocalTime();

            if (currentTimeUTC.isBefore(marketOpen) || currentTimeUTC.isAfter(marketClose)) {
                parkOrder(order, OrderStatus.PENDING_MARKET_CLOSE);
                return false;
            }
        } else if (market == Market.IN) {
            LocalTime marketOpen = timeUTC.withHour(3).withMinute(45).toLocalTime();
            LocalTime marketClose = timeUTC.withHour(10).withMinute(0).toLocalTime();

            if (currentTimeUTC.isBefore(marketOpen) || currentTimeUTC.isAfter(marketClose)) {
                parkOrder(order, OrderStatus.PENDING_MARKET_CLOSE);
                return false;
            }
        } else if (market == Market.FX || market == Market.CRYPTO) {
            return true;
        } else {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported market: " + market);
        }

        return true;
    }

    public void transitionOrThrow(Order order, OrderStatus nextStatus) {
        transitionOrThrow(order, nextStatus, null);
    }

    public void transitionOrThrow(Order order, OrderStatus nextStatus, String rejectionReason) {
        if (order == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order is required");
        }

        if (nextStatus == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Next status is required");
        }

        OrderStatus currentStatus = order.getStatus();

        if (currentStatus == null) {
            if (nextStatus != OrderStatus.PROCESSING) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Initial status must be processing");
            }
            order.setStatus(nextStatus);
                logger.info("Order status changed: orderId={} from={} to={}", order.getId(), currentStatus, nextStatus);
            return;
        }

        boolean allowed = canTransition(currentStatus, nextStatus);

        if (!allowed) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order status transition: " + currentStatus + " -> " + nextStatus);
        }

        order.setStatus(nextStatus);
        if (nextStatus == OrderStatus.REJECTED) {
            order.setError(nullableText(
                    rejectionReason == null || rejectionReason.isBlank()
                            ? "Order rejected"
                            : rejectionReason));
        }
        logger.info("Order status changed: orderId={} from={} to={}",
        order.getId(), currentStatus, nextStatus);
    }

    public String businessRejectionReason(Exception exception) {
        String reason = exception.getMessage();
        if (reason == null) {
            return "The order could not be completed at this time.";
        }

        String normalizedReason = reason.toLowerCase();
        if (normalizedReason.contains("insufficient funds")
                || normalizedReason.contains("insufficient")
                || normalizedReason.contains("cash")) {
            return "There were not enough available funds to complete this order.";
        }
        if (normalizedReason.contains("holding")) {
            return "The selected investment was no longer available in the required quantity.";
        }
        if (normalizedReason.contains("market is closed")
                || normalizedReason.contains("market closed")) {
            return "The order could not be processed because the market was closed.";
        }
        if (normalizedReason.contains("required")
                || normalizedReason.contains("not found")
                || normalizedReason.contains("does not match")) {
            return "Some of the information needed to complete this order was unavailable.";
        }
        if (normalizedReason.contains("not implemented")) {
            return "This type of order is not currently available.";
        }
        return "The order could not be completed at this time.";
    }

    private boolean canTransition(OrderStatus currentStatus, OrderStatus newStatus) {
        return switch (currentStatus) {
            case PROCESSING -> newStatus == OrderStatus.PENDING;
            case PENDING -> newStatus == OrderStatus.VALIDATED
                    || newStatus == OrderStatus.PENDING_MARKET_CLOSE
                    || newStatus == OrderStatus.PENDING_SCHEDULED
                    || newStatus == OrderStatus.PENDING_LIMIT
                    || newStatus == OrderStatus.REJECTED;
            case PENDING_MARKET_CLOSE, PENDING_SCHEDULED, PENDING_LIMIT -> newStatus == OrderStatus.VALIDATED
                    || newStatus == OrderStatus.REJECTED;
            case VALIDATED -> newStatus == OrderStatus.SUCCESSFUL
                    || newStatus == OrderStatus.REJECTED;
            default -> false;
        };
    }

    public Order createOrderFromRequest(OrderRequest request) {
        if (isSellAction(request.action()) && request.holdingId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Holding is required for sell orders");
        }

        Order order = new Order();
        order.setUser(getUserOrThrow(request.userId()));

        Instrument instrument = instrumentService.getOrCreateInstrument(request.instrument());
        order.setInstrument(instrument);

        BigDecimal initialPrice = request.action() == Action.ADD ? BigDecimal.ONE : marketDataService.getLivePrice(instrument);

        order.setQuantity(request.quantity());
        order.setAction(request.action());
        order.setCurrency(request.currency());
        order.setInitialPrice(initialPrice);
        order.setPlacedAt(LocalDateTime.now());
        order.setStatus(OrderStatus.PROCESSING);
        order.setScheduledTradeTime(request.scheduledTradeTime());
        order.setLimitPrice(request.limitPrice());
        order.setHoldingId(request.holdingId());
        orderRepository.save(order);
        publishOrderUpdate(order);
        return order;
    }

    private boolean isSellAction(Action action) {
        return action == Action.SELL_NOW
                || action == Action.SELL_LATER
                || action == Action.SELL_LIMIT;
    }

    public void createBuyPosition(Order order, BigDecimal executionPrice) {
        Holding holding = new Holding();
        holding.setOrder(order);
        holding.setInstrument(order.getInstrument());
        holding.setQuantity(order.getQuantity());
        holding.setPurchasePrice(executionPrice);
        holding.setPurchaseAt(LocalDateTime.now());
        holdingRepository.save(holding);
        logger.info("Buy position created: orderId={} quantity={} price={}",
                order.getId(), order.getQuantity(), executionPrice);
    }

    public void reduceSellingPosition(Order order, BigDecimal executionPrice) {
        Holding holding = holdingRepository.findById(order.getHoldingId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected holding not found: " + order.getHoldingId()));

        if (!holding.getOrder().getUser().getId().equals(order.getUser().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Selected holding does not belong to the order user");
        }

        if (!holding.getInstrument().getId().equals(order.getInstrument().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected holding does not match the order instrument");
        }

        if (holding.getQuantity().compareTo(order.getQuantity()) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected holding quantity is insufficient");
        }

        if (holding.getQuantity().compareTo(order.getQuantity()) == 0) {
            holdingRepository.delete(holding);
        } else {
            holding.setQuantity(holding.getQuantity().subtract(order.getQuantity()));
            holdingRepository.save(holding);
        }
    }

    public void publishOrderUpdate(Order order) {
        messagingTemplate.convertAndSendToUser(
            order.getUser().getEmail(),
            "/queue/orders",
            new OrderStatusUpdate(
                order.getId(),
                order.getStatus(),
                order.getFinalPrice(),
                order.getTradedAt()
            )
        );
    }
}
