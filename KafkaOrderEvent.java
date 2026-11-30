package com.optomist.backend_app.dto;

import com.optomist.backend_app.model.Order;
import com.optomist.backend_app.model.enums.OrderEventAction;

public class KafkaOrderEvent {

    private Order order;
    private OrderEventAction orderEventAction;
    private long timestamp;

    // Default constructor for Jackson deserialization
    public KafkaOrderEvent() {
    }

    public KafkaOrderEvent(Order order, OrderEventAction orderEventAction, long timestamp) {
        this.order = order;
        this.orderEventAction = orderEventAction;
        this.timestamp = timestamp;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public OrderEventAction getOrderEventAction() {
        return orderEventAction;
    }

    public void setOrderEventAction(OrderEventAction orderEventAction) {
        this.orderEventAction = orderEventAction;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
