package ru.sfedu.autosport.exception;

/**
 * Raised when an environment configuration file cannot be located, parsed or validated.
 */
public class ConfigurationException extends AutosportException {

    /**
     * Creates a configuration exception with a message.
     *
     * @param message error description
     */
    public ConfigurationException(String message) {
        super(message);
    }

    /**
     * Creates a configuration exception with a message and cause.
     *
     * @param message error description
     * @param cause   original cause
     */
    public ConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
