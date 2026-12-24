package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.application.port.in;

import cat.gencat.agaur.hexastock.shared.domain.UserId;

/** Breaks rule 14 with {@code close}: nobody could check who is asking. {@code open} follows it. */
public interface UseCaseThatForgetsTheUser {

    void close(String portfolioId);

    void open(UserId user, String portfolioId);
}
