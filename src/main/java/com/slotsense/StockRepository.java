package com.slotsense;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface StockRepository extends JpaRepository<Stock, Long> {
    Optional<Stock> findByProductIdAndBinId(Long productId, Long binId);

    // Locks the rows so two orders cannot take the same units
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Stock> findByProductIdAndQuantityGreaterThanOrderByBinDistance(Long productId, int quantity);
}
