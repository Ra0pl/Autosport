package ru.sfedu.autosport.exception;

/**
 * Raised when a requested entity cannot be found by its identifier.
 */
public class EntityNotFoundException extends AutosportException {

    /**
     * Creates a not-found exception.
     *
     * @param message error description
     */
    public EntityNotFoundException(String message) {
        super(message);
    }
}
