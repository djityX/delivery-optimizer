package com.logismart.delivery_optimizer.service;

/** Thrown when an input file is missing or has a value that cannot be read. */
public class DataLoadException extends RuntimeException {
    public DataLoadException(String message, Throwable cause) {
        super(message, cause);
    }
}
