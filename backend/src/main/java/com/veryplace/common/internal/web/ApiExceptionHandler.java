package com.veryplace.common.internal.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.veryplace.common.FileTooLargeException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.core.exc.InputCoercionException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.exc.ValueInstantiationException;

/** Turns every error from the API into one format: Problem Details (RFC 9457) with a fixed {@code code}. */
@RestControllerAdvice
@Slf4j
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String CODE = "code";
    private static final String NOT_VALID = "is not valid";

    // Spring Security answers these itself, but only if they leave this class again.
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    void passToSecurity(RuntimeException exception) {
        throw exception;
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception exception, WebRequest request) throws Exception {
        HttpServletResponse response = ((ServletWebRequest) request).getResponse();

        // A download that fails in the middle. Only a closed connection tells the browser that the rest is missing, and
        // the server closes it when the error leaves this class again.
        if (response != null && response.isCommitted()) {
            log.warn("An answer ended in the middle, accountId={}", findAccountId());
            throw exception;
        }

        return handleExceptionInternal(exception, null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        return handleErrorResponseException(new FileTooLargeException(), headers, status, request);
    }

    /** The upload stopped before its end, for example because the connection broke. */
    @ExceptionHandler(MultipartException.class)
    ResponseEntity<Object> handleBrokenUpload(MultipartException exception, WebRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "The file did not arrive as a whole. Try again.");

        return handleExceptionInternal(exception, problem, new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }

    // Every error passes here, so no server error can show its internal details.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        Object problem =
                status.is5xxServerError() ? serverProblem(exception, status) : requestProblem(exception, status, body);

        return super.handleExceptionInternal(exception, problem, headers, status, request);
    }

    // Spring calls this last, when it has filled in its own message for the errors we do not change.
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        if (body instanceof ProblemDetail problem) {
            problem.setInstance(addressOf(((ServletWebRequest) request).getRequest()));

            if (!hasCode(problem)) {
                problem.setProperty(CODE, HttpStatus.valueOf(status.value()).name());
            }
        }

        return super.createResponseEntity(body, headers, status, request);
    }

    private static URI addressOf(HttpServletRequest request) {
        // Set when ApiErrorController answers. The address of the request itself is then only "/error".
        Object failedAddress = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        String address = failedAddress == null ? request.getRequestURI() : failedAddress.toString();

        try {
            return URI.create(address);
        } catch (IllegalArgumentException exception) {
            // A strange address, such as "//". The answer is still useful without it.
            return null;
        }
    }

    private static ProblemDetail serverProblem(Exception exception, HttpStatusCode status) {
        UUID errorId = UUID.randomUUID();
        log.error("API request failed, errorId={}, accountId={}", errorId, findAccountId(), exception);

        ProblemDetail problem = problem(status, "Something went wrong on our side. Try again later.");
        problem.setProperty("errorId", errorId);

        return problem;
    }

    /**
     * The admin searches for this ID in the logs, to see the problems of one user. Never log the email or the username.
     *
     * @return empty for visitors
     */
    private static UUID findAccountId() {
        Authentication login = SecurityContextHolder.getContext().getAuthentication();

        return login != null && login.getPrincipal() instanceof UUID accountId ? accountId : null;
    }

    private static Object requestProblem(Exception exception, HttpStatusCode status, Object body) {
        return switch (exception) {
            case MethodArgumentNotValidException invalid -> validationProblem(status, invalidFields(invalid));

            case HandlerMethodValidationException invalid -> validationProblem(status, invalidFields(invalid));

            // Spring's own message repeats the wrong value.
            case TypeMismatchException mismatch ->
                validationProblem(status, List.of(new InvalidField(mismatch.getPropertyName(), NOT_VALID)));

            // Valid JSON, but one value has the wrong type or is too large. The message of the JSON library repeats it.
            case HttpMessageNotReadableException unreadable
            when unreadable.getCause() instanceof JacksonException wrong
                    && (wrong instanceof MismatchedInputException
                            || wrong instanceof InputCoercionException
                            || wrong instanceof ValueInstantiationException)
                    && !wrong.getPath().isEmpty() ->
                validationProblem(status, List.of(new InvalidField(fieldOf(wrong), NOT_VALID)));

            case HttpMessageNotReadableException _ ->
                problem(status, "We could not read the request. Check that it is valid JSON.");

            case NoResourceFoundException _ -> problem(status, "This address does not exist.");

            default -> body;
        };
    }

    private static ProblemDetail validationProblem(HttpStatusCode status, List<InvalidField> errors) {
        ProblemDetail problem = problem(status, "Some fields are not correct. Check them and try again.");
        problem.setProperty(CODE, "VALIDATION_FAILED");
        problem.setProperty("errors", errors);

        return problem;
    }

    private static ProblemDetail problem(HttpStatusCode status, String detail) {
        return ProblemDetail.forStatusAndDetail(status, detail);
    }

    private static boolean hasCode(ProblemDetail problem) {
        return problem.getProperties() != null && problem.getProperties().containsKey(CODE);
    }

    private static List<InvalidField> invalidFields(MethodArgumentNotValidException exception) {
        return exception.getAllErrors().stream()
                .map(error -> toInvalidField(error, null))
                .toList();
    }

    private static List<InvalidField> invalidFields(HandlerMethodValidationException exception) {
        return exception.getParameterValidationResults().stream()
                .flatMap(result -> invalidFields(result).stream())
                .toList();
    }

    private static List<InvalidField> invalidFields(ParameterValidationResult result) {
        String parameterName = result.getMethodParameter().getParameterName();

        return result.getResolvableErrors().stream()
                .map(error -> toInvalidField(error, parameterName))
                .toList();
    }

    /** Names the field as the validation does, such as "items[1].name". */
    private static String fieldOf(JacksonException exception) {
        var field = new StringBuilder();

        for (JacksonException.Reference step : exception.getPath()) {
            if (step.getPropertyName() == null) {
                field.append('[').append(step.getIndex()).append(']');
            } else {
                field.append(field.isEmpty() ? "" : ".").append(step.getPropertyName());
            }
        }

        return field.toString();
    }

    private static InvalidField toInvalidField(MessageSourceResolvable error, String parameterName) {
        return switch (error) {
            // The value has the wrong type. Spring's own message repeats the value and names the Java type.
            case FieldError field when field.isBindingFailure() -> new InvalidField(field.getField(), NOT_VALID);

            case FieldError field -> new InvalidField(field.getField(), field.getDefaultMessage());

            case ObjectError object -> new InvalidField(null, object.getDefaultMessage());

            default -> new InvalidField(parameterName, error.getDefaultMessage());
        };
    }

    /** The field is empty when the error is about the whole request, such as two dates in the wrong order. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record InvalidField(String field, String message) {}
}
