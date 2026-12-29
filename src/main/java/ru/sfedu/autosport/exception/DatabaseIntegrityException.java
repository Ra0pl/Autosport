package ru.sfedu.autosport.exception;

/**
 * Raised when a database operation violates referential integrity or other
 * database constraints (missing parent row, duplicate unique key, etc.).
 */
public class DatabaseIntegrityException extends AutosportException {

    /**
     * Creates a database integrity exception with a message.
     *
     * @param message error description
     */
    public DatabaseIntegrityException(String message) {
        super(message);
    }

    /**
     * Creates a database integrity exception with a message and cause.
     *
     * @param message error description
     * @param cause   original cause
     */
    public DatabaseIntegrityException(String message, Throwable cause) {
        super(message, cause);
    }
}
