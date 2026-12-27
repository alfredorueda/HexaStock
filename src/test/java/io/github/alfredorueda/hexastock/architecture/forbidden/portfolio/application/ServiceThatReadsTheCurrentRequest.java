package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * FORBIDDEN (rule 6): a service that reads the current HTTP request through Spring's
 * {@code RequestContextHolder}. The controller should read what it needs from the
 * request and pass it to the service as a parameter.
 */
public class ServiceThatReadsTheCurrentRequest {

    public Object currentUser() {
        return RequestContextHolder.currentRequestAttributes()
                .getAttribute("user", RequestAttributes.SCOPE_REQUEST);
    }
}
