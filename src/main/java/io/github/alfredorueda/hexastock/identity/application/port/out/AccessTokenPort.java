package io.github.alfredorueda.hexastock.identity.application.port.out;

import io.github.alfredorueda.hexastock.identity.domain.AccessToken;
import io.github.alfredorueda.hexastock.shared.domain.UserId;

import java.time.Instant;

/** Secondary port: issuing the signed token that proves who is calling the API. */
public interface AccessTokenPort {

    AccessToken issueFor(UserId userId, Instant now);
}
