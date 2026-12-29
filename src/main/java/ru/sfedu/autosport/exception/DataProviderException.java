package ru.sfedu.autosport.exception;

/**
 * Raised when a file data provider cannot initialize, read or write its data source.
 */
public class DataProviderException extends AutosportException {

    /**
     * Creates a data provider exception with a message.
     *
     * @param message error description
     */
    public DataProviderException(String message) {
        super(message);
    }

    /**
     * Creates a data provider exception with a message and cause.
     *
     * @param message error description
     * @param cause   original cause
     */
    public DataProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
