package io.github.alfredorueda.hexastock.bootstrap;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

/**
 * Answers a rejected request with an RFC 7807 problem, like every other error of the API.
 *
 * <p>Spring Security rejects a request before it reaches a controller, so the
 * {@code @ControllerAdvice} classes never see it. Spring's own handlers still write the
 * status and the standard {@code WWW-Authenticate} header; this class adds the body.</p>
 */
@Component
public class SecurityProblems implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final AuthenticationEntryPoint entryPoint = new BearerTokenAuthenticationEntryPoint();
    private final AccessDeniedHandler deniedHandler = new BearerTokenAccessDeniedHandler();
    private final JsonMapper jsonMapper;

    public SecurityProblems(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException exception) throws IOException, jakarta.servlet.ServletException {
        entryPoint.commence(request, response, exception);
        write(response, HttpStatus.UNAUTHORIZED, "Sign In Required",
                "Send a valid access token. The one received is missing, wrong or expired");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException exception) throws IOException, jakarta.servlet.ServletException {
        deniedHandler.handle(request, response, exception);
        write(response, HttpStatus.FORBIDDEN, "Not Allowed", "You may not do this");
    }

    private void write(HttpServletResponse response, HttpStatus status, String title, String detail) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), problem);
    }
}
