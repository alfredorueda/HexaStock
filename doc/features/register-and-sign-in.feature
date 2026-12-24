# ═══════════════════════════════════════════════════════════════════════════════
# BEHAVIOURAL SPECIFICATION — Register and Sign In (US-13)
# ═══════════════════════════════════════════════════════════════════════════════
#
# This file describes the functional behavior of accounts and sessions
# in a human-readable format using Gherkin syntax.
#
# It serves as the CANONICAL BEHAVIOURAL SPECIFICATION for US-13. The Gherkin
# scenarios here define the expected system behavior independently of any
# implementation detail — they describe WHAT the system does, not HOW.
#
# WHY a .feature file?
#   - Gherkin is readable by developers and non-developers alike.
#   - Each scenario has a stable identifier (US-13.AC-1 through US-13.AC-9)
#     that Java tests reference via the @SpecificationRef annotation.
#   - This creates an explicit, navigable chain:
#
#       Requirement  →  Scenario (.feature)  →  Test (JUnit)  →  Code
#
#   - When a test is annotated with @SpecificationRef(value = "US-13.AC-1"),
#     a reader can look up this file to understand the business behavior
#     the test is verifying.
#
# This file is NOT executed by Cucumber or any BDD framework.
# It is a specification document — the tests are the executable layer.
#
# Referenced by annotated tests via @SpecificationRef.
#
# Scenario IDs:
#   US-13.AC-1 → Scenario: Registering a new account
#   US-13.AC-2 → Scenario: Registering an e-mail address that already has an account
#   US-13.AC-3 → Scenario: Registering with invalid data
#   US-13.AC-4 → Scenario: Signing in with the right password
#   US-13.AC-5 → Scenario: Signing in with wrong credentials
#   US-13.AC-6 → Scenario: Refreshing the access token
#   US-13.AC-7 → Scenario: Refreshing without a good refresh token
#   US-13.AC-8 → Scenario: Signing out
#   US-13.AC-9 → Scenario: Sending a request without a valid access token
# ═══════════════════════════════════════════════════════════════════════════════

Feature: Register and Sign In (US-13)

  As an investor
  I want to have an account and sign in
  So that nobody else can see or change my portfolios

  Scenario: Registering a new account
    Given no account exists for "alice@example.com"
    When I POST /api/auth/register with that e-mail address, the name "Alice" and a password
    Then I receive 201 Created
    And the response body contains only:
      | Field       | Value             |
      | id          | (generated UUID)  |
      | email       | alice@example.com |
      | displayName | Alice             |

  Scenario: Registering an e-mail address that already has an account
    Given an account exists for "alice@example.com"
    When I register "ALICE@example.com"
    Then I receive 409 Conflict with ProblemDetail:
      | Field  | Value                    |
      | title  | Email Already Registered |
      | status | 409                      |

  Scenario: Registering with invalid data
    Given an invalid e-mail address, an empty name or a password of fewer than 10 characters
    When I POST /api/auth/register
    Then I receive 400 Bad Request with ProblemDetail:
      | Field  | Value                    |
      | title  | Invalid User Data        |
      | status | 400                      |
      | detail | (says how to correct it) |

  Scenario: Signing in with the right password
    Given Alice has an account
    When I POST /api/auth/sign-in with her e-mail address and her password
    Then I receive 200 OK
    And the response body contains accessToken, accessTokenExpiresAt, sessionExpiresAt, user
    And the refresh token travels only in an HttpOnly cookie

  Scenario: Signing in with wrong credentials
    Given Alice has an account
    When I sign in with a wrong password or with an unknown e-mail address
    Then I receive 401 Unauthorized with ProblemDetail:
      | Field  | Value               |
      | title  | Invalid Credentials |
      | status | 401                 |
    And I receive no cookie

  Scenario: Refreshing the access token
    Given Alice is signed in
    When I POST /api/auth/refresh with the cookie
    Then I receive 200 OK with a new access token
    And I receive a new cookie that replaces the old one

  Scenario: Refreshing without a good refresh token
    Given the cookie is missing, or its session has ended, or its token was replaced more than 10 seconds ago
    When I POST /api/auth/refresh
    Then I receive 401 Unauthorized with ProblemDetail:
      | Field  | Value         |
      | title  | Session Ended |
      | status | 401           |
    And in the last case, the session ends too

  Scenario: Signing out
    Given Alice is signed in
    When I POST /api/auth/sign-out with the cookie
    Then I receive 204 No Content
    And the session has ended and the cookie is removed
    And signing out again, without a cookie, is not an error

  Scenario: Sending a request without a valid access token
    Given the access token is missing, wrong or expired
    When I GET /api/portfolios
    Then I receive 401 Unauthorized with ProblemDetail:
      | Field  | Value            |
      | title  | Sign In Required |
      | status | 401              |
