package com.company.attendance.common;

public class BusinessException extends RuntimeException {
    private final String errorCode;
    private final int statusCode;

    public BusinessException(String message, String errorCode, int statusCode) {
        super(message);
        this.errorCode = errorCode;
        this.statusCode = statusCode;
    }

    public BusinessException(String message, int statusCode) {
        this(message, "BAD_REQUEST", statusCode);
    }

    public BusinessException(String message) {
        this(message, "BAD_REQUEST", 400);
    }

    public String getErrorCode() {
        return errorCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
