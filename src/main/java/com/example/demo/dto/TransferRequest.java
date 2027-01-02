package com.example.demo.dto;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TransferRequest(@NotNull Long fromAccountId, @NotNull Long toAccountId, @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2)
                              BigDecimal amount, @Nullable @Size(max = 140) String description) {
    public TransferRequest {
        if (description == null) {
            description = "";
        }
    }
}
