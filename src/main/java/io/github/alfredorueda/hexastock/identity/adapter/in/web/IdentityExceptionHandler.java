package io.github.alfredorueda.hexastock.identity.adapter.in.web;

import io.github.alfredorueda.hexastock.identity.application.exception.EmailAlreadyRegisteredException;
import io.github.alfredorueda.hexastock.identity.application.exception.InvalidCredentialsException;
import io.github.alfredorueda.hexastock.identity.application.exception.SessionEndedException;
import io.github.alfredorueda.hexastock.identity.domain.InvalidUserDataException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Translates identity exceptions into RFC 7807 Problem Detail responses. */
@ControllerAdvice
public class IdentityExceptionHandler {

    @ExceptionHandler(InvalidUserDataException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ResponseBody
    public ProblemDetail invalidUserDataExceptionHandler(InvalidUserDataException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid User Data", ex);
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    @ResponseBody
    public ProblemDetail emailAlreadyRegisteredExceptionHandler(EmailAlreadyRegisteredException ex) {
        return problem(HttpStatus.CONFLICT, "Email Already Registered", ex);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    @ResponseBody
    public ProblemDetail invalidCredentialsExceptionHandler(InvalidCredentialsException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "Invalid Credentials", ex);
    }

    @ExceptionHandler(SessionEndedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    @ResponseBody
    public ProblemDetail sessionEndedExceptionHandler(SessionEndedException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "Session Ended", ex);
    }

    private static ProblemDetail problem(HttpStatus status, String title, RuntimeException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        pd.setTitle(title);
        return pd;
    }
}
