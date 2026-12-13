package co.ke.tinker.exception;

public class AuthenticationException extends RuntimeException {
    private final int code;
    private Integer httpStatus;
    private String errorCode;

    public AuthenticationException(String message) {
        this(message, ExceptionCode.AUTHENTICATION_ERROR);
    }

    public AuthenticationException(String message, int code) {
        super(message);
        this.code = code;
    }

    public AuthenticationException(String message, int code, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public AuthenticationException(String message, int code, Integer httpStatus, String errorCode) {
        this(message, code);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public int getCode() {
        return code;
    }
}

