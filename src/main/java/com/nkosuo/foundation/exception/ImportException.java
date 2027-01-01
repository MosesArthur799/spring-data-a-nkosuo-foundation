package com.nkosuo.foundation.exception;

// Checked on purpose: a bad row is an expected, recoverable condition.
public class ImportException extends Exception {

    public ImportException(String message) {
        super(message);
    }

    public ImportException(String message, Throwable cause) {
        super(message, cause);
    }
}
