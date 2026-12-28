package io.github.alfredorueda.hexastock.identity.adapter.in.web;

import io.github.alfredorueda.hexastock.identity.application.exception.SessionEndedException;
import io.github.alfredorueda.hexastock.identity.application.port.in.RegistrationUseCase;
import io.github.alfredorueda.hexastock.identity.application.port.in.SessionUseCase;
import io.github.alfredorueda.hexastock.identity.application.port.in.SignedIn;
import io.github.alfredorueda.hexastock.identity.domain.DisplayName;
import io.github.alfredorueda.hexastock.identity.domain.EmailAddress;
import io.github.alfredorueda.hexastock.identity.domain.Password;
import io.github.alfredorueda.hexastock.identity.domain.RefreshToken;
import io.github.alfredorueda.hexastock.identity.domain.User;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * AuthRestController is the primary adapter for accounts and sessions.
 *
 * <p>These four requests are the only ones that work without an access token.</p>
 */
@RestController
@RequestMapping("/api/auth")
@SecurityRequirements
public class AuthRestController {

    private final RegistrationUseCase registrationUseCase;
    private final SessionUseCase sessionUseCase;
    private final RefreshCookie refreshCookie;

    public AuthRestController(RegistrationUseCase registrationUseCase, SessionUseCase sessionUseCase,
                              RefreshCookie refreshCookie) {
        this.registrationUseCase = registrationUseCase;
        this.sessionUseCase = sessionUseCase;
        this.refreshCookie = refreshCookie;
    }

    /** POST /api/auth/register: creates an account. The user signs in afterwards. */
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Email already registered",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<UserDTO> register(@RequestBody RegisterDTO request) {
        User user = registrationUseCase.register(
                EmailAddress.of(request.email()),
                DisplayName.of(request.displayName()),
                Password.of(request.password()));
        return ResponseEntity.status(HttpStatus.CREATED).body(UserDTO.from(user));
    }

    /** POST /api/auth/sign-in: starts a session. */
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Invalid credentials or expired session",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/sign-in")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<SignedInDTO> signIn(@RequestBody SignInDTO request) {
        return answer(sessionUseCase.signIn(EmailAddress.of(request.email()), request.password()));
    }

    /** POST /api/auth/refresh: gives a new access token to a browser that is still signed in. */
    @ApiResponse(responseCode = "401", description = "Invalid credentials or expired session",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/refresh")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<SignedInDTO> refresh(@Parameter(hidden = true) @CookieValue(name = RefreshCookie.NAME, required = false) String cookie) {
        RefreshToken token = RefreshToken.parse(cookie).orElseThrow(SessionEndedException::new);
        return answer(sessionUseCase.refresh(token));
    }

    /** POST /api/auth/sign-out: closes the session and removes the cookie. */
    @PostMapping("/sign-out")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> signOut(@Parameter(hidden = true) @CookieValue(name = RefreshCookie.NAME, required = false) String cookie) {
        if (cookie == null) {
            // Another website can send this request, but never with the cookie. It must not remove it.
            return ResponseEntity.noContent().build();
        }
        RefreshToken.parse(cookie).ifPresent(sessionUseCase::signOut);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, refreshCookie.cleared()).build();
    }

    private ResponseEntity<SignedInDTO> answer(SignedIn signedIn) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.holding(signedIn.refreshToken(), signedIn.sessionExpiresAt()))
                .body(SignedInDTO.from(signedIn));
    }
}
