package com.samr.xxgk.exception;

/**
 * @author zhang
 * @since 2026/5/15 10:41
 */
public class OaException extends RuntimeException {

    public OaException(String message) {
        super(message);
    }

    public OaException(String message, Throwable cause) {
        super(message, cause);
    }
}
