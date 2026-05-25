package com.trustactionengine.api;

public record ErrorResponse(
        String error,
        String message
) {
}
