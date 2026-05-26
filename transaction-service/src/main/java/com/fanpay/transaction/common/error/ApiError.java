package com.fanpay.transaction.common.error;

import java.time.Instant;
import java.util.List;

public record ApiError(
                Instant timestamp,
                int status,
                String error,
                String message,
                String path,
                String service,
                String requestId,
                List<FieldValidationError> fieldErrors) {

}
