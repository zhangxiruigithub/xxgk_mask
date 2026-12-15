package com.samr.xxgk.exception;

/**
 * @author zhang
 * @since 2026/5/15 10:41
 */
public class AuthException extends RuntimeException {

    public AuthException(String message) {
        super(message);
    }

    public AuthException(String message, Throwable cause) {
        super(message, cause);
    }
}
