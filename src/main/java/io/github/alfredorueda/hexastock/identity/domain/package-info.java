/**
 * Who uses HexaStock, and on which devices they are signed in.
 *
 * <p>Two small aggregates that point to each other only by id:</p>
 * <ul>
 *   <li>{@link User}: a person with an e-mail address, a name and a password hash.</li>
 *   <li>{@link Session}: one signed-in browser. It decides which refresh token is
 *       still good and notices when an old one comes back.</li>
 * </ul>
 *
 * <p>The package is plain Java. How a password is hashed and how a token is signed
 * are technical choices, so they sit behind ports.</p>
 */
package io.github.alfredorueda.hexastock.identity.domain;
