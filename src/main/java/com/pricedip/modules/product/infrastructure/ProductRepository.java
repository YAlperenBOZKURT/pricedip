package com.pricedip.modules.product.infrastructure;

import com.pricedip.modules.product.domain.Product;
import com.pricedip.modules.product.domain.ProductStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByUrlHash(String urlHash);

    /**
     * Products the scheduler should fan out: active ones that were never
     * checked or whose last check is older than the interval cutoff.
     */
    @Query("""
            select p from Product p
            where p.status = :status
              and (p.lastCheckedAt is null or p.lastCheckedAt < :cutoff)
            """)
    List<Product> findDueForCheck(@Param("status") ProductStatus status, @Param("cutoff") Instant cutoff);
}
