package com.optomist.backend_app.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import com.optomist.backend_app.service.OrderService;
import com.optomist.backend_app.service.OrderHistoryService;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cglib.core.Local;

import com.optomist.backend_app.producer.OrderIncomingProducer;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;

import com.optomist.backend_app.dto.OrderRequest;
import com.optomist.backend_app.dto.OrderResponse;
import com.optomist.backend_app.dto.AdminOrderUpdateRequest;
import com.optomist.backend_app.dto.OrderHistoryResponse;
import com.optomist.backend_app.model.Order;
import com.optomist.backend_app.model.enums.Action;
import com.optomist.backend_app.model.enums.Market;
import com.optomist.backend_app.model.enums.OrderStatus;


import java.util.List;
import java.util.UUID;
import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController

@RequestMapping("/api/orders")
@Validated
public class OrderController {

    @Autowired 
    private OrderService orderService;

    @Autowired
    private OrderHistoryService orderHistoryService;

    @Autowired
    private OrderIncomingProducer orderIncomingProducer;

    @GetMapping
    public ResponseEntity<List<Order>> getAllOrders(){
        return ResponseEntity.ok(orderService.getAllOrders());
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<List<Order>> getAllUserOrders(@PathVariable UUID id){
        return ResponseEntity.ok(orderService.getAllUserOrders(id));
    }

    @GetMapping("/history")
    public ResponseEntity<OrderHistoryResponse> getCurrentUserOrderHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(required = false) String instrument,
            @RequestParam(required = false) Market market,
            @RequestParam(required = false) Action action,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "PLACED") String dateType,
            @RequestParam(required = false) LocalDateTime fromDate,
            @RequestParam(required = false) LocalDateTime toDate) {
        return ResponseEntity.ok(orderHistoryService.searchCurrentUserOrders(
                page, size, instrument, market, action, status, dateType, fromDate, toDate));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrder(@PathVariable UUID id){
        return ResponseEntity.ok(orderService.getOrder(id));
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request){
        Order order = orderIncomingProducer.publishOrderRequest(request);      
        return ResponseEntity.status(HttpStatus.ACCEPTED)
        .body(new OrderResponse(order.getStatus(), order, "Order received"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Order> updateOrder(@PathVariable UUID id, @Valid @RequestBody OrderRequest request){
        return ResponseEntity.ok(orderService.updateOrder(id, request));
    }

    @PutMapping("/{id}/admin")
    public ResponseEntity<Order> updateOrderAsAdmin(
            @PathVariable UUID id,
            @RequestBody AdminOrderUpdateRequest request) {
        return ResponseEntity.ok(orderService.updateOrderAsAdmin(id, request));
    }

    @PostMapping("/cash-deposit")
    public ResponseEntity<OrderResponse> addCashDeposit(@Valid @RequestBody OrderRequest request){
        Order order = orderIncomingProducer.publishOrderRequest(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
            .body(new OrderResponse(order.getStatus(), order, "Cash deposit received"));
    }
    
}
