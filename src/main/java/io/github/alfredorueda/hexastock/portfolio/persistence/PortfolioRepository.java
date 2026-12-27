package io.github.alfredorueda.hexastock.portfolio.persistence;

import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Loads and saves portfolios. Their holdings and lots come along by cascade.
 *
 * <p>{@code findById} and {@code findAll} (from {@link JpaRepository}) are for reading.
 * Before <em>changing</em> a portfolio, a service uses {@link #findByIdForUpdate(String)}.</p>
 */
public interface PortfolioRepository extends JpaRepository<Portfolio, String> {

    /**
     * Finds a portfolio and locks its row until the transaction ends
     * ({@code SELECT ... FOR UPDATE}).
     *
     * <p>Two requests that change the same portfolio at the same time (two purchases,
     * a deposit and a withdrawal...) then run one after the other: the second one waits
     * and reads the balance the first one left. Without the lock both could read the same
     * old balance, and one of the changes would be lost.</p>
     *
     * @param id the portfolio id
     * @return the locked portfolio, or empty if there is none with that id
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Portfolio p WHERE p.id = :id")
    Optional<Portfolio> findByIdForUpdate(@Param("id") String id);
}
