package com.route.assistant.error;

// The AI provider failed or returned something unusable.
public class AiProviderException extends RuntimeException {

    public AiProviderException(Throwable cause) {
        super("The AI provider did not give a usable answer", cause);
    }
}
