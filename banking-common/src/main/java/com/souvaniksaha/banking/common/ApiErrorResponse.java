package com.souvaniksaha.banking.common;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        String code,
        String message,
        Map<String, String> details,
        String correlationId,
        Instant timestamp
) {
}
