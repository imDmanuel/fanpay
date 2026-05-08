package com.fanpay.gateway.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

@ConfigurationProperties(prefix = "jwt")
@Validated
public record JwtProperties(@NotBlank String secret) {

}