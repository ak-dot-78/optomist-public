package com.optomist.backend_app.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.optomist.backend_app.dto.OrderHistoryItem;
import com.optomist.backend_app.dto.OrderHistoryResponse;
import com.optomist.backend_app.model.Instrument;
import com.optomist.backend_app.model.Order;
import com.optomist.backend_app.model.User;
import com.optomist.backend_app.model.enums.Action;
import com.optomist.backend_app.model.enums.Market;
import com.optomist.backend_app.model.enums.OrderStatus;
import com.optomist.backend_app.repository.OrderRepository;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;

@Service
public class OrderHistoryService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderService orderService;

    public OrderHistoryResponse searchCurrentUserOrders(
            int page,
            int size,
            String instrument,
            Market market,
            Action action,
            OrderStatus status,
            String dateType,
            LocalDateTime fromDate,
            LocalDateTime toDate) {
        User user = orderService.getCurrentUserOrThrow();
        String normalizedDateType = "TRADED".equalsIgnoreCase(dateType) ? "TRADED" : "PLACED";
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Specification<Order> specification = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.equal(root.get("user").get("id"), user.getId()));

            if (instrument != null && !instrument.isBlank()) {
                Join<Order, Instrument> instrumentJoin = root.join("instrument");
                String pattern = "%" + instrument.toLowerCase() + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(instrumentJoin.get("ticker")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(instrumentJoin.get("name")), pattern)));
            }
            if (market != null) {
                predicates.add(criteriaBuilder.equal(root.get("instrument").get("market"), market));
            }
            if (action != null) {
                predicates.add(criteriaBuilder.equal(root.get("action"), action));
            }
            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }

            var datePath = "TRADED".equals(normalizedDateType)
                    ? root.<LocalDateTime>get("tradedAt")
                    : root.<LocalDateTime>get("placedAt");
            if (fromDate != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(datePath, fromDate));
            }
            if (toDate != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(datePath, toDate));
            }
            query.orderBy(criteriaBuilder.desc(root.get("placedAt")));
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
        Page<Order> result = orderRepository.findAll(specification, pageable);

        return new OrderHistoryResponse(
                result.getContent().stream().map(OrderHistoryItem::from).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }
}
