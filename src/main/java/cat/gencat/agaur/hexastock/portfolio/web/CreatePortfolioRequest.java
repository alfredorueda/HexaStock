package cat.gencat.agaur.hexastock.portfolio.web;

/**
 * JSON body of {@code POST /api/portfolios}: {@code {"ownerName": "Alice"}}.
 */
public record CreatePortfolioRequest(String ownerName) {
}
