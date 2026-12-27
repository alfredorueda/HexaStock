package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.persistence.PortfolioRepository;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link PortfolioLifecycleService}.
 *
 * <p>The repository is a Mockito mock, so no database is involved. The tests check
 * that the service saves new portfolios, reads them back and turns them into the
 * response records of the API.</p>
 */
@Tag("fast")
@DisplayName("PortfolioLifecycleService")
class PortfolioLifecycleServiceTest {

    private PortfolioRepository portfolios;
    private PortfolioLifecycleService service;

    @BeforeEach
    void setUp() {
        portfolios = mock(PortfolioRepository.class);
        service = new PortfolioLifecycleService(portfolios);
    }

    // ── createPortfolio ─────────────────────────────────────────────────

    @Nested
    @DisplayName("createPortfolio")
    class CreatePortfolio {

        @Test
        @DisplayName("should create portfolio and save it")
        @SpecificationRef(value = "US-01.AC-1", level = TestLevel.DOMAIN,
                feature = "create-portfolio.feature")
        void createsAndPersists() {
            CreatePortfolioResponse result = service.createPortfolio("Alice");

            ArgumentCaptor<Portfolio> saved = ArgumentCaptor.forClass(Portfolio.class);
            verify(portfolios).save(saved.capture());

            assertAll(
                    () -> assertNotNull(result),
                    () -> assertNotNull(result.id()),
                    () -> assertEquals("Alice", result.ownerName()),
                    () -> assertEquals(new BigDecimal("0.00"), result.cashBalance()),
                    () -> assertEquals("USD", result.currency()),
                    () -> assertEquals(result.id(), saved.getValue().getId()),
                    () -> assertEquals("Alice", saved.getValue().getOwnerName())
            );
        }
    }

    // ── getPortfolio ────────────────────────────────────────────────────

    @Nested
    @DisplayName("getPortfolio")
    class GetPortfolio {

        @Test
        @DisplayName("should return portfolio when found")
        @SpecificationRef(value = "US-02.AC-1", level = TestLevel.DOMAIN,
                feature = "get-portfolio.feature")
        void returnsExistingPortfolio() {
            Portfolio portfolio = Portfolio.create("Bob");
            portfolio.deposit(Money.of("250.00"));
            String id = portfolio.getId();

            when(portfolios.findById(id)).thenReturn(Optional.of(portfolio));

            PortfolioResponse result = service.getPortfolio(id);

            assertAll(
                    () -> assertEquals(id, result.id()),
                    () -> assertEquals("Bob", result.ownerName()),
                    () -> assertEquals(new BigDecimal("250.00"), result.balance()),
                    () -> assertEquals(portfolio.getCreatedAt(), result.createdAt())
            );
            verify(portfolios).findById(id);
        }

        @Test
        @DisplayName("should read without locking the portfolio")
        void readsWithoutLock() {
            Portfolio portfolio = Portfolio.create("Bob");
            String id = portfolio.getId();
            when(portfolios.findById(id)).thenReturn(Optional.of(portfolio));

            service.getPortfolio(id);

            verify(portfolios, never()).findByIdForUpdate(any());
        }

        @Test
        @DisplayName("should throw PortfolioNotFoundException when not found")
        @SpecificationRef(value = "US-02.AC-2", level = TestLevel.DOMAIN,
                feature = "get-portfolio.feature")
        void throwsWhenNotFound() {
            String id = "non-existent-id";
            when(portfolios.findById(id)).thenReturn(Optional.empty());

            assertThrows(PortfolioNotFoundException.class,
                    () -> service.getPortfolio(id));
        }
    }

    // ── getAllPortfolios ─────────────────────────────────────────────────

    @Nested
    @DisplayName("getAllPortfolios")
    class GetAllPortfolios {

        @Test
        @DisplayName("should return all portfolios from the repository")
        @SpecificationRef(value = "US-03.AC-1", level = TestLevel.DOMAIN,
                feature = "list-portfolios.feature")
        void returnsAllPortfolios() {
            var p1 = Portfolio.create("Alice");
            var p2 = Portfolio.create("Bob");
            when(portfolios.findAll()).thenReturn(List.of(p1, p2));

            List<PortfolioResponse> result = service.getAllPortfolios();

            assertEquals(2, result.size());
            assertEquals(List.of(p1.getId(), p2.getId()),
                    result.stream().map(PortfolioResponse::id).toList());
            verify(portfolios).findAll();
        }

        @Test
        @DisplayName("should return empty list when no portfolios exist")
        @SpecificationRef(value = "US-03.AC-2", level = TestLevel.DOMAIN,
                feature = "list-portfolios.feature")
        void returnsEmptyList() {
            when(portfolios.findAll()).thenReturn(List.of());

            List<PortfolioResponse> result = service.getAllPortfolios();

            assertTrue(result.isEmpty());
        }
    }
}
