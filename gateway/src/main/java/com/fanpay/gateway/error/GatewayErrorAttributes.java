package com.fanpay.gateway.error;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.reactive.error.DefaultErrorAttributes;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.server.ServerRequest;

@Component
public class GatewayErrorAttributes extends DefaultErrorAttributes {
    @Override
    public Map<String, Object> getErrorAttributes(
            ServerRequest request,
            ErrorAttributeOptions options) {

        Throwable error = getError(request);
        HttpStatus status = determineStatus(error);

        return Map.of(
                "timestamp", Instant.now().toString(),
                "status", status.value(),
                "error", status.getReasonPhrase(),
                "message", determineMessage(error, status),
                "path", request.path(),
                "service", "gateway",
                "requestId",
                request.exchange().getRequest().getId() != null ? request.exchange().getRequest().getId()
                        : UUID.randomUUID().toString(),
                "fieldErrors", List.of());
    }

    private HttpStatus determineStatus(Throwable error) {
        if (error instanceof NotFoundException) {
            return HttpStatus.NOT_FOUND;
        }

        if (error instanceof WebClientRequestException) {
            return HttpStatus.BAD_GATEWAY;
        }

        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private String determineMessage(Throwable error, HttpStatus status) {
        if (status == HttpStatus.NOT_FOUND) {
            return "No route found for this path";
        }
        return "Gateway request failed";
    }
}
