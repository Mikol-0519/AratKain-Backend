package com.aratkain.exception;

/**
 * The backend's typed failure states.
 *
 * Every exception here has exactly one handler in
 * {@link com.aratkain.exception.GlobalExceptionHandler} and maps to exactly
 * one HTTP status and one stable error code, so the client never has to
 * guess.
 *
 * The auth exceptions that used to live here (invalid credentials, user
 * already exists, password mismatch, unauthorized) went away with the
 * backend's own auth endpoints - the clients authenticate against Supabase.
 */
public class ApiException {

    /** No establishment with that id. → 404 ESTABLISHMENT_NOT_FOUND */
    public static class EstablishmentNotFoundException extends RuntimeException {
        public EstablishmentNotFoundException(String message) { super(message); }
    }

    /** The request itself is malformed (bad path variable, missing query
     *  parameter, unparseable body). → 400 VALIDATION_ERROR */
    public static class InvalidRequestException extends RuntimeException {
        public InvalidRequestException(String message) { super(message); }
    }
}
