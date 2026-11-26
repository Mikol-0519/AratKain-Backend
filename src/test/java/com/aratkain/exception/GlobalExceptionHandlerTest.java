package com.aratkain.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Locks down the failure taxonomy: one exception -> one HTTP status -> one
 * error code. The clients branch on the code, so a typo here is a silent
 * contract break.
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void everyExceptionMapsToItsDocumentedStatusAndCode() {
        assertMapping(handler.handleEstablishmentNotFound(
                new ApiException.EstablishmentNotFoundException("x")),
                404, "ESTABLISHMENT_NOT_FOUND");
        assertMapping(handler.handleInvalidRequest(
                new ApiException.InvalidRequestException("x")),
                400, "VALIDATION_ERROR");
        assertMapping(handler.handleGeneric(new RuntimeException("x")),
                500, "SERVER_ERROR");
    }

    @Test
    void aClassLevelConstraintDoesNotBlowUpTheValidationHandler() {
        // A global constraint produces an ObjectError, not a FieldError. The
        // handler used to cast it unconditionally and threw a
        // ClassCastException *inside* the handler, turning a 400 into a 500.
        var target = new Object();
        var binding = new BeanPropertyBindingResult(target, "request");
        binding.addError(new FieldError("request", "email", "Email is required"));
        binding.addError(new ObjectError("request", "the whole request is invalid"));

        var ex = new MethodArgumentNotValidException(null, binding);

        assertDoesNotThrow(() -> handler.handleValidation(ex));
    }

    private static void assertMapping(ResponseEntity<?> response, int status, String code) {
        assertEquals(status, response.getStatusCode().value());
        assertEquals(code, ((com.aratkain.dto.ErrorResponse) response.getBody()).getError());
    }
}
