package com.fanpay.transaction.core;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import com.fanpay.transaction.common.Currency;
import com.fanpay.transaction.common.TransactionStatus;
import com.fanpay.transaction.common.TransactionType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "transactions", uniqueConstraints = {
		@UniqueConstraint(
				name = "uk_transactions_user_type_idempotency",
				columnNames = { "user_id", "type", "idempotency_key" })
})
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class Transaction {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false)
	private UUID userId;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private TransactionStatus status;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private TransactionType type;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private Currency currency;

	@Column(nullable = false, precision = 19, scale = 4)
	private BigDecimal amount;

  @Column
	private String idempotencyKey;

  @Column(name = "transfer_group_id")
  private UUID transferGroupId;

  @Column(columnDefinition = "jsonb")
	@JdbcTypeCode(SqlTypes.JSON)
	private String metadata;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;
}
