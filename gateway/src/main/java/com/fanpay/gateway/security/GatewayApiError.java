package com.fanpay.gateway.security;

import java.time.Instant;
import java.util.List;

public record GatewayApiError(Instant timestamp,
                int status,
                String error,
                String message,
                String path,
                String service,
                String requestId,
                List<Object> fieldErrors) {

}
