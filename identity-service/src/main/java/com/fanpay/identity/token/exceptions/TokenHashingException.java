package com.fanpay.identity.token.exceptions;

public class TokenHashingException extends RuntimeException {
    public TokenHashingException(Throwable cause) {
        super("SHA-256 algorithm not found", cause);
    }
}
