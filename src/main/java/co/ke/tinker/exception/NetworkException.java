package co.ke.tinker.exception;

public class NetworkException extends RuntimeException {
    private final int code;
    private Integer httpStatus;

    public NetworkException(String message) {
        this(message, ExceptionCode.NETWORK_ERROR);
    }

    public NetworkException(String message, int code) {
        super(message);
        this.code = code;
    }

    public NetworkException(String message, int code, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public NetworkException(String message, int code, Throwable cause, Integer httpStatus) {
        this(message, code, cause);
        this.httpStatus = httpStatus;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public int getCode() {
        return code;
    }
}

