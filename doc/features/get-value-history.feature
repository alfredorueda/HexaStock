# ═══════════════════════════════════════════════════════════════════════════════
# BEHAVIOURAL SPECIFICATION — Get Value History (US-11)
# ═══════════════════════════════════════════════════════════════════════════════
#
# This file describes the functional behavior of the Get Value History use
# case in a human-readable format using Gherkin syntax.
#
# It serves as the CANONICAL BEHAVIOURAL SPECIFICATION for US-11. The Gherkin
# scenarios here define the expected system behavior independently of any
# implementation detail — they describe WHAT the system does, not HOW.
#
# WHY a .feature file?
#   - Gherkin is readable by developers and non-developers alike.
#   - Each scenario has a stable identifier (US-11.AC-1 through US-11.AC-5)
#     that Java tests reference via the @SpecificationRef annotation.
#   - This creates an explicit, navigable chain:
#
#       Requirement  →  Scenario (.feature)  →  Test (JUnit)  →  Code
#
#   - When a test is annotated with @SpecificationRef(value = "US-11.AC-1"),
#     a reader can look up this file to understand the business behavior
#     the test is verifying.
#
# This file is NOT executed by Cucumber or any BDD framework.
# It is a specification document — the tests are the executable layer.
#
# Referenced by annotated tests via @SpecificationRef.
#
# Scenario IDs:
#   US-11.AC-1 → Scenario: Getting the value history of a portfolio with transactions
#   US-11.AC-2 → Scenario: Following the closing price of a stock
#   US-11.AC-3 → Scenario: Telling deposits and withdrawals from gains
#   US-11.AC-4 → Scenario: Getting the value history on the first day
#   US-11.AC-5 → Scenario: Getting the value history of a non-existent portfolio
# ═══════════════════════════════════════════════════════════════════════════════

Feature: Get Value History (US-11)

  As an investor
  I want to see what my portfolio was worth on every past day
  So that I can follow how my investments have done

  Scenario: Getting the value history of a portfolio with transactions
    Given Alice is signed in and has a portfolio
    And its first transaction was made 5 days ago
    When I GET /api/portfolios/{id}/value-history
    Then I receive 200 OK with a JSON array of 5 entries, oldest first
    And the last entry is the one of yesterday
    And each entry contains date, value, netDeposits

  Scenario: Following the closing price of a stock
    Given Alice deposited $1000.00 on Thursday, January 1, 2026
    And she bought 5 shares of AAPL at $100.00 on Friday, January 2
    And AAPL closed at $100.00 on Friday and at $112.00 on Monday, January 5
    When I get the value history on Tuesday, January 6
    Then the entries match:
      | Date       | Value   | Net deposits |
      | 2026-01-01 | 1000.00 | 1000.00      |
      | 2026-01-02 | 1000.00 | 1000.00      |
      | 2026-01-03 | 1000.00 | 1000.00      |
      | 2026-01-04 | 1000.00 | 1000.00      |
      | 2026-01-05 | 1060.00 | 1000.00      |

  Scenario: Telling deposits and withdrawals from gains
    Given Alice deposited $1000.00 on Thursday and bought 10 shares at $50.00
    And she deposited $300.00 on Friday and withdrew $200.00 on Saturday
    And the stock closed at $50.00 on Thursday and at $55.00 on Friday
    When I get the value history on Sunday
    Then the entries match:
      | Day      | Value   | Net deposits |
      | Thursday | 1000.00 | 1000.00      |
      | Friday   | 1350.00 | 1300.00      |
      | Saturday | 1150.00 | 1100.00      |

  Scenario: Getting the value history on the first day
    Given Alice created a portfolio, deposited money and bought shares today
    When I GET /api/portfolios/{id}/value-history
    Then I receive 200 OK with an empty array []

  Scenario: Getting the value history of a non-existent portfolio
    Given a non-existent portfolio ID
    When I GET /api/portfolios/{id}/value-history
    Then I receive 404 Not Found with ProblemDetail:
      | Field  | Value               |
      | title  | Portfolio Not Found |
      | status | 404                 |
