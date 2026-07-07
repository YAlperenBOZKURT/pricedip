package com.pricedip.modules.notification.infrastructure;

import com.pricedip.modules.notification.domain.Alert;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findByProductIdOrderBySentAtDesc(Long productId);
}
