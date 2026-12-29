package com.route.assistant.error;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class AssistExceptionHandler {

    // 502: this service works, but the provider behind it does not. The cause is only logged.
    @ExceptionHandler(AiProviderException.class)
    public ProblemDetail handle(AiProviderException e) {
        log.error("AI call failed", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, e.getMessage());
    }
}
