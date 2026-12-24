# ═══════════════════════════════════════════════════════════════════════════════
# BEHAVIOURAL SPECIFICATION — Get Closing Prices (US-12)
# ═══════════════════════════════════════════════════════════════════════════════
#
# This file describes the functional behavior of the Get Closing Prices use
# case in a human-readable format using Gherkin syntax.
#
# It serves as the CANONICAL BEHAVIOURAL SPECIFICATION for US-12. The Gherkin
# scenarios here define the expected system behavior independently of any
# implementation detail — they describe WHAT the system does, not HOW.
#
# WHY a .feature file?
#   - Gherkin is readable by developers and non-developers alike.
#   - Each scenario has a stable identifier (US-12.AC-1 through US-12.AC-5)
#     that Java tests reference via the @SpecificationRef annotation.
#   - This creates an explicit, navigable chain:
#
#       Requirement  →  Scenario (.feature)  →  Test (JUnit)  →  Code
#
#   - When a test is annotated with @SpecificationRef(value = "US-12.AC-1"),
#     a reader can look up this file to understand the business behavior
#     the test is verifying.
#
# This file is NOT executed by Cucumber or any BDD framework.
# It is a specification document — the tests are the executable layer.
#
# Referenced by annotated tests via @SpecificationRef.
#
# Scenario IDs:
#   US-12.AC-1 → Scenario: Getting the closing prices of a period
#   US-12.AC-2 → Scenario: Starting on a day without trading
#   US-12.AC-3 → Scenario: Asking for an invalid period
#   US-12.AC-4 → Scenario: Asking a price provider that has no past prices
#   US-12.AC-5 → Scenario: Starting before the first price that the provider knows
# ═══════════════════════════════════════════════════════════════════════════════

Feature: Get Closing Prices (US-12)

  As an investor
  I want to know what a share was worth when the market closed each day
  So that I can value my investments on a past day

  Scenario: Getting the closing prices of a period
    Given AAPL closed on Friday, January 2, 2026 and on Monday, January 5
    When I GET /api/stocks/AAPL/closing-prices?from=2026-01-02&to=2026-01-05
    Then I receive 200 OK with a JSON array of 2 entries, oldest first
    And each entry contains date, price
    And the dates are 2026-01-02 and 2026-01-05

  Scenario: Starting on a day without trading
    Given AAPL closed at $11.00 on Friday, January 2, 2026
    And it closed at $12.00 on Monday, January 5
    When I ask for the closing prices from Sunday, January 4 to Monday, January 5
    Then the entries match:
      | Date       | Price |
      | 2026-01-02 | 11.00 |
      | 2026-01-05 | 12.00 |

  Scenario: Asking for an invalid period
    Given a period that ends before it starts, or that lasts 30 years or more
    When I ask for the closing prices of AAPL
    Then I receive 400 Bad Request with ProblemDetail:
      | Field  | Value          |
      | title  | Invalid Period |
      | status | 400            |

  Scenario: Asking a price provider that has no past prices
    Given the price provider only knows current prices
    When I GET /api/stocks/AAPL/closing-prices?from=2026-01-02&to=2026-01-05
    Then I receive 501 Not Implemented with ProblemDetail:
      | Field  | Value                     |
      | title  | Price History Unavailable |
      | status | 501                       |

  Scenario: Starting before the first price that the provider knows
    Given the price provider knows no price of AAPL at the start of the period
    When I ask for the closing prices of AAPL
    Then I receive 503 Service Unavailable with ProblemDetail:
      | Field  | Value              |
      | title  | External API Error |
      | status | 503                |
