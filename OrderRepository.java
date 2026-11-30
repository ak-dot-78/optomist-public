package com.optomist.backend_app.repository;
import com.optomist.backend_app.model.enums.OrderStatus;
import com.optomist.backend_app.model.User;
import com.optomist.backend_app.model.Order;
import java.util.UUID;
import java.util.List;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID>, JpaSpecificationExecutor<Order> {

	List<Order> findAllByUserId(User userId);

	List<Order> findByStatus(OrderStatus status);

	List<Order> findByStatusAndLimitPriceIsNotNull(OrderStatus status);

	List<Order> findByStatusAndScheduledTradeTimeIsNotNull(OrderStatus status);

}
