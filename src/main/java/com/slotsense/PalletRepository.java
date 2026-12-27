package com.slotsense;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PalletRepository extends JpaRepository<Pallet, Long> {
    List<Pallet> findByQuantityGreaterThanOrderById(int quantity);

    // Oldest pallet first
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Pallet> findByProductIdAndBinIdAndQuantityGreaterThanOrderById(Long productId, Long binId, int quantity);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Pallet> findByLpn(String lpn);

    @Query("select p.product.id from Pallet p where p.lpn = :lpn")
    Optional<Long> productIdOf(@Param("lpn") String lpn);
}
