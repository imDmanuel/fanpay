package com.fanpay.wallet.common.error;

public record FieldValidationError(
        String field,
        String message) {

}
