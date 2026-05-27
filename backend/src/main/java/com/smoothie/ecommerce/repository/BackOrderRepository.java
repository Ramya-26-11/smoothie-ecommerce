package com.smoothie.ecommerce.repository;

import com.smoothie.ecommerce.model.BackOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BackOrderRepository extends JpaRepository<BackOrder, Long> {
    List<BackOrder> findByProductIdAndStatus(Long productId, BackOrder.BackOrderStatus status);
    List<BackOrder> findByStatus(BackOrder.BackOrderStatus status);
}
