package cat.udl.eps.softarch.demo.exception;

import org.springframework.context.MessageSource;
import org.springframework.context.support.MessageSourceAccessor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.rest.core.RepositoryConstraintViolationException;
import org.springframework.data.rest.webmvc.RepositoryRestController;
import org.springframework.data.rest.webmvc.support.ExceptionMessage;
import org.springframework.data.rest.webmvc.support.RepositoryConstraintViolationExceptionMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;
import java.util.Map;

/**
 * Spring Data REST answers every {@link DataIntegrityViolationException} with 409 Conflict. That is right for a
 * duplicate key or a row still referenced by others, but a text too long for its column or a missing required value
 * is a problem with the request, not a conflict: the frontend showed it as "an item with that data already exists"
 * (#115). Those answer 400; every other integrity violation keeps Spring Data REST's 409 and body.
 *
 * The SQLState is standard, so the same codes work in H2 (tests) and PostgreSQL (Render).
 *
 * Spring Data REST's validation errors ({@link RepositoryConstraintViolationException}) are a subclass of
 * {@link DataIntegrityViolationException}, so this handler receives them too: they keep Spring Data REST's 400 with
 * the list of field errors.
 */
@RestControllerAdvice(annotations = RepositoryRestController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DataIntegrityHandler {

    /** SQLState 22001: string data, right truncation (the value does not fit the column). */
    static final String VALUE_TOO_LONG = "22001";
    /** SQLState 22003: numeric value out of range. */
    static final String NUMBER_OUT_OF_RANGE = "22003";
    /** SQLState 23502: not-null violation. */
    static final String NOT_NULL_VIOLATION = "23502";
    /** SQLState 23514: check constraint violation. */
    static final String CHECK_VIOLATION = "23514";

    private final MessageSourceAccessor messages;

    public DataIntegrityHandler(MessageSource messageSource) {
        this.messages = new MessageSourceAccessor(messageSource);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        if (exception instanceof RepositoryConstraintViolationException validation) {
            // Same answer as Spring Data REST's RepositoryRestExceptionHandler.
            return ResponseEntity.badRequest().body(new RepositoryConstraintViolationExceptionMessage(validation, messages));
        }
        String message = switch (String.valueOf(sqlState(exception))) {
            case VALUE_TOO_LONG -> "A text is longer than allowed";
            case NUMBER_OUT_OF_RANGE -> "A number is out of the allowed range";
            case NOT_NULL_VIOLATION -> "A required value is missing";
            case CHECK_VIOLATION -> "A value is not valid";
            default -> null;
        };
        if (message == null) {
            // Same answer as Spring Data REST's RepositoryRestExceptionHandler#handleConflict.
            return ResponseEntity.status(HttpStatus.CONFLICT).body(new ExceptionMessage(exception));
        }
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }

    /** The SQLState of the innermost {@link SQLException} that has one, or null. */
    static String sqlState(Throwable exception) {
        String state = null;
        for (Throwable cause = exception; cause != null && cause.getCause() != cause; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && sql.getSQLState() != null) {
                state = sql.getSQLState();
            }
        }
        return state;
    }
}
