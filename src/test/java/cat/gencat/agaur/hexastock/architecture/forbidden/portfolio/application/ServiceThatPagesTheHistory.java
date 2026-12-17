package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.application;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** FORBIDDEN (rule 8): a service whose method speaks Spring Data. */
public interface ServiceThatPagesTheHistory {

    Page<String> history(Pageable pageable);
}
