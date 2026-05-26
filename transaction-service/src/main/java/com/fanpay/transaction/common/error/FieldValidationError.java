package com.fanpay.transaction.common.error;

public record FieldValidationError(
                String field,
                String message) {

}
