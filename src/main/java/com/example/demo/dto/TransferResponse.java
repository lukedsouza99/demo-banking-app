package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TransferResponse(Long transactionId, Long fromAccountId, Long toAccountId, BigDecimal amount, Instant createdAt, String description) {
}
