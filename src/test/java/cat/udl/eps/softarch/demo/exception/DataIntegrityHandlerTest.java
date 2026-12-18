package cat.udl.eps.softarch.demo.exception;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.rest.core.RepositoryConstraintViolationException;
import org.springframework.data.rest.webmvc.support.RepositoryConstraintViolationExceptionMessage;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.sql.SQLException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

/** #115: only integrity violations caused by the request data answer 400; duplicates and references keep 409. */
class DataIntegrityHandlerTest {

    private final DataIntegrityHandler handler = new DataIntegrityHandler(new StaticMessageSource());

    /** The chain Spring builds when Hibernate fails: DataIntegrityViolationException → Hibernate → JDBC. */
    private static DataIntegrityViolationException violation(String sqlState) {
        SQLException sql = new SQLException("database error", sqlState);
        return new DataIntegrityViolationException("could not execute statement",
            new ConstraintViolationException("could not execute statement", sql, "insert", null));
    }

    private ResponseEntity<?> handle(String sqlState) {
        return handler.handleDataIntegrityViolation(violation(sqlState));
    }

    @Test
    void valueTooLongIsABadRequest() {
        ResponseEntity<?> response = handle("22001");
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(Map.of("message", "A text is longer than allowed"), response.getBody());
    }

    @Test
    void numberOutOfRangeIsABadRequest() {
        assertEquals(HttpStatus.BAD_REQUEST, handle("22003").getStatusCode());
    }

    @Test
    void missingRequiredValueIsABadRequest() {
        assertEquals(HttpStatus.BAD_REQUEST, handle("23502").getStatusCode());
    }

    @Test
    void checkViolationIsABadRequest() {
        assertEquals(HttpStatus.BAD_REQUEST, handle("23514").getStatusCode());
    }

    @Test
    void duplicateKeyIsStillAConflict() {
        assertEquals(HttpStatus.CONFLICT, handle("23505").getStatusCode());
    }

    @Test
    void foreignKeyViolationIsStillAConflict() {
        assertEquals(HttpStatus.CONFLICT, handle("23503").getStatusCode());
    }

    @Test
    void violationWithoutSqlStateIsStillAConflict() {
        ResponseEntity<?> response = handler.handleDataIntegrityViolation(
            new DataIntegrityViolationException("could not commit changes"));
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNull(DataIntegrityHandler.sqlState(new DataIntegrityViolationException("no cause")));
    }

    @Test
    void validationErrorKeepsSpringDataRestAnswer() {
        BeanPropertyBindingResult errors = new BeanPropertyBindingResult(new Object(), "group");
        errors.reject("too.long", "too long");
        ResponseEntity<?> response = handler.handleDataIntegrityViolation(new RepositoryConstraintViolationException(errors));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertInstanceOf(RepositoryConstraintViolationExceptionMessage.class, response.getBody());
    }
}
