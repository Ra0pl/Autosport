package ru.sfedu.autosport.exception;

/**
 * Raised when history records cannot be stored in or read from the MongoDB history storage.
 */
public class HistoryException extends AutosportException {

    /**
     * Creates a history exception with a message.
     *
     * @param message error description
     */
    public HistoryException(String message) {
        super(message);
    }

    /**
     * Creates a history exception with a message and cause.
     *
     * @param message error description
     * @param cause   original cause
     */
    public HistoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
