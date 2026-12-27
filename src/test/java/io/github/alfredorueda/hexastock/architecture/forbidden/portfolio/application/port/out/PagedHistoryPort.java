package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application.port.out;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** FORBIDDEN (rule 3): an outbound port that speaks Spring Data instead of the domain's language. */
public interface PagedHistoryPort {

    Page<String> history(Pageable pageable);
}
