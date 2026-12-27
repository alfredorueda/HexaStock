package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link PortfolioLifecycleService}.
 *
 * <p>The outgoing port ({@link PortfolioPort}) is mocked so no I/O takes place.
 * Tests verify orchestration logic: correct delegation to the port and proper
 * exception handling.</p>
 */
@Tag("fast")
@DisplayName("PortfolioLifecycleService")
class PortfolioLifecycleServiceTest {

    private static final UserId ALICE = UserId.of("user-alice");

    private PortfolioPort portfolioPort;
    private PortfolioLifecycleService service;

    @BeforeEach
    void setUp() {
        portfolioPort = mock(PortfolioPort.class);
        service = new PortfolioLifecycleService(portfolioPort);
    }

    // ── createPortfolio ─────────────────────────────────────────────────

    @Nested
    @DisplayName("createPortfolio")
    class CreatePortfolio {

        @Test
        @DisplayName("should create portfolio and delegate to port")
        @SpecificationRef(value = "US-01.AC-1", level = TestLevel.DOMAIN,
                feature = "create-portfolio.feature")
        void createsAndPersists() {
            Portfolio result = service.createPortfolio(ALICE, "Savings");

            assertAll(
                    () -> assertNotNull(result),
                    () -> assertNotNull(result.getId()),
                    () -> assertEquals(ALICE, result.getOwner()),
                    () -> assertEquals("Savings", result.getName())
            );
            verify(portfolioPort).createPortfolio(result);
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
            Portfolio portfolio = Portfolio.create(ALICE, "Savings");
            PortfolioId id = portfolio.getId();

            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));

            Portfolio result = service.getPortfolio(ALICE, id);

            assertSame(portfolio, result);
            verify(portfolioPort).getPortfolioById(id);
        }

        @Test
        @DisplayName("should throw PortfolioNotFoundException when not found")
        @SpecificationRef(value = "US-02.AC-2", level = TestLevel.DOMAIN,
                feature = "get-portfolio.feature")
        void throwsWhenNotFound() {
            PortfolioId id = PortfolioId.of("non-existent-id");
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.empty());

            assertThrows(PortfolioNotFoundException.class,
                    () -> service.getPortfolio(ALICE, id));
        }
    }

    // ── getPortfolios ─────────────────────────────────────────────────

    @Nested
    @DisplayName("getPortfolios")
    class GetPortfolios {

        @Test
        @DisplayName("should return every portfolio of the user")
        @SpecificationRef(value = "US-03.AC-1", level = TestLevel.DOMAIN,
                feature = "list-portfolios.feature")
        void returnsEveryPortfolioOfTheUser() {
            var p1 = Portfolio.create(ALICE, "Savings");
            var p2 = Portfolio.create(ALICE, "Savings");
            when(portfolioPort.getPortfoliosOf(ALICE)).thenReturn(List.of(p1, p2));

            List<Portfolio> result = service.getPortfolios(ALICE);

            assertEquals(2, result.size());
            verify(portfolioPort).getPortfoliosOf(ALICE);
        }

        @Test
        @DisplayName("should return empty list when the user has no portfolios")
        @SpecificationRef(value = "US-03.AC-2", level = TestLevel.DOMAIN,
                feature = "list-portfolios.feature")
        void returnsEmptyList() {
            when(portfolioPort.getPortfoliosOf(ALICE)).thenReturn(List.of());

            List<Portfolio> result = service.getPortfolios(ALICE);

            assertTrue(result.isEmpty());
        }
    }
}
