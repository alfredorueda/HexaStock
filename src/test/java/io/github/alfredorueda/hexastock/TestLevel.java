package io.github.alfredorueda.hexastock;

/**
 * Indicates the architectural level at which a test verifies a specification scenario.
 *
 * <ul>
 *   <li>{@link #DOMAIN} — Pure domain tests that run without infrastructure
 *       (no database, no HTTP, no Spring context). These verify business rules
 *       and aggregate invariants in isolation.</li>
 *   <li>{@link #INTEGRATION} — Tests that need Spring. Most of them run the complete
 *       request path: HTTP → Controller → Service → Domain → Persistence. The others
 *       run one adapter alone, such as a web controller or a repository.</li>
 * </ul>
 *
 * Used together with {@link SpecificationRef} to record both <em>what</em>
 * scenario a test verifies and <em>at which level</em> it does so.
 *
 * @see SpecificationRef
 */
public enum TestLevel {
    /** Pure domain test — no infrastructure, no framework. */
    DOMAIN,
    /** Test that needs Spring: the complete request path, or one adapter. */
    INTEGRATION
}
