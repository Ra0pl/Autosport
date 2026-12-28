package ru.sfedu.autosport.exception;

/**
 * Raised when input data or an operation violates business rules.
 */
public class ValidationException extends AutosportException {

    /**
     * Creates a validation exception.
     *
     * @param message error description
     */
    public ValidationException(String message) {
        super(message);
    }

    /**
     * Creates a validation exception with a cause.
     *
     * @param message error description
     * @param cause   original cause
     */
    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
