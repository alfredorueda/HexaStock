package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** FORBIDDEN (rule 9): a service whose method speaks Spring Data. */
public interface ServiceThatPagesTheHistory {

    Page<String> history(Pageable pageable);
}
