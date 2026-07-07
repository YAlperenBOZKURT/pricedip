package com.pricedip.modules.extraction.infrastructure;

import com.pricedip.modules.extraction.domain.SelectorRule;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SelectorRuleRepository extends JpaRepository<SelectorRule, Long> {

    Optional<SelectorRule> findByDomain(String domain);
}
