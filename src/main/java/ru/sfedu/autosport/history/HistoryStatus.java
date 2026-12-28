package ru.sfedu.autosport.history;

/**
 * Result status of an operation recorded in the object change history.
 */
public enum HistoryStatus {

    /**
     * The operation finished successfully.
     */
    SUCCESS,

    /**
     * The operation failed with an exception.
     */
    FAULT
}
