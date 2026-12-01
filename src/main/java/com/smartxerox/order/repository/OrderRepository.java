package com.smartxerox.order.repository;

import com.smartxerox.order.entity.OrderRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<OrderRecord, UUID> {
    List<OrderRecord> findByShopIdOrderByCreatedAtDesc(UUID shopId);
}
