package com.wzut.iiot.common;

import org.springframework.http.HttpStatus;

/**
 * 业务与权限校验异常（映射标准 HTTP 状态码）
 */
public class BusinessException extends RuntimeException {
    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public BusinessException(String message) {
        this(HttpStatus.BAD_REQUEST, message);
    }

    public HttpStatus getStatus() {
        return status;
    }
}
