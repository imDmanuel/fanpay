package com.fanpay.identity.token;

import org.springframework.boot.context.properties.ConfigurationProperties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(
		@NotBlank String secret,
		@Positive long accessTokenExpiry,
		@Positive long refreshTokenExpiry) {

}
