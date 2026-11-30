package com.optomist.backend_app.repository;

import com.optomist.backend_app.model.Holding;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HoldingRepository extends JpaRepository<Holding, UUID> {
    List<Holding> findAllByOrderUserId(UUID userId);

    List<Holding> findAllByOrderUserIdAndPurchaseAtGreaterThanEqual(UUID userId, LocalDateTime since);

    Optional<Holding> findByOrderId(UUID orderId);
}