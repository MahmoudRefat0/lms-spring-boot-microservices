package com.route.lms.common.error;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * A business rule failed. Carries the HTTP status and the error code sent to the client.
 */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
