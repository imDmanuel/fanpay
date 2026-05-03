package com.fanpay.identity.error;

public record FieldValidationError(
        String field,
        String message) {

}
