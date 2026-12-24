package cat.gencat.agaur.hexastock.identity.application.port.out;

import cat.gencat.agaur.hexastock.identity.domain.AccessToken;
import cat.gencat.agaur.hexastock.shared.domain.UserId;

import java.time.Instant;

/** Secondary port: issuing the signed token that proves who is calling the API. */
public interface AccessTokenPort {

    AccessToken issueFor(UserId userId, Instant now);
}
