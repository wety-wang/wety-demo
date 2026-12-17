package com.wety.demo.common.exception;

/**
 * 通用业务异常。
 *
 * @author wety
 */
public class CustomException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final Integer code;

    private final String message;

    public CustomException(String message) {
        super(message);
        this.code = 400;
        this.message = message;
    }

    public CustomException(String message, Integer code) {
        super(message);
        this.message = message;
        this.code = code != null ? code : 400;
    }

    public CustomException(Throwable e) {
        super(e);
        this.code = 500;
        this.message = e != null ? e.getMessage() : null;
    }

    public CustomException(String message, Throwable e) {
        super(message, e);
        this.code = 500;
        this.message = e != null ? (message + ":" + e.getMessage()) : message;
    }

    public CustomException(String message, Integer code, Throwable e) {
        super(message, e);
        this.code = code != null ? code : 400;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        return "CustomException{" +
                "code=" + code +
                ", message='" + message + '\'' +
                "} " + super.toString();
    }
}
