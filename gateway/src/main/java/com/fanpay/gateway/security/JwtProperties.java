package com.fanpay.gateway.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import jakarta.validation.constraints.NotBlank;

@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(@NotBlank String secret) {

}