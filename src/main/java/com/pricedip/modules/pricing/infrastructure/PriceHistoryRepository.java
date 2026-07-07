package com.pricedip.modules.pricing.infrastructure;

import com.pricedip.modules.pricing.domain.PriceHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {

    List<PriceHistory> findByProductIdAndCheckedAtAfterOrderByCheckedAtAsc(Long productId, Instant after);

    Optional<PriceHistory> findTopByProductIdOrderByCheckedAtDesc(Long productId);

    /** Lowest recorded price within the real-low window (excluding nothing - includes today's row if present). */
    @Query("""
            select min(h.price) from PriceHistory h
            where h.productId = :productId and h.checkedAt >= :since
            """)
    Optional<BigDecimal> findMinPriceSince(@Param("productId") Long productId, @Param("since") Instant since);

    /** Timestamp of the oldest data point in the window - used to require a minimum history span. */
    @Query("""
            select min(h.checkedAt) from PriceHistory h
            where h.productId = :productId and h.checkedAt >= :since
            """)
    Optional<Instant> findOldestCheckSince(@Param("productId") Long productId, @Param("since") Instant since);
}
