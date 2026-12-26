package com.hananiafood.exception;

/**
 * Base runtime exception untuk seluruh aturan bisnis Hanania Food.
 */
public class HananiaBusinessException extends RuntimeException {

    public HananiaBusinessException(String message) {
        super(message);
    }

    public HananiaBusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
