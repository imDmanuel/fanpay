package com.fanpay.transaction.core;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;
import org.springframework.transaction.TransactionStatus;

import com.fanpay.transaction.common.Currency;
import com.fanpay.transaction.common.TransactionType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "transactions", uniqueConstraints = {
		@UniqueConstraint(columnNames = { "idempotencyKey" })
})
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class Transaction {

	@UuidGenerator
	@Id
	private UUID id;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private TransactionStatus status;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private TransactionType type;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private Currency currency;

	@Column
	private String receiverAccountId;

	@Column
	private String senderAccountId;

	@Column(precision = 16, scale = 4)
	private BigDecimal amount;

	@Column
	private String description;

	private String idempotencyKey;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;
}
