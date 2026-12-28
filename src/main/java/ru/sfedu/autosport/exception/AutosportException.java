package ru.sfedu.autosport.exception;

/**
 * Base runtime exception for the Autosport application.
 */
public class AutosportException extends RuntimeException {

    /**
     * Creates an exception with a message.
     *
     * @param message error description
     */
    public AutosportException(String message) {
        super(message);
    }

    /**
     * Creates an exception with a message and cause.
     *
     * @param message error description
     * @param cause   original cause
     */
    public AutosportException(String message, Throwable cause) {
        super(message, cause);
    }
}
